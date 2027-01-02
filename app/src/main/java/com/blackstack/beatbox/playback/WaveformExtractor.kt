package com.blackstack.beatbox.playback

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.blackstack.beatbox.audio.MoodMixEngine
import com.blackstack.beatbox.library.SongAudioFeaturesStore
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Ses dosyasından gerçek genlik (dalga formu) profilini çıkarır ve önbelleğe alır.
 *
 * Tüm dosyayı çözmek yerine süre boyunca eşit aralıklı noktalara atlayıp
 * birkaç PCM karesini örnekler; bu sayede büyük FLAC/MP3 dosyalarında bile
 * hızlı çalışır. Sonuçlar bellekte ve `cacheDir/waveforms` altında saklanır.
 */
object WaveformExtractor {

    const val BAR_COUNT = 64
    private const val SAMPLE_WINDOW_BUFFERS = 2
    private const val MAX_DECODE_MS = 1200L
    private const val CODEC_TIMEOUT_US = 10_000L

    private val memoryCache = LruCache<String, FloatArray>(64)

    suspend fun load(
        context: Context,
        audioId: Long,
        uri: Uri,
        durationMs: Long,
    ): FloatArray? = withContext(Dispatchers.IO) {
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") return@withContext null

        val key = "${audioId}_${durationMs.coerceAtLeast(0L)}"
        memoryCache.get(key)?.let { cached ->
            SongAudioFeaturesStore.saveWaveformFeatures(
                context,
                audioId,
                MoodMixEngine.estimateFeaturesFromWaveform(cached),
            )
            return@withContext cached
        }

        val cacheFile = cacheFileFor(context, key)
        readCache(cacheFile)?.let {
            memoryCache.put(key, it)
            SongAudioFeaturesStore.saveWaveformFeatures(
                context,
                audioId,
                MoodMixEngine.estimateFeaturesFromWaveform(it),
            )
            return@withContext it
        }

        val extracted = runCatching { extract(context, uri, durationMs) }.getOrNull()
            ?: return@withContext null

        memoryCache.put(key, extracted)
        writeCache(cacheFile, extracted)
        SongAudioFeaturesStore.saveWaveformFeatures(
            context,
            audioId,
            MoodMixEngine.estimateFeaturesFromWaveform(extracted),
        )
        extracted
    }

    /** Non-blocking cache-only waveform lookup for instant playback-start silence trimming. */
    fun getCached(context: Context, audioId: Long, durationMs: Long): FloatArray? {
        val key = "${audioId}_${durationMs.coerceAtLeast(0L)}"
        memoryCache.get(key)?.let { return it }
        return readCache(cacheFileFor(context, key))?.also { memoryCache.put(key, it) }
    }

    private fun extract(context: Context, uri: Uri, durationHintMs: Long): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(i)
                val mime = candidate.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = candidate
                    break
                }
            }
            if (trackIndex < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                durationHintMs * 1000L
            }
            if (durationUs <= 0L) return null

            extractor.selectTrack(trackIndex)
            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val info = MediaCodec.BufferInfo()
            val peaks = FloatArray(BAR_COUNT)
            val deadline = System.currentTimeMillis() + MAX_DECODE_MS
            var gotAny = false

            for (bar in 0 until BAR_COUNT) {
                if (System.currentTimeMillis() > deadline) break
                val targetUs = (durationUs * bar) / BAR_COUNT
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var sumSquares = 0.0
                var sampleCount = 0L
                var decodedBuffers = 0
                var inputDone = false

                while (decodedBuffers < SAMPLE_WINDOW_BUFFERS && System.currentTimeMillis() <= deadline) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                inBuf.clear()
                                val read = extractor.readSampleData(inBuf, 0)
                                if (read < 0) {
                                    codec.queueInputBuffer(
                                        inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val step = if (shortBuf.remaining() > 256) 2 else 1
                            while (shortBuf.remaining() >= step) {
                                val normalized = abs(shortBuf.get().toInt()) / 32768.0
                                sumSquares += normalized * normalized
                                sampleCount++
                                if (step > 1 && shortBuf.hasRemaining()) shortBuf.get()
                            }
                            decodedBuffers++
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                        break
                    }
                }

                if (sampleCount > 0L) {
                    peaks[bar] = sqrt(sumSquares / sampleCount).toFloat()
                    gotAny = true
                }
            }

            if (!gotAny) return null
            return normalizeAndSmooth(peaks)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun normalizeAndSmooth(raw: FloatArray): FloatArray {
        val maxVal = raw.maxOrNull()?.takeIf { it > 0.001f } ?: return raw
        val normalized = FloatArray(raw.size) { i ->
            (raw[i] / maxVal).coerceIn(0f, 1f)
        }
        return FloatArray(normalized.size) { i ->
            val prev = normalized[(i - 1).coerceAtLeast(0)]
            val next = normalized[(i + 1).coerceAtMost(normalized.lastIndex)]
            val smoothed = (prev + normalized[i] * 2f + next) / 4f
            (0.14f + smoothed * 0.86f).coerceIn(0.14f, 1f)
        }
    }

    private fun cacheFileFor(context: Context, key: String): File {
        val dir = File(context.cacheDir, "waveforms")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$key.wf")
    }

    private fun readCache(file: File): FloatArray? {
        if (!file.exists() || file.length() != (BAR_COUNT * 4L)) return null
        return runCatching {
            DataInputStream(file.inputStream().buffered()).use { input ->
                FloatArray(BAR_COUNT) { input.readFloat().coerceIn(0.14f, 1f) }
            }
        }.getOrNull()
    }

    private fun writeCache(file: File, values: FloatArray) {
        runCatching {
            DataOutputStream(file.outputStream().buffered()).use { output ->
                for (value in values) output.writeFloat(value)
            }
        }
    }
}

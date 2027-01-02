package com.blackstack.beatbox.listentogether

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import com.blackstack.beatbox.AudioFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

data class PreparedBroadcastAudio(
    val file: File,
    val ext: String,
    val totalBytes: Long,
    val isTemp: Boolean,
)

/**
 * Prepares a host's local [AudioFile] for worldwide encrypted chunked streaming.
 * - Direct pass-through for `.mp3`/`.aac`/`.ogg`/`.opus` files `<= 14 MB`.
 * - For lossless/large files (`.flac`, `.wav`, `.m4a`, or `> 14 MB`), transcodes to
 *   compact 96 kbps AAC-LC ADTS (`.aac`) so ExoPlayer can stream progressively from byte 0.
 */
object AudioStreamPrep {
    private const val TAG = "AudioStreamPrep"
    private const val MAX_DIRECT_BYTES = ListenTogetherProtocol.MAX_STREAM_FILE_BYTES
    private const val MAX_TRANSCODE_DURATION_US = 15L * 60L * 1_000_000L
    private const val TARGET_BITRATE = 96_000

    private val STREAMABLE_EXTS = setOf("mp3", "aac", "ogg", "opus")

    suspend fun prepare(
        context: Context,
        audio: AudioFile,
        trackId: String,
    ): PreparedBroadcastAudio? = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "listen_together_host").apply { mkdirs() }
        // Clean stale host cache files
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 20 * 60 * 1000L }
            ?.forEach { runCatching { it.delete() } }

        val guessedExt = guessExtension(context, audio)
        val rawTemp = File(dir, "raw_${trackId}.$guessedExt")
        val copiedBytes = copyUriToFile(context, audio, rawTemp)
        if (copiedBytes <= 0L) {
            rawTemp.delete()
            return@withContext null
        }

        if (guessedExt in STREAMABLE_EXTS && copiedBytes <= MAX_DIRECT_BYTES) {
            return@withContext PreparedBroadcastAudio(
                file = rawTemp,
                ext = guessedExt,
                totalBytes = copiedBytes,
                isTemp = true,
            )
        }

        // Transcode to compact progressive AAC-ADTS stream
        val aacOut = File(dir, "tx_${trackId}.aac")
        val ok = runCatching { transcodeToAacAdts(rawTemp, aacOut) }
            .onFailure { Log.w(TAG, "AAC transcode failed: ${it.message}") }
            .getOrDefault(false)
        if (ok && aacOut.exists() && aacOut.length() in 1024L..MAX_DIRECT_BYTES) {
            rawTemp.delete()
            return@withContext PreparedBroadcastAudio(
                file = aacOut,
                ext = "aac",
                totalBytes = aacOut.length(),
                isTemp = true,
            )
        }
        aacOut.delete()

        // Fallback to raw copy if still within safe limit
        if (copiedBytes <= MAX_DIRECT_BYTES) {
            PreparedBroadcastAudio(rawTemp, guessedExt, copiedBytes, isTemp = true)
        } else {
            rawTemp.delete()
            null
        }
    }

    private fun guessExtension(context: Context, audio: AudioFile): String {
        val mime = runCatching { context.contentResolver.getType(audio.uri) }.getOrNull().orEmpty().lowercase()
        return when {
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("aac") -> "aac"
            mime.contains("ogg") -> "ogg"
            mime.contains("opus") -> "opus"
            mime.contains("flac") -> "flac"
            mime.contains("wav") -> "wav"
            mime.contains("mp4") || mime.contains("m4a") -> "m4a"
            else -> {
                val seg = audio.uri.lastPathSegment.orEmpty()
                val ext = seg.substringAfterLast('.', "").lowercase()
                if (ext.length in 2..5 && ext.all(Char::isLetterOrDigit)) ext else "mp3"
            }
        }
    }

    private fun copyUriToFile(context: Context, audio: AudioFile, outFile: File): Long {
        return runCatching {
            context.contentResolver.openInputStream(audio.uri)?.use { input ->
                var total = 0L
                val buf = ByteArray(16 * 1024)
                FileOutputStream(outFile).use { out ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > 64L * 1024L * 1024L) {
                            return@use -1L
                        }
                        out.write(buf, 0, read)
                    }
                }
                total
            } ?: -1L
        }.getOrDefault(-1L)
    }

    private fun transcodeToAacAdts(inputFile: File, outputFile: File): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        try {
            extractor.setDataSource(inputFile.absolutePath)
            var trackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            if (trackIndex < 0 || inputFormat == null) return false
            val inMime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return false
            val sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 48000)
            val channels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
            extractor.selectTrack(trackIndex)

            decoder = MediaCodec.createDecoderByType(inMime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            val outFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, TARGET_BITRATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            encoder.configure(outFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            val sampleRateIdx = adtsSampleRateIndex(sampleRate)
            var extractorDone = false
            var decoderDone = false
            var encoderDone = false
            var outputBytes = 0L

            FileOutputStream(outputFile).use { fos ->
                val adtsHeader = ByteArray(7)
                while (!encoderDone) {
                    if (!extractorDone) {
                        val inIdx = decoder.dequeueInputBuffer(5_000)
                        if (inIdx >= 0) {
                            val inBuf = decoder.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val size = extractor.readSampleData(inBuf, 0)
                                val pts = extractor.sampleTime
                                if (size < 0 || pts > MAX_TRANSCODE_DURATION_US) {
                                    decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    extractorDone = true
                                } else {
                                    decoder.queueInputBuffer(inIdx, 0, size, pts, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    if (!decoderDone) {
                        val decOutIdx = decoder.dequeueOutputBuffer(decInfo, 5_000)
                        if (decOutIdx >= 0) {
                            val pcmBuf = decoder.getOutputBuffer(decOutIdx)
                            val isEos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            if (pcmBuf != null && decInfo.size > 0) {
                                pcmBuf.position(decInfo.offset)
                                pcmBuf.limit(decInfo.offset + decInfo.size)
                                feedEncoder(encoder, pcmBuf, decInfo.presentationTimeUs)
                            }
                            decoder.releaseOutputBuffer(decOutIdx, false)
                            if (isEos) {
                                val eIn = encoder.dequeueInputBuffer(10_000)
                                if (eIn >= 0) {
                                    encoder.queueInputBuffer(eIn, 0, 0, decInfo.presentationTimeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                }
                                decoderDone = true
                            }
                        }
                    }

                    var drainEnc = true
                    while (drainEnc) {
                        val encOutIdx = encoder.dequeueOutputBuffer(encInfo, 5_000)
                        if (encOutIdx >= 0) {
                            val encBuf = encoder.getOutputBuffer(encOutIdx)
                            val isConfig = (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isConfig && encBuf != null && encInfo.size > 0) {
                                encBuf.position(encInfo.offset)
                                encBuf.limit(encInfo.offset + encInfo.size)
                                val frameLen = encInfo.size + 7
                                fillAdtsHeader(adtsHeader, frameLen, sampleRateIdx, channels)
                                val raw = ByteArray(encInfo.size)
                                encBuf.get(raw)
                                fos.write(adtsHeader)
                                fos.write(raw)
                                outputBytes += frameLen
                            }
                            encoder.releaseOutputBuffer(encOutIdx, false)
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                encoderDone = true
                                drainEnc = false
                            }
                            if (outputBytes > MAX_DIRECT_BYTES) {
                                return false
                            }
                        } else {
                            drainEnc = false
                        }
                    }
                }
            }
            return outputBytes > 1024L
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun feedEncoder(encoder: MediaCodec, pcm: ByteBuffer, ptsUs: Long) {
        while (pcm.hasRemaining()) {
            val idx = encoder.dequeueInputBuffer(10_000)
            if (idx < 0) continue
            val dst = encoder.getInputBuffer(idx) ?: continue
            dst.clear()
            val toCopy = minOf(dst.remaining(), pcm.remaining())
            val oldLimit = pcm.limit()
            pcm.limit(pcm.position() + toCopy)
            dst.put(pcm)
            pcm.limit(oldLimit)
            encoder.queueInputBuffer(idx, 0, toCopy, ptsUs, 0)
        }
    }

    private fun fillAdtsHeader(header: ByteArray, packetLen: Int, freqIdx: Int, chanCfg: Int) {
        val profile = 2 // AAC-LC
        header[0] = 0xFF.toByte()
        header[1] = 0xF9.toByte()
        header[2] = (((profile - 1) shl 6) + (freqIdx shl 2) + (chanCfg shr 2)).toByte()
        header[3] = (((chanCfg and 3) shl 6) + (packetLen shr 11)).toByte()
        header[4] = ((packetLen and 0x7FF) shr 3).toByte()
        header[5] = (((packetLen and 7) shl 5) + 0x1F).toByte()
        header[6] = 0xFC.toByte()
    }

    private fun adtsSampleRateIndex(sampleRate: Int): Int = when (sampleRate) {
        96000 -> 0
        88200 -> 1
        64000 -> 2
        48000 -> 3
        44100 -> 4
        32000 -> 5
        24000 -> 6
        22050 -> 7
        16000 -> 8
        12000 -> 9
        11025 -> 10
        8000 -> 11
        else -> 4
    }
}

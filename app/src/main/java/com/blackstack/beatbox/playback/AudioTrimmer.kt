package com.blackstack.beatbox.playback

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.blackstack.beatbox.audio.TrimSelection
import com.blackstack.beatbox.audio.WavHeaderWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Decodes a selected `[startMs..endMs]` region from an audio URI into a
 * PCM WAV file saved via MediaStore (`Music/NeuroClips` or `Ringtones`), and
 * optionally sets it as the default ringtone when `WRITE_SETTINGS` is granted.
 */
object AudioTrimmer {

    private const val CODEC_TIMEOUT_US = 10_000L

    suspend fun exportTrimmedWav(
        context: Context,
        sourceUri: Uri,
        outputTitle: String,
        selection: TrimSelection,
        asRingtone: Boolean,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val safeSel = selection.clamped()
        val tempPcm = File(context.cacheDir, "trim_${System.currentTimeMillis()}.pcm")
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val cand = extractor.getTrackFormat(i)
                val mime = cand.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = cand
                    break
                }
            }
            if (trackIndex < 0 || format == null) error("No audio track found")
            val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Missing MIME type")
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            val startUs = safeSel.startMs * 1_000L
            val endUs = safeSel.endMs * 1_000L

            extractor.selectTrack(trackIndex)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var pcmBytesWritten = 0L
            val copyBuf = ByteArray(16_384)
            var outSampleRate = sampleRate
            var outChannels = channels

            FileOutputStream(tempPcm).use { pcmOut ->
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                inBuf.clear()
                                val sampleTime = extractor.sampleTime
                                val size = extractor.readSampleData(inBuf, 0)
                                if (size < 0 || (sampleTime > endUs + 500_000L && pcmBytesWritten > 0L)) {
                                    codec.queueInputBuffer(
                                        inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    inputDone = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, size, sampleTime.coerceAtLeast(0L), 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                outSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                outChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            val ptsUs = info.presentationTimeUs
                            if (outBuf != null && info.size > 0 && ptsUs >= startUs - 20_000L && ptsUs <= endUs) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                while (outBuf.hasRemaining()) {
                                    val chunk = minOf(outBuf.remaining(), copyBuf.size)
                                    outBuf.get(copyBuf, 0, chunk)
                                    pcmOut.write(copyBuf, 0, chunk)
                                    pcmBytesWritten += chunk
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 || ptsUs > endUs) {
                                outputDone = true
                            }
                        }
                    }
                }
            }

            if (pcmBytesWritten <= 0L) error("Empty trimmed output")

            val safeName = outputTitle
                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                .trim()
                .ifBlank { "neuro_clip" }
            val fileName = "${safeName}_clip.wav"
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, "$outputTitle (Clip)")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                put(MediaStore.Audio.Media.IS_RINGTONE, if (asRingtone) 1 else 0)
                put(MediaStore.Audio.Media.IS_MUSIC, if (asRingtone) 0 else 1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val dir = if (asRingtone) Environment.DIRECTORY_RINGTONES else "${Environment.DIRECTORY_MUSIC}/NeuroClips"
                    put(MediaStore.Audio.Media.RELATIVE_PATH, dir)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            val resolver = context.contentResolver
            val targetUri = resolver.insert(collection, values) ?: error("MediaStore insert failed")
            val header = WavHeaderWriter.buildHeader(
                pcmByteLength = pcmBytesWritten.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                sampleRate = outSampleRate,
                channels = outChannels,
            )

            resolver.openOutputStream(targetUri)?.use { out ->
                out.write(header)
                FileInputStream(tempPcm).use { input ->
                    input.copyTo(out, bufferSize = 16_384)
                }
            } ?: error("Cannot open output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(targetUri, values, null, null)
            }
            Result.success(targetUri)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
            runCatching { tempPcm.delete() }
        }
    }

    fun applyAsDefaultRingtone(context: Context, uri: Uri): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
            true
        }.getOrDefault(false)
    }
}

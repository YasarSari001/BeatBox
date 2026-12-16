package com.blackstack.beatbox.desktop

import org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_ARGB
import org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_YUV420P
import org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_S16
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.FFmpegFrameRecorder
import org.bytedeco.javacv.Java2DFrameConverter
import java.io.File
import java.nio.ShortBuffer
import kotlin.math.min

/** Söz videosu süresi seçenekleri (saniye). */
enum class CardVideoLength(val seconds: Int) {
    CLIP(3),
    SHORT(6),
    MEDIUM(10),
    LONG(15),
}

/** Söz videosu çözünürlüğü. */
enum class CardVideoQuality(val labelKey: String, val width: Int, val height: Int) {
    HD("card_quality_hd", 720, 1280),
    FULL("card_quality_full", 1080, 1920),
}

/** Söz videosu hazırlık durumu. */
sealed interface CardVideoState {
    data object Idle : CardVideoState
    data class Working(val progress: Float) : CardVideoState
    data class Ready(val file: File) : CardVideoState
    data class Failed(val detail: String?) : CardVideoState
}

private const val VIDEO_FPS = 24
private const val AUDIO_RATE = 44100
private const val AUDIO_CHANNELS = 2

/**
 * Seçili satırdan başlayarak [seconds] saniyelik, sözlerle senkron bir MP4
 * üretir.
 *
 * Kareler [renderShareCard] ile çizilir; kodlama JavaCV'nin paketlediği
 * FFmpeg ile yapılır (ek kurulum gerekmez). Ses, parçanın [startMs] anından
 * alınır; ses çözülemezse video sessiz üretilir.
 */
fun createCardVideo(
    track: Track,
    spec: ShareCardSpec,
    lines: List<ShareCardLine>,
    startMs: Long,
    seconds: Int,
    width: Int,
    height: Int,
    outputDir: File,
    onProgress: (Float) -> Unit = {},
): Result<File> = runCatching {
    require(width >= 16 && height >= 16) { "Geçersiz video boyutu" }
    val safeSeconds = seconds.coerceIn(1, 60)
    val durationMs = safeSeconds * 1000L
    val frameCount = cardVideoFrameCount(safeSeconds, VIDEO_FPS)
    val from = startMs.coerceAtLeast(0L)
    if (!outputDir.isDirectory && !outputDir.mkdirs()) {
        error("Klasör oluşturulamadı: ${outputDir.path}")
    }
    ShareCardIO.cleanupOldFiles(outputDir)
    val output = File(outputDir, "beatbox-story-${System.currentTimeMillis()}.mp4")
    // Video her zaman dikey hikâye biçimindedir (9:16).
    val storySpec = spec.copy(format = ShareCardFormat.STORY)
    val audio = loadCardAudio(track.file, from, durationMs)
    try {
        encodeCardVideo(
            output = output,
            spec = storySpec,
            lines = lines,
            fromMs = from,
            fps = VIDEO_FPS,
            frameCount = frameCount,
            width = width,
            height = height,
            audio = audio,
            onProgress = onProgress,
        )
        if (!output.isFile || output.length() == 0L) error("Video dosyası boş")
        output
    } catch (error: Throwable) {
        runCatching { output.delete() }
        throw error
    }
}

/**
 * Parçanın [startMs] anından itibaren [durationMs] kadarını 44,1 kHz stereo
 * 16 bit PCM'e çözer. Sonu kısa gelirse sıfırla doldurulur; hiç ses yoksa
 * `null` döner (video sessiz üretilir).
 */
private fun loadCardAudio(file: File, startMs: Long, durationMs: Long): ShortArray? =
    runCatching {
        val targetShorts = ((durationMs * AUDIO_RATE) / 1000L * AUDIO_CHANNELS)
            .toInt()
            .coerceAtLeast(AUDIO_CHANNELS)
        val grabber = FFmpegFrameGrabber(file).apply {
            sampleRate = AUDIO_RATE
            audioChannels = AUDIO_CHANNELS
            sampleFormat = AV_SAMPLE_FMT_S16
            start()
        }
        try {
            if (startMs > 0L) {
                grabber.setTimestamp(startMs * 1000L)
            }
            val out = ShortArray(targetShorts)
            var written = 0
            var idle = 0
            while (written < targetShorts && idle < 2_000) {
                val frame = grabber.grabSamples() ?: break
                val buffer = frame.samples?.firstOrNull() as? ShortBuffer
                if (buffer == null || !buffer.hasRemaining()) {
                    idle++
                    continue
                }
                idle = 0
                val count = min(buffer.remaining(), targetShorts - written)
                buffer.get(out, written, count)
                written += count
            }
            if (written == 0) null else out
        } finally {
            runCatching { grabber.stop() }
            runCatching { grabber.close() }
        }
    }.getOrNull()

private data class VideoAttempt(
    val videoCodec: String,
    val audioCodec: String?,
    val withAudio: Boolean,
)

/**
 * Kareleri ve sesi yazar. Önce donanımdan bağımsız H.264 (libopenh264)
 * denenir; açılamazsa MPEG-4'e, ses de açılamazsa sessiz videoya düşülür.
 */
private fun encodeCardVideo(
    output: File,
    spec: ShareCardSpec,
    lines: List<ShareCardLine>,
    fromMs: Long,
    fps: Int,
    frameCount: Int,
    width: Int,
    height: Int,
    audio: ShortArray?,
    onProgress: (Float) -> Unit,
) {
    val hasAudio = audio != null && audio.isNotEmpty()
    val attempts = buildList {
        if (hasAudio) {
            add(VideoAttempt("libopenh264", "aac", withAudio = true))
            add(VideoAttempt("mpeg4", "aac", withAudio = true))
            add(VideoAttempt("libopenh264", null, withAudio = false))
            add(VideoAttempt("mpeg4", null, withAudio = false))
        } else {
            add(VideoAttempt("libopenh264", null, withAudio = false))
            add(VideoAttempt("mpeg4", null, withAudio = false))
        }
    }
    var lastError: Throwable? = null
    val converter = Java2DFrameConverter()
    try {
        for (attempt in attempts) {
            val recorder = try {
                FFmpegFrameRecorder(output, width, height, if (attempt.withAudio) AUDIO_CHANNELS else 0)
            } catch (error: Throwable) {
                lastError = error
                continue
            }
            var started = false
            try {
                recorder.format = "mp4"
                recorder.videoCodecName = attempt.videoCodec
                recorder.pixelFormat = AV_PIX_FMT_YUV420P
                recorder.frameRate = fps.toDouble()
                recorder.videoBitrate = if (height >= 1920) 6_000_000 else 3_000_000
                recorder.gopSize = fps * 2
                if (attempt.withAudio) {
                    recorder.audioCodecName = attempt.audioCodec ?: "aac"
                    recorder.audioBitrate = 128_000
                    recorder.sampleRate = AUDIO_RATE
                    recorder.audioChannels = AUDIO_CHANNELS
                    recorder.setInterleaved(true)
                }
                recorder.start()
                started = true

                var audioFramesWritten = 0
                val audioSamples = if (attempt.withAudio) audio else null
                for (index in 0 until frameCount) {
                    val frameSpec = cardVideoFrameSpec(spec, lines, fromMs, fps, index, frameCount)
                    val frameImage = renderShareCard(frameSpec, width)
                    // Java2D dönüştürücüsü ARGB baytları üretir; biçim açıkça bildirilir.
                    recorder.record(converter.convert(frameImage), AV_PIX_FMT_ARGB)
                    if (audioSamples != null) {
                        // Kare başına ses örneklerini zaman çizelgesine göre yaz.
                        val targetFrames = ((index + 1L) * AUDIO_RATE / fps).toInt()
                        val countFrames = (targetFrames - audioFramesWritten).coerceAtLeast(0)
                        if (countFrames > 0) {
                            val offsetShorts = audioFramesWritten * AUDIO_CHANNELS
                            val countShorts = min(
                                countFrames * AUDIO_CHANNELS,
                                (audioSamples.size - offsetShorts).coerceAtLeast(0),
                            )
                            if (countShorts > 0) {
                                recorder.recordSamples(
                                    AUDIO_RATE,
                                    AUDIO_CHANNELS,
                                    ShortBuffer.wrap(audioSamples, offsetShorts, countShorts),
                                )
                            }
                            audioFramesWritten += countFrames
                        }
                    }
                    onProgress((index + 1f) / frameCount)
                }
                recorder.stop()
                started = false
                return
            } catch (error: Throwable) {
                lastError = error
                if (started) runCatching { recorder.stop() }
                runCatching { recorder.release() }
                runCatching { output.delete() }
            } finally {
                runCatching { recorder.release() }
            }
        }
    } finally {
        runCatching { converter.close() }
    }
    throw lastError ?: IllegalStateException("Video kodlayıcı başlatılamadı")
}

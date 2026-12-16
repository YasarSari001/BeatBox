package com.blackstack.beatbox.desktop

import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.FFmpegFrameRecorder
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ShortBuffer
import java.nio.file.Files
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Söz videosu üretiminin gerçek FFmpeg kodlayıcı ile uçtan uca testi.
 *
 * Kısa (1 sn) ve küçük (180×320) bir video üretilir; dosyanın açılıp video ve
 * ses akışlarının çözülebildiği doğrulanır.
 */
class DesktopCardVideoTest {

    @Test
    fun createsPlayableMp4WithAudioFromWav() {
        val workDir = Files.createTempDirectory("beatbox-video-test").toFile()
        try {
            val wav = File(workDir, "tone.wav")
            writeToneWav(wav, seconds = 2.0)
            val outDir = File(workDir, "out")
            val track = Track(
                file = wav,
                title = "Tone",
                artist = "Artist",
                durationSeconds = 2.0,
            )
            val spec = ShareCardSpec(
                title = track.title,
                artist = track.artist,
                lines = listOf("Line one"),
                accent = 0xFF7C4DFF.toInt(),
            )
            val lines = listOf(
                ShareCardLine("Line one", 0L),
                ShareCardLine("Line two", 500L),
            )
            val progress = mutableListOf<Float>()
            val result = createCardVideo(
                track = track,
                spec = spec,
                lines = lines,
                startMs = 1000L,
                seconds = 1,
                width = 180,
                height = 320,
                outputDir = outDir,
                onProgress = { progress += it },
            )
            val file = result.getOrElse { error ->
                throw AssertionError("Video üretilemedi: ${error.stackTraceToString()}")
            }
            assertTrue(file.isFile, "Çıktı dosyası yok: ${file.absolutePath}")
            assertTrue(file.length() > 1000, "Çıktı dosyası çok küçük: ${file.length()}")
            assertTrue(progress.isNotEmpty(), "İlerleme bildirilmedi")
            assertEquals(1f, progress.last(), 0.0001f)

            val grabber = FFmpegFrameGrabber(file)
            try {
                grabber.start()
                assertEquals(180, grabber.imageWidth)
                assertEquals(320, grabber.imageHeight)
                val image = grabber.grabImage()
                assertNotNull(image, "Video karesi çözülemedi")
                var audio = grabber.grabSamples()
                var tries = 0
                while (audio == null && tries < 8) {
                    audio = grabber.grabSamples()
                    tries++
                }
                assertNotNull(audio, "Ses akışı çözülemedi")
            } finally {
                runCatching { grabber.stop() }
                runCatching { grabber.close() }
            }
        } finally {
            workDir.deleteRecursively()
        }
    }

    @Test
    fun createsPlayableMp4WithAudioFromMp3() {
        val workDir = Files.createTempDirectory("beatbox-video-mp3").toFile()
        try {
            val mp3 = File(workDir, "tone.mp3")
            encodeToneMp3(mp3, seconds = 2.0)
            assertTrue(mp3.isFile && mp3.length() > 0, "MP3 test dosyası oluşturulamadı")
            val outDir = File(workDir, "out")
            val track = Track(
                file = mp3,
                title = "Tone",
                artist = "Artist",
                durationSeconds = 2.0,
            )
            val spec = ShareCardSpec(
                title = track.title,
                artist = track.artist,
                lines = listOf("Line one"),
            )
            val lines = listOf(
                ShareCardLine("Line one", 0L),
                ShareCardLine("Line two", 500L),
            )
            val result = createCardVideo(
                track = track,
                spec = spec,
                lines = lines,
                startMs = 1000L,
                seconds = 1,
                width = 180,
                height = 320,
                outputDir = outDir,
            )
            val file = result.getOrElse { error ->
                throw AssertionError("MP3 sesli video üretilemedi: ${error.stackTraceToString()}")
            }
            assertTrue(file.isFile && file.length() > 1000)

            val grabber = FFmpegFrameGrabber(file)
            try {
                grabber.start()
                var audio = grabber.grabSamples()
                var tries = 0
                while (audio == null && tries < 8) {
                    audio = grabber.grabSamples()
                    tries++
                }
                assertNotNull(audio, "MP3 kaynaklı videoda ses akışı yok")
            } finally {
                runCatching { grabber.stop() }
                runCatching { grabber.close() }
            }
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun writeToneWav(file: File, seconds: Double, sampleRate: Int = 44100) {
        val frames = (seconds * sampleRate).toInt()
        val pcm = tonePcm(frames, sampleRate)
        val format = AudioFormat(sampleRate.toFloat(), 16, 2, true, false)
        val stream = AudioInputStream(ByteArrayInputStream(pcm), format, frames.toLong())
        val written = AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file)
        assertTrue(written > 0)
    }

    private fun encodeToneMp3(file: File, seconds: Double, sampleRate: Int = 44100) {
        val frames = (seconds * sampleRate).toInt()
        val pcm = tonePcm(frames, sampleRate)
        val shorts = ShortArray(frames * 2)
        var index = 0
        var i = 0
        while (i + 1 < pcm.size) {
            shorts[index++] = ((pcm[i].toInt() and 0xFF) or (pcm[i + 1].toInt() shl 8)).toShort()
            i += 2
        }
        val recorder = FFmpegFrameRecorder(file, 2)
        try {
            recorder.format = "mp3"
            recorder.audioCodecName = "libmp3lame"
            recorder.sampleRate = sampleRate
            recorder.audioChannels = 2
            recorder.audioBitrate = 128_000
            recorder.start()
            recorder.recordSamples(sampleRate, 2, ShortBuffer.wrap(shorts))
            recorder.stop()
        } finally {
            runCatching { recorder.release() }
        }
    }

    /** 440 Hz sinüs, 16 bit stereo PCM (little-endian). */
    private fun tonePcm(frames: Int, sampleRate: Int): ByteArray {
        val pcm = ByteArray(frames * 2 * 2)
        var i = 0
        for (frame in 0 until frames) {
            val value = (sin(2.0 * PI * 440.0 * frame / sampleRate) * 8000.0).toInt()
            for (channel in 0 until 2) {
                pcm[i++] = (value and 0xFF).toByte()
                pcm[i++] = ((value shr 8) and 0xFF).toByte()
            }
        }
        return pcm
    }
}

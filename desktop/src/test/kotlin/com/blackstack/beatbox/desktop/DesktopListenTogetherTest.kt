package com.blackstack.beatbox.desktop

import kotlinx.coroutines.runBlocking
import org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_S16
import org.bytedeco.javacv.FFmpegFrameGrabber
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopListenTogetherTest {

    @Test
    fun `chunk buffer sirasiz parcalari birlestirip akis olarak okur`() {
        val temp = File.createTempFile("neuro-lt-buf-test-", ".bin")
        try {
            val payload = ByteArray(100) { (it * 3 + 7).toByte() }
            val chunkSize = 32
            val totalChunks = (payload.size + chunkSize - 1) / chunkSize
            val buf = DesktopProgressiveChunkBuffer("t1", temp, payload.size.toLong(), chunkSize, totalChunks)

            buf.writeChunk(2, payload.copyOfRange(64, 96))
            assertEquals(0L, buf.contiguousBytes)
            assertFalse(buf.isComplete)

            buf.writeChunk(0, payload.copyOfRange(0, 32))
            assertEquals(32L, buf.contiguousBytes)

            buf.writeChunk(3, payload.copyOfRange(96, 100))
            buf.writeChunk(1, payload.copyOfRange(32, 64))
            assertEquals(payload.size.toLong(), buf.contiguousBytes)
            assertEquals(1f, buf.fraction)
            assertTrue(buf.isComplete)

            val out = ByteArrayOutputStream()
            buf.openBlockingInputStream(timeoutMs = 2_000L).use { it.copyTo(out) }
            assertContentEquals(payload, out.toByteArray())

            buf.closeAndDelete()
            assertFalse(temp.exists())
        } finally {
            temp.delete()
        }
    }

    @Test
    fun `prepare mp3 icin sifir kopya wav icin aac adts donusturup stream acar`() = runBlocking {
        val tmpDir = File(System.getProperty("java.io.tmpdir"), "neuro-lt-prep-test-${System.nanoTime()}").apply { mkdirs() }
        try {
            // Küçük MP3 doğrudan geçer (isTemp == false).
            val fakeMp3 = File(tmpDir, "sample.mp3").apply { writeBytes(ByteArray(2048) { 0x55 }) }
            val direct = DesktopAudioStreamPrep.prepare(fakeMp3, "mp3id")
            assertNotNull(direct)
            assertFalse(direct.isTemp)
            assertEquals("mp3", direct.ext)
            assertEquals(fakeMp3.absolutePath, direct.file.absolutePath)

            // Gerçek 1 saniyelik 44.1 kHz stereo WAV üret, AAC ADTS'ye çevir ve geri çöz.
            val wav = File(tmpDir, "tone.wav")
            writeSineWav(wav, sampleRate = 44_100, channels = 2, durationSeconds = 1)
            val prepared = DesktopAudioStreamPrep.prepare(wav, "wavid_${System.nanoTime()}")
            assertNotNull(prepared)
            try {
                assertTrue(prepared.isTemp)
                assertEquals("aac", prepared.ext)
                assertTrue(prepared.totalBytes > 1024L)

                val rawAac = prepared.file.readBytes()
                val chunkSize = 1024
                val totalChunks = (rawAac.size + chunkSize - 1) / chunkSize
                val rxFile = File(tmpDir, "rx.aac")
                val rxBuf = DesktopProgressiveChunkBuffer("wavid", rxFile, rawAac.size.toLong(), chunkSize, totalChunks)
                try {
                    for (i in 0 until totalChunks) {
                        val start = i * chunkSize
                        val end = minOf(start + chunkSize, rawAac.size)
                        rxBuf.writeChunk(i, rawAac.copyOfRange(start, end))
                    }
                    assertTrue(rxBuf.isComplete)

                    val grabber = FFmpegFrameGrabber(rxBuf.openBlockingInputStream(2_000L), 256 * 1024).apply {
                        format = "aac"
                        sampleFormat = AV_SAMPLE_FMT_S16
                        start()
                    }
                    var decodedSamples = 0
                    var nonZero = false
                    try {
                        while (true) {
                            val frame = grabber.grabSamples() ?: break
                            val shorts = frame.samples?.firstOrNull() as? ShortBuffer ?: continue
                            while (shorts.hasRemaining()) {
                                if (shorts.get().toInt() != 0) nonZero = true
                                decodedSamples++
                            }
                        }
                    } finally {
                        runCatching { grabber.stop() }
                        runCatching { grabber.close() }
                    }
                    assertTrue(decodedSamples > 1000, "Expected decoded AAC samples, got $decodedSamples")
                    assertTrue(nonZero, "Expected non-zero audio samples from AAC stream")
                } finally {
                    rxBuf.closeAndDelete()
                }
            } finally {
                if (prepared.isTemp) prepared.file.delete()
            }
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    private fun writeSineWav(file: File, sampleRate: Int, channels: Int, durationSeconds: Int) {
        val totalFrames = sampleRate * durationSeconds
        val dataSize = totalFrames * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * channels * 2)
            putShort((channels * 2).toShort())
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until totalFrames) {
            val sample = (sin(2.0 * PI * 440.0 * i / sampleRate) * 12_000.0).toInt().toShort()
            repeat(channels) { pcm.putShort(sample) }
        }
        file.outputStream().use { out ->
            out.write(header.array())
            out.write(pcm.array())
        }
    }
}

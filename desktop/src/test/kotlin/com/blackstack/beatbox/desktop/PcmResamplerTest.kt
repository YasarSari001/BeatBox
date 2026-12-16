package com.blackstack.beatbox.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

class PcmResamplerTest {
    private fun ramp(frames: Int, start: Int = 0): ByteArray {
        val bytes = ByteArray(frames * 2)
        for (i in 0 until frames) {
            val value = (start + i * 100).coerceIn(-32_768, 32_767)
            bytes[i * 2] = (value and 0xFF).toByte()
            bytes[i * 2 + 1] = ((value shr 8) and 0xFF).toByte()
        }
        return bytes
    }

    private fun sample(buffer: ByteArray, frame: Int): Int {
        val i = frame * 2
        return ((buffer[i + 1].toInt() shl 8) or (buffer[i].toInt() and 0xFF)).toShort().toInt()
    }

    @Test
    fun speedOnePreservesFrames() {
        val resampler = PcmResampler(1)
        val source = ramp(64)
        val dest = ByteArray(1024)
        val written = resampler.process(source, source.size, 1f, dest)
        assertEquals(64, written / 2)
        for (i in 0 until 64) assertEquals(sample(source, i), sample(dest, i))
    }

    @Test
    fun doubleSpeedHalvesFrameCount() {
        val resampler = PcmResampler(1)
        val source = ramp(64)
        val dest = ByteArray(1024)
        val written = resampler.process(source, source.size, 2f, dest)
        assertEquals(32, written / 2)
        assertEquals(sample(source, 0), sample(dest, 0))
        assertEquals(sample(source, 2), sample(dest, 1))
        assertEquals(sample(source, 62), sample(dest, 31))
    }

    @Test
    fun halfSpeedDoublesFrameCount() {
        val resampler = PcmResampler(1)
        val source = ramp(64)
        val dest = ByteArray(1024)
        val written = resampler.process(source, source.size, 0.5f, dest)
        assertEquals(128, written / 2)
        assertEquals(sample(source, 0), sample(dest, 0))
        assertEquals(sample(source, 1), sample(dest, 2))
    }

    @Test
    fun carriesStateAcrossBuffers() {
        val resampler = PcmResampler(1)
        val dest = ByteArray(1024)
        var totalFrames = 0
        for (chunk in 0 until 4) {
            val source = ramp(50, chunk * 50)
            totalFrames += resampler.process(source, source.size, 2f, dest) / 2
        }
        assertEquals(100, totalFrames)
    }

    @Test
    fun stereoFramesKeepChannelOrder() {
        val resampler = PcmResampler(2)
        val bytes = ByteArray(4 * 4) // 4 kare, 2 kanal
        // Kare i: sol = i*1000, sağ = -i*1000
        for (i in 0 until 4) {
            val left = i * 1000
            val right = -i * 1000
            bytes[i * 4] = (left and 0xFF).toByte()
            bytes[i * 4 + 1] = ((left shr 8) and 0xFF).toByte()
            bytes[i * 4 + 2] = (right and 0xFF).toByte()
            bytes[i * 4 + 3] = ((right shr 8) and 0xFF).toByte()
        }
        val dest = ByteArray(1024)
        val written = resampler.process(bytes, bytes.size, 2f, dest)
        assertEquals(2 * 4, written)
        // Çıkış kareleri: kaynak kare 0 (0, 0) ve kaynak kare 2 (2000, -2000).
        assertEquals(0, sample(dest, 0))
        assertEquals(0, sample(dest, 1))
        assertEquals(2000, sample(dest, 2))
        assertEquals(-2000, sample(dest, 3))
    }
}

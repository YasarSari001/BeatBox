package com.blackstack.beatbox.audio

/** Validated waveform trim selection in milliseconds. */
data class TrimSelection(
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
) {
    val clipDurationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
    val startFraction: Float
        get() = if (durationMs <= 0L) 0f else (startMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val endFraction: Float
        get() = if (durationMs <= 0L) 1f else (endMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    fun clamped(): TrimSelection {
        val safeDur = durationMs.coerceAtLeast(0L)
        if (safeDur <= MIN_CLIP_MS) {
            return TrimSelection(0L, safeDur, safeDur)
        }
        val safeStart = startMs.coerceIn(0L, safeDur - MIN_CLIP_MS)
        val safeEnd = endMs.coerceIn(safeStart + MIN_CLIP_MS, safeDur)
        return TrimSelection(safeStart, safeEnd, safeDur)
    }

    companion object {
        const val MIN_CLIP_MS: Long = 1_000L
    }
}

/** Builds standard 44-byte RIFF/WAVE PCM headers (little-endian). */
object WavHeaderWriter {
    fun buildHeader(
        pcmByteLength: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int = 16,
    ): ByteArray {
        val safePcm = pcmByteLength.coerceAtLeast(0)
        val safeRate = sampleRate.coerceAtLeast(8_000)
        val safeChannels = channels.coerceIn(1, 8)
        val safeBits = if (bitsPerSample == 8 || bitsPerSample == 16 || bitsPerSample == 24) bitsPerSample else 16
        val byteRate = safeRate * safeChannels * safeBits / 8
        val blockAlign = safeChannels * safeBits / 8
        val totalDataLen = safePcm + 36

        val header = ByteArray(44)
        // "RIFF"
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()
        writeIntLE(header, 4, totalDataLen)
        // "WAVE"
        header[8] = 'W'.code.toByte()
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()
        // "fmt "
        header[12] = 'f'.code.toByte()
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()
        writeIntLE(header, 16, 16) // PCM subchunk size
        writeShortLE(header, 20, 1) // AudioFormat = 1 (PCM)
        writeShortLE(header, 22, safeChannels)
        writeIntLE(header, 24, safeRate)
        writeIntLE(header, 28, byteRate)
        writeShortLE(header, 32, blockAlign)
        writeShortLE(header, 34, safeBits)
        // "data"
        header[36] = 'd'.code.toByte()
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'a'.code.toByte()
        writeIntLE(header, 40, safePcm)
        return header
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }
}

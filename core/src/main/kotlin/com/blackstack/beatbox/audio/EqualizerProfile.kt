package com.blackstack.beatbox.audio

import com.blackstack.beatbox.EQPreset
import kotlin.math.ln

/** Standard 10-band ISO graphic equalizer center frequencies (Hz). */
val EQ_BAND_FREQUENCIES_HZ: IntArray = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

/** Compact UI labels corresponding to [EQ_BAND_FREQUENCIES_HZ]. */
val EQ_BAND_LABELS: List<String> = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

const val EQ_MIN_DB: Float = -12f
const val EQ_MAX_DB: Float = 12f
const val EQ_PREAMP_MIN_DB: Float = -6f
const val EQ_PREAMP_MAX_DB: Float = 6f

/** Default 10-band gain curve (dB) for each [EQPreset]. */
fun EQPreset.defaultTenBandGainsDb(): FloatArray = when (this) {
    EQPreset.NONE -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    EQPreset.BASS_BOOST -> floatArrayOf(6f, 5.5f, 4.5f, 2f, 0f, -0.5f, 0f, 0.5f, 1f, 1f)
    EQPreset.VOCAL -> floatArrayOf(-2.5f, -2f, -1f, 1f, 3.5f, 4.5f, 3.5f, 1.5f, 0.5f, 0f)
    EQPreset.TREBLE -> floatArrayOf(-1f, -0.5f, 0f, 0f, 0.5f, 1.5f, 3f, 5f, 6f, 6.5f)
    EQPreset.LOUDNESS -> floatArrayOf(5f, 4f, 2f, 0f, -0.5f, 0f, 1.5f, 3f, 4.5f, 4.5f)
    EQPreset.ELECTRONIC -> floatArrayOf(5.5f, 4.5f, 2f, -1f, -1.5f, 1f, 2.5f, 3.5f, 4.5f, 5f)
    EQPreset.ROCK -> floatArrayOf(4.5f, 3.5f, 1.5f, -1f, -1.5f, 0.5f, 2.5f, 4f, 4.5f, 4f)
    EQPreset.ACOUSTIC -> floatArrayOf(2.5f, 2f, 1f, 1.5f, 2f, 1.5f, 2.5f, 3f, 2.5f, 1.5f)
    EQPreset.CAR -> floatArrayOf(5f, 4f, 2.5f, 0.5f, -1f, -0.5f, 1f, 2.5f, 3.5f, 3f)
    EQPreset.HEADPHONES -> floatArrayOf(3f, 2f, 0.5f, -0.5f, 0f, 1f, 2f, 3f, 2.5f, 2f)
    EQPreset.CUSTOM -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
}

/** Full cross-platform DSP configuration (10-band EQ + preamp + FX + L/R balance). */
data class AudioDspConfig(
    val preset: EQPreset = EQPreset.NONE,
    val bandsDb: List<Float> = List(EQ_BAND_FREQUENCIES_HZ.size) { 0f },
    val preampDb: Float = 0f,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val channelBalance: Float = 0f,
) {
    fun effectiveTenBandsDb(): FloatArray =
        if (preset == EQPreset.CUSTOM) {
            FloatArray(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
                bandsDb.getOrElse(idx) { 0f }.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
            }
        } else {
            preset.defaultTenBandGainsDb()
        }

    fun sanitized(): AudioDspConfig {
        val safeBands = List(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
            bandsDb.getOrElse(idx) { 0f }.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
        }
        return copy(
            bandsDb = safeBands,
            preampDb = preampDb.coerceIn(EQ_PREAMP_MIN_DB, EQ_PREAMP_MAX_DB),
            bassBoostStrength = bassBoostStrength.coerceIn(0, 1000),
            virtualizerStrength = virtualizerStrength.coerceIn(0, 1000),
            channelBalance = channelBalance.coerceIn(-1f, 1f),
        )
    }
}

/** Pure DSP math and compact R8-safe serialization helpers. */
object EqualizerMath {

    /**
     * Maps 10 standard ISO EQ bands onto arbitrary hardware band center
     * frequencies (e.g., 5-band or 10-band Android `Equalizer`) using
     * log-frequency linear interpolation.
     */
    fun mapTenBandsToHardwareBands(
        tenBandsDb: FloatArray,
        hardwareCenterFreqsHz: IntArray,
    ): FloatArray {
        if (hardwareCenterFreqsHz.isEmpty()) return FloatArray(0)
        val srcFreqs = EQ_BAND_FREQUENCIES_HZ
        val lastIdx = srcFreqs.lastIndex
        return FloatArray(hardwareCenterFreqsHz.size) { hwIdx ->
            val targetHz = hardwareCenterFreqsHz[hwIdx].coerceAtLeast(20).toDouble()
            when {
                targetHz <= srcFreqs.first() -> tenBandsDb.getOrElse(0) { 0f }
                targetHz >= srcFreqs.last() -> tenBandsDb.getOrElse(lastIdx) { 0f }
                else -> {
                    val logTarget = ln(targetHz)
                    var out = 0f
                    for (i in 0 until lastIdx) {
                        val f0 = srcFreqs[i].toDouble()
                        val f1 = srcFreqs[i + 1].toDouble()
                        if (targetHz in f0..f1) {
                            val log0 = ln(f0)
                            val log1 = ln(f1)
                            val t = ((logTarget - log0) / (log1 - log0)).toFloat().coerceIn(0f, 1f)
                            val g0 = tenBandsDb.getOrElse(i) { 0f }
                            val g1 = tenBandsDb.getOrElse(i + 1) { 0f }
                            out = g0 + (g1 - g0) * t
                            break
                        }
                    }
                    out.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
                }
            }
        }
    }

    /** Computes stereo `(left, right)` gains for `balance in [-1f, +1f]`. */
    fun channelVolumes(balance: Float, masterVolume: Float = 1f): Pair<Float, Float> {
        val m = masterVolume.coerceIn(0f, 1f)
        val b = balance.coerceIn(-1f, 1f)
        val left = (if (b > 0f) 1f - b else 1f) * m
        val right = (if (b < 0f) 1f + b else 1f) * m
        return left.coerceIn(0f, 1f) to right.coerceIn(0f, 1f)
    }

    /** Smoothly upgrades legacy 3-band `(low, mid, high)` dB values into 10 bands. */
    fun upgradeLegacyThreeBandToTen(lowDb: Float, midDb: Float, highDb: Float): FloatArray {
        val l = lowDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
        val m = midDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
        val h = highDb.coerceIn(EQ_MIN_DB, EQ_MAX_DB)
        return FloatArray(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
            val pos = idx.toFloat() / (EQ_BAND_FREQUENCIES_HZ.lastIndex).toFloat()
            if (pos <= 0.5f) {
                val t = pos * 2f
                l + (m - l) * t
            } else {
                val t = (pos - 0.5f) * 2f
                m + (h - m) * t
            }
        }
    }

    /** Encodes [AudioDspConfig] into a compact, R8-safe delimited string. */
    fun encodeConfig(config: AudioDspConfig): String {
        val safe = config.sanitized()
        val bands = safe.bandsDb.joinToString(",") { "%.2f".format(java.util.Locale.ROOT, it) }
        return listOf(
            "v1",
            safe.preset.name,
            bands,
            "%.2f".format(java.util.Locale.ROOT, safe.preampDb),
            safe.bassBoostStrength.toString(),
            safe.virtualizerStrength.toString(),
            "%.3f".format(java.util.Locale.ROOT, safe.channelBalance),
        ).joinToString("|")
    }

    /** Decodes a string produced by [encodeConfig]; returns `null` if malformed. */
    fun decodeConfig(raw: String?): AudioDspConfig? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split('|')
        if (parts.size < 7 || parts[0] != "v1") return null
        val preset = runCatching { EQPreset.valueOf(parts[1]) }.getOrNull() ?: EQPreset.NONE
        val parsedBands = parts[2].split(',').map { it.trim().toFloatOrNull() ?: 0f }
        val bands = List(EQ_BAND_FREQUENCIES_HZ.size) { idx -> parsedBands.getOrElse(idx) { 0f } }
        val preamp = parts[3].toFloatOrNull() ?: 0f
        val bass = parts[4].toIntOrNull() ?: 0
        val virt = parts[5].toIntOrNull() ?: 0
        val balance = parts[6].toFloatOrNull() ?: 0f
        return AudioDspConfig(
            preset = preset,
            bandsDb = bands,
            preampDb = preamp,
            bassBoostStrength = bass,
            virtualizerStrength = virt,
            channelBalance = balance,
        ).sanitized()
    }
}

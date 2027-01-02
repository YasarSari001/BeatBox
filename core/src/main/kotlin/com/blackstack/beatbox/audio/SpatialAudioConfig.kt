package com.blackstack.beatbox.audio

import kotlin.math.abs
import kotlin.math.tanh

/** Acoustic room / concert reverb presets shared by Android and Desktop. */
enum class ReverbEnvironment {
    NONE,
    SMALL_ROOM,
    STUDIO,
    CONCERT_HALL,
    LARGE_ARENA,
    ;

    companion object {
        fun fromName(raw: String?): ReverbEnvironment =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

/** Spatial & comfort audio settings (Reverb + Mono + Night Mode DRC). */
data class SpatialAudioConfig(
    val reverb: ReverbEnvironment = ReverbEnvironment.NONE,
    val monoAudio: Boolean = false,
    val nightModeDrc: Boolean = false,
)

/** Pure DSP math for mono downmixing and soft-knee night mode DRC. */
object SpatialAudioMath {

    fun applyMonoDownmix(left: Double, right: Double): Double = (left + right) * 0.5

    /**
     * Gentle dynamic range compression for late-night listening:
     * lifts quiet details while softly capping peaks inside `[-0.85, +0.85]`.
     */
    fun applyNightDrcSample(sample: Double): Double {
        val x = sample.coerceIn(-1.0, 1.0)
        val mag = abs(x)
        val lifted = if (mag < 0.25) x * 1.45 else x * 1.15
        return (tanh(lifted * 1.25) * 0.85).coerceIn(-0.85, 0.85)
    }
}

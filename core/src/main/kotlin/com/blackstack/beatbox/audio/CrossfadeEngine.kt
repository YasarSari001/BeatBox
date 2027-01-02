package com.blackstack.beatbox.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** DJ crossfade transition curves shared by Android and Desktop. */
enum class CrossfadeCurve {
    CONSTANT_POWER,
    S_CURVE,
    DJ_SMOOTH,
    LINEAR,
    ;

    /**
     * Computes `(outgoingGain, incomingGain)` for normalized progress `[0f, 1f]`.
     * Both values are safely clamped to `[0f, 1f]`.
     */
    fun gainsAt(progress: Float): Pair<Float, Float> {
        val t = progress.coerceIn(0f, 1f)
        val (outGain, inGain) = when (this) {
            LINEAR -> (1f - t) to t
            CONSTANT_POWER -> {
                val angle = t * (PI / 2.0)
                cos(angle).toFloat() to sin(angle).toFloat()
            }
            S_CURVE -> {
                val s = t * t * (3f - 2f * t)
                (1f - s) to s
            }
            DJ_SMOOTH -> {
                val outAngle = t.toDouble().pow(1.35) * (PI / 2.0)
                val inAngle = t.toDouble().pow(0.78) * (PI / 2.0)
                cos(outAngle).toFloat() to sin(inAngle).toFloat()
            }
        }
        return outGain.coerceIn(0f, 1f) to inGain.coerceIn(0f, 1f)
    }

    companion object {
        fun fromName(raw: String?): CrossfadeCurve =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CONSTANT_POWER
    }
}

/** Leading and trailing silence detector based on waveform amplitude envelopes. */
object SilenceTrimmer {
    const val MIN_CROSSFADE_SEC = 1
    const val MAX_CROSSFADE_SEC = 12
    const val DEFAULT_CROSSFADE_SEC = 3

    /**
     * Finds `(leadingTrimMs, trailingTrimMs)` from a waveform envelope.
     * Very short trims (`< 600ms`) return `0L`, and each side is capped at
     * `22%` of total track duration to avoid skipping quiet intros/outros.
     */
    fun findTrimBoundsMs(
        envelope: FloatArray,
        durationMs: Long,
        silenceThreshold: Float = 0.20f,
    ): Pair<Long, Long> {
        if (envelope.size < 4 || durationMs < 12_000L) return 0L to 0L
        val firstLoud = envelope.indexOfFirst { it >= silenceThreshold }
        val lastLoud = envelope.indexOfLast { it >= silenceThreshold }
        if (firstLoud < 0 || lastLoud < 0 || lastLoud < firstLoud) return 0L to 0L

        val maxSideMs = (durationMs * 0.22).toLong()
        val rawLeadMs = ((firstLoud.toDouble() / envelope.size) * durationMs).toLong()
        val trailBars = (envelope.lastIndex - lastLoud).coerceAtLeast(0)
        val rawTrailMs = ((trailBars.toDouble() / envelope.size) * durationMs).toLong()

        val leadMs = if (rawLeadMs < 600L) 0L else rawLeadMs.coerceAtMost(maxSideMs)
        val trailMs = if (rawTrailMs < 600L) 0L else rawTrailMs.coerceAtMost(maxSideMs)
        return leadMs to trailMs
    }
}

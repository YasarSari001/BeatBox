package com.blackstack.beatbox

import com.blackstack.beatbox.audio.CrossfadeCurve
import com.blackstack.beatbox.audio.SilenceTrimmer
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

class CrossfadeAndSilenceTest : StringSpec({

    "all crossfade curves hit exact endpoints" {
        CrossfadeCurve.entries.forEach { curve ->
            val start = curve.gainsAt(0f)
            val end = curve.gainsAt(1f)
            abs(start.first - 1f) shouldBeLessThan 0.001f
            abs(start.second - 0f) shouldBeLessThan 0.001f
            abs(end.first - 0f) shouldBeLessThan 0.001f
            abs(end.second - 1f) shouldBeLessThan 0.001f
        }
    }

    "constant power preserves unit energy at midpoint" {
        val (outG, inG) = CrossfadeCurve.CONSTANT_POWER.gainsAt(0.5f)
        val energy = outG * outG + inG * inG
        abs(energy - 1f) shouldBeLessThan 0.01f
    }

    "silence trimmer detects leading and trailing silence and caps sides" {
        val env = FloatArray(100) { i ->
            when {
                i < 10 -> 0.05f
                i > 90 -> 0.05f
                else -> 0.6f
            }
        }
        val (lead, trail) = SilenceTrimmer.findTrimBoundsMs(env, durationMs = 100_000L)
        lead shouldBe 10_000L
        trail shouldBe 9_000L

        val verySilent = FloatArray(100) { i -> if (i in 45..55) 0.7f else 0.05f }
        val (cappedLead, cappedTrail) = SilenceTrimmer.findTrimBoundsMs(verySilent, durationMs = 100_000L)
        cappedLead shouldBe 22_000L
        cappedTrail shouldBe 22_000L
    }
})

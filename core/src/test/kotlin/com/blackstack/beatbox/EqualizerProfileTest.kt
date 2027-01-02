package com.blackstack.beatbox

import com.blackstack.beatbox.audio.AudioDspConfig
import com.blackstack.beatbox.audio.EQ_BAND_FREQUENCIES_HZ
import com.blackstack.beatbox.audio.EqualizerMath
import com.blackstack.beatbox.audio.defaultTenBandGainsDb
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

class EqualizerProfileTest : StringSpec({

    "every EQPreset provides 10 valid bands" {
        EQPreset.entries.forEach { preset ->
            preset.defaultTenBandGainsDb().size shouldBe EQ_BAND_FREQUENCIES_HZ.size
        }
    }

    "maps 10 bands onto 5 hardware bands accurately" {
        val ten = floatArrayOf(6f, 6f, 4f, 2f, 0f, 0f, 2f, 4f, 6f, 6f)
        val hw = intArrayOf(60, 230, 910, 3600, 14000)
        val mapped = EqualizerMath.mapTenBandsToHardwareBands(ten, hw)
        mapped.size shouldBe 5
        abs(mapped[0] - 6f) shouldBeLessThan 0.5f
        abs(mapped[2] - 0f) shouldBeLessThan 0.5f
        abs(mapped[4] - 6f) shouldBeLessThan 0.5f
    }

    "computes stereo channel balance volumes" {
        EqualizerMath.channelVolumes(0f, 1f) shouldBe (1f to 1f)
        EqualizerMath.channelVolumes(-1f, 1f) shouldBe (1f to 0f)
        EqualizerMath.channelVolumes(1f, 1f) shouldBe (0f to 1f)
        abs(EqualizerMath.channelVolumes(-0.5f, 0.8f).first - 0.8f) shouldBeLessThan 0.001f
        abs(EqualizerMath.channelVolumes(-0.5f, 0.8f).second - 0.4f) shouldBeLessThan 0.001f
    }

    "encodes and decodes AudioDspConfig round-trip" {
        val original = AudioDspConfig(
            preset = EQPreset.CUSTOM,
            bandsDb = listOf(4f, 2f, 0f, -1f, -2f, 0f, 1.5f, 3f, 4.5f, 5f),
            preampDb = 2.5f,
            bassBoostStrength = 600,
            virtualizerStrength = 450,
            channelBalance = -0.25f,
        )
        val decoded = EqualizerMath.decodeConfig(EqualizerMath.encodeConfig(original))
        decoded shouldBe original
    }
})

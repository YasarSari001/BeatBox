package com.blackstack.beatbox

import com.blackstack.beatbox.audio.MoodMixEngine
import com.blackstack.beatbox.audio.MoodMixInput
import com.blackstack.beatbox.audio.MoodMixType
import com.blackstack.beatbox.audio.TrackAudioFeatures
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

class MoodMixEngineTest : StringSpec({

    "recommends mood based on listening hour" {
        MoodMixEngine.recommendedMoodForHour(8) shouldBe MoodMixType.ENERGY_BOOST
        MoodMixEngine.recommendedMoodForHour(13) shouldBe MoodMixType.FOCUS
        MoodMixEngine.recommendedMoodForHour(18) shouldBe MoodMixType.WORKOUT
        MoodMixEngine.recommendedMoodForHour(23) shouldBe MoodMixType.NIGHT_CHILL
        MoodMixEngine.recommendedMoodForHour(2) shouldBe MoodMixType.NIGHT_CHILL
    }

    "places recommended mood first and classifies by BPM and keywords" {
        val inputs = listOf(
            MoodMixInput("gym", "Phonk Gym Pump", "DJ Hard", "Workout", "Sports", 180_000, features = TrackAudioFeatures(146, 0.9f, 0.6f)),
            MoodMixInput("study", "Lofi Piano Study", "Focus Lab", "Chill", "Study", 240_000, features = TrackAudioFeatures(90, 0.4f, 0.2f)),
            MoodMixInput("night", "Rainy Midnight Acoustic", "Moon", "Night", "Sleep", 260_000, features = TrackAudioFeatures(68, 0.2f, 0.2f)),
            MoodMixInput("energy", "Summer Dance Party", "Club", "Pop Hits", "Dance", 200_000, features = TrackAudioFeatures(124, 0.72f, 0.5f)),
        )
        val mixes = MoodMixEngine.buildMixes(inputs, hourOfDay = 19, maxTracksPerMix = 2)
        mixes shouldHaveSize 4
        mixes.first().type shouldBe MoodMixType.WORKOUT
        mixes.first().isRecommendedNow shouldBe true
        mixes.first().tracks.first() shouldBe "gym"
        mixes.first { it.type == MoodMixType.FOCUS }.tracks.first() shouldBe "study"
        mixes.first { it.type == MoodMixType.NIGHT_CHILL }.tracks.first() shouldBe "night"
        mixes.first { it.type == MoodMixType.ENERGY_BOOST }.tracks.first() shouldBe "energy"
    }

    "estimates waveform features with rescaling from extractor range" {
        val loud = FloatArray(32) { if (it % 2 == 0) 0.95f else 0.75f }
        val quiet = FloatArray(32) { 0.20f }
        val loudFeat = MoodMixEngine.estimateFeaturesFromWaveform(loud)
        val quietFeat = MoodMixEngine.estimateFeaturesFromWaveform(quiet)
        loudFeat.energy shouldBeGreaterThan 0.7f
        quietFeat.energy shouldBeLessThan 0.15f
    }
})

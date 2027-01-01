package com.blackstack.beatbox.audio

import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BeatSpectrumAnalyzerTest {

    @Test
    fun `detects beat pulses and estimates bpm around 120`() {
        val analyzer = BeatSpectrumAnalyzer(bandCount = 15)
        var t = 1_000L
        var lastBpm = 0
        var triggers = 0

        repeat(10) {
            // Güçlü bas vuruşu
            val kick = FloatArray(15) { if (it < 4) 0.95f else 0.1f }
            val frame = analyzer.processNormalizedBands(kick, t)
            if (frame.beatPulse == 1f) triggers++
            lastBpm = frame.estimatedBpm
            // Aradaki sakin anlar (500ms = 120 BPM)
            val quiet = FloatArray(15) { 0.05f }
            repeat(4) { step ->
                analyzer.processNormalizedBands(quiet, t + (step + 1) * 100L)
            }
            t += 500L
        }

        triggers shouldBe 10
        lastBpm shouldBeInRange 110..130
    }

    @Test
    fun `processAndroidFft extracts normalized bands and peak hold`() {
        val analyzer = BeatSpectrumAnalyzer(bandCount = 15)
        val fft = ByteArray(256)
        // Alt-orta frekans binlerine enerji ver
        for (k in 2..12) {
            fft[k * 2] = 70
            fft[k * 2 + 1] = 35
        }
        val frame = analyzer.processAndroidFft(fft, sampleRateMhz = 44_100_000, nowMs = 500L)
        frame.level shouldBeGreaterThan 0.05f
        val peaksAfterHit = frame.peaks.maxOrNull() ?: 0f
        peaksAfterHit shouldBeGreaterThan 0.1f

        val silent = analyzer.processAndroidFft(ByteArray(256), sampleRateMhz = 44_100_000, nowMs = 560L)
        // Peak hold ilk karelerde yüksek kalmalı
        (silent.peaks.maxOrNull() ?: 0f) shouldBeGreaterThan 0.1f
    }

    @Test
    fun `interpolates smoothly between bands`() {
        val bands = floatArrayOf(0f, 1f, 0f)
        BeatSpectrumAnalyzer.sampleInterpolated(bands, 0.25f) shouldBe 0.5f
        BeatSpectrumAnalyzer.sampleInterpolated(bands, 0.5f) shouldBe 1f
    }
}

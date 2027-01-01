package com.blackstack.beatbox.audio

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** Android ve masaüstü için ortak görselleştirici stilleri. */
enum class VisualizerStyle {
    BARS,
    AURORA_WAVE,
    RADIAL_RING,
    MINIMAL_LINE,
}

/** Tek bir analiz karesinin çıktısı. */
data class SpectrumFrame(
    val level: Float,
    val bands: FloatArray,
    val peaks: FloatArray,
    val beatPulse: Float,
    val estimatedBpm: Int,
)

/**
 * Gerçek FFT verisini (veya hazır bant enerjilerini) logaritmik frekans
 * bantlarına dönüştüren, otomatik kazanç (AGC), tepe noktası (peak-hold) ve
 * bas vuruşu (beat/kick) algılama sağlayan saf Kotlin analizci.
 */
class BeatSpectrumAnalyzer(private val bandCount: Int = 15) {

    private val smoothed = FloatArray(bandCount)
    private val peaks = FloatArray(bandCount)
    private val peakHoldFrames = IntArray(bandCount)
    private val scratchRaw = FloatArray(bandCount)

    private var agcPeak = 24f
    private var prevBassEnergy = 0f
    private var bassAvg = 0.05f
    private var beatPulse = 0f
    private var lastBeatMs = 0L
    private val beatIntervals = ArrayDeque<Long>()
    private var estimatedBpm = 0

    fun reset() {
        smoothed.fill(0f)
        peaks.fill(0f)
        peakHoldFrames.fill(0)
        agcPeak = 24f
        prevBassEnergy = 0f
        bassAvg = 0.05f
        beatPulse = 0f
        lastBeatMs = 0L
        beatIntervals.clear()
        estimatedBpm = 0
    }

    /**
     * Android `Visualizer.onFftDataCapture` ham byte dizisini işler.
     *
     * Biçim: `[DC, Nyq, Re1, Im1, Re2, Im2, ...]`.
     */
    fun processAndroidFft(fft: ByteArray, sampleRateMhz: Int, nowMs: Long): SpectrumFrame {
        val bins = fft.size / 2
        if (bins <= 2) {
            return processNormalizedBands(scratchRaw.apply { fill(0f) }, nowMs)
        }
        val sampleRateHz = (sampleRateMhz / 1000.0).coerceAtLeast(8_000.0)
        val nyquist = sampleRateHz / 2.0
        val minFreq = 45.0
        val maxFreq = nyquist.coerceAtMost(14_000.0)
        val ratio = (maxFreq / minFreq).coerceAtLeast(2.0)

        var frameMax = 1f
        for (band in 0 until bandCount) {
            val fLow = minFreq * ratio.pow(band.toDouble() / bandCount.toDouble())
            val fHigh = minFreq * ratio.pow((band + 1).toDouble() / bandCount.toDouble())
            val startBin = ((fLow / nyquist) * bins).toInt().coerceIn(1, bins - 1)
            val endBin = ((fHigh / nyquist) * bins).toInt().coerceIn(startBin + 1, bins)
            var sum = 0f
            var count = 0
            for (k in startBin until endBin) {
                val re = fft[k * 2].toFloat()
                val im = fft[k * 2 + 1].toFloat()
                sum += hypot(re, im)
                count++
            }
            val mag = if (count > 0) sum / count else 0f
            scratchRaw[band] = mag
            if (mag > frameMax) frameMax = mag
        }

        // Otomatik kazanç (AGC): sessiz parçalarda yükselir, gürültülülerde kırpmaz.
        agcPeak = if (frameMax > agcPeak) {
            agcPeak * 0.45f + frameMax * 0.55f
        } else {
            (agcPeak * 0.992f).coerceAtLeast(18f)
        }

        for (i in 0 until bandCount) {
            val scaled = (scratchRaw[i] / agcPeak).coerceIn(0f, 1.2f)
            // Hafif log sıkıştırma: tiz ayrıntıları kaybetmeden basları korur.
            val compressed = (log10(1.0 + scaled * 9.0) / log10(10.0)).toFloat().coerceIn(0f, 1f)
            scratchRaw[i] = if (compressed < 0.04f) 0f else compressed
        }

        return processNormalizedBands(scratchRaw, nowMs)
    }

    /**
     * Masaüstü `AudioEngine.bands` gibi halihazırda 0..1 aralığında bant
     * enerjisi sağlayan kaynaklar için ortak yumuşatma, peak-hold ve beat tespiti.
     */
    fun processNormalizedBands(input: FloatArray, nowMs: Long): SpectrumFrame {
        var total = 0f
        for (i in 0 until bandCount) {
            val target = input.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            val prev = smoothed[i]
            val next = if (target > prev) {
                prev + (target - prev) * 0.68f // Hızlı yükseliş (attack)
            } else {
                prev * 0.84f // Yumuşak düşüş (decay)
            }
            smoothed[i] = if (next < 0.005f) 0f else next
            total += smoothed[i]

            if (smoothed[i] >= peaks[i]) {
                peaks[i] = smoothed[i]
                peakHoldFrames[i] = 10
            } else if (peakHoldFrames[i] > 0) {
                peakHoldFrames[i]--
            } else {
                peaks[i] = (peaks[i] - 0.025f).coerceAtLeast(smoothed[i])
            }
        }

        // Alt frekans (ilk ~%22 bant) üzerinden spectral-flux kick / beat algılama.
        val bassEnd = (bandCount / 4).coerceAtLeast(2)
        var bass = 0f
        for (i in 0 until bassEnd) bass += smoothed[i]
        bass /= bassEnd

        val flux = (bass - prevBassEnergy).coerceAtLeast(0f)
        prevBassEnergy = bass
        bassAvg = bassAvg * 0.92f + bass * 0.08f
        val threshold = (bassAvg * 0.34f).coerceAtLeast(0.08f)

        val elapsed = nowMs - lastBeatMs
        if (flux > threshold && bass > 0.22f && elapsed >= 260L) {
            beatPulse = 1f
            if (lastBeatMs > 0L && elapsed in 280L..1_500L) {
                beatIntervals.addLast(elapsed)
                while (beatIntervals.size > 8) beatIntervals.removeFirst()
                val avgMs = beatIntervals.average()
                estimatedBpm = (60_000.0 / avgMs).roundToInt().coerceIn(50, 220)
            }
            lastBeatMs = nowMs
        } else {
            beatPulse = (beatPulse * 0.82f).let { if (it < 0.01f) 0f else it }
        }

        val level = (total / bandCount).coerceIn(0f, 1f)
        return SpectrumFrame(
            level = level,
            bands = smoothed,
            peaks = peaks,
            beatPulse = beatPulse,
            estimatedBpm = estimatedBpm,
        )
    }

    /** İki bandın orta noktasını güvenli biçimde okur (daha yüksek çözünürlüklü çizimler için). */
    companion object {
        fun sampleInterpolated(bands: FloatArray, fraction: Float): Float {
            if (bands.isEmpty()) return 0f
            val f = fraction.coerceIn(0f, 1f) * (bands.size - 1)
            val low = f.toInt().coerceIn(0, bands.lastIndex)
            val high = (low + 1).coerceIn(0, bands.lastIndex)
            val t = f - low
            return (bands[low] * (1f - t) + bands[high] * t).coerceIn(0f, 1f)
        }
    }
}

package com.blackstack.beatbox.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.blackstack.beatbox.audio.BeatSpectrumAnalyzer
import com.blackstack.beatbox.audio.VisualizerStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ortak [BeatSpectrumAnalyzer] ile peak-hold, beat algılama ve 4 görsel stil
 * (Spektrum Çubukları, Aurora Wave, Dairesel Hale, Minimal Çizgi) sunan
 * masaüstü görselleştirici.
 */
@Composable
fun Visualizer(
    engine: AudioEngine,
    isPlaying: Boolean,
    accent: Color,
    secondary: Color,
    modifier: Modifier = Modifier,
    barCount: Int = BAND_COUNT,
    performanceMode: Boolean = false,
    style: VisualizerStyle = VisualizerStyle.BARS,
) {
    val analyzer = remember(barCount) { BeatSpectrumAnalyzer(bandCount = barCount.coerceAtLeast(8)) }
    val values = remember(barCount) { FloatArray(barCount) }
    val peakValues = remember(barCount) { FloatArray(barCount) }
    var beatPulse by remember { mutableFloatStateOf(0f) }
    var level by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, performanceMode, barCount) {
        if (!isPlaying) analyzer.reset()
        while (true) {
            if (isPlaying) {
                val res = analyzer.processNormalizedBands(engine.bands, System.currentTimeMillis())
                for (i in 0 until barCount) {
                    values[i] = res.bands.getOrElse(i) { 0f }
                    peakValues[i] = res.peaks.getOrElse(i) { 0f }
                }
                beatPulse = res.beatPulse
                level = res.level
            } else {
                for (i in 0 until barCount) {
                    val idle = idleShape(i, barCount)
                    values[i] = values[i] * 0.85f + idle * 0.15f
                    peakValues[i] = values[i]
                }
                beatPulse = 0f
                level = 0f
            }
            frame++
            when {
                performanceMode -> delay(150L)
                isPlaying -> withFrameNanos { }
                else -> delay(120L)
            }
        }
    }

    Box(modifier) {
        val topPath = remember { Path() }
        val bottomPath = remember { Path() }
        val waveBrush = remember(accent, secondary) {
            Brush.horizontalGradient(listOf(accent, secondary, accent))
        }
        Canvas(Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frame
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val centerY = h / 2f
            val brush = Brush.verticalGradient(
                colors = listOf(secondary, accent, accent.copy(alpha = 0.55f)),
                startY = 0f,
                endY = h,
            )

            when (style) {
                VisualizerStyle.BARS -> {
                    val count = barCount.coerceAtLeast(1)
                    val slot = w / count
                    val barWidth = (slot * 0.52f).coerceAtLeast(2f)
                    val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    val maxH = h * (0.86f + beatPulse * 0.12f)
                    for (index in 0 until count) {
                        val amp = values.getOrElse(index) { 0f }.coerceIn(0f, 1f)
                        val peak = peakValues.getOrElse(index) { amp }.coerceIn(amp, 1f)
                        val height = (maxH * (0.08f + amp * 0.92f)).coerceAtLeast(h * 0.06f)
                        val left = index * slot + (slot - barWidth) / 2f
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(left, centerY - height / 2f),
                            size = Size(barWidth, height),
                            cornerRadius = radius,
                            alpha = if (isPlaying) 0.58f + amp * 0.42f else 0.42f,
                        )
                        if (isPlaying && peak > amp + 0.04f) {
                            val capY = (centerY - (maxH * peak) / 2f - 2f).coerceAtLeast(0f)
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.85f),
                                topLeft = Offset(left, capY),
                                size = Size(barWidth, 2f),
                                cornerRadius = CornerRadius(1f, 1f),
                            )
                        }
                    }
                }

                VisualizerStyle.AURORA_WAVE -> {
                    val steps = 32
                    topPath.reset()
                    bottomPath.reset()
                    for (i in 0..steps) {
                        val f = i.toFloat() / steps
                        val env = sin(f * PI).toFloat()
                        val amp = BeatSpectrumAnalyzer.sampleInterpolated(values, f) * env * (0.82f + beatPulse * 0.18f)
                        val x = f * w
                        val dy = amp * (h * 0.46f)
                        if (i == 0) {
                            topPath.moveTo(x, centerY - dy)
                            bottomPath.moveTo(x, centerY + dy)
                        } else {
                            topPath.lineTo(x, centerY - dy)
                            bottomPath.lineTo(x, centerY + dy)
                        }
                    }
                    drawPath(topPath, waveBrush, style = Stroke(2.2f, cap = StrokeCap.Round), alpha = 0.92f)
                    drawPath(bottomPath, waveBrush, style = Stroke(1.8f, cap = StrokeCap.Round), alpha = 0.55f)
                    drawLine(waveBrush, Offset(0f, centerY), Offset(w, centerY), strokeWidth = 1f, alpha = 0.25f + level * 0.35f)
                }

                VisualizerStyle.RADIAL_RING -> {
                    val cx = w / 2f
                    val baseR = (minOf(w, h) * 0.30f) * (1f + beatPulse * 0.12f)
                    val maxSpike = minOf(w, h) * 0.20f
                    val count = 24
                    drawCircle(accent.copy(alpha = 0.16f + beatPulse * 0.22f), baseR * 0.92f, Offset(cx, centerY))
                    for (i in 0 until count) {
                        val angle = (i.toFloat() / count) * (2f * PI.toFloat())
                        val f = abs(((i.toFloat() / count) * 2f) - 1f)
                        val amp = BeatSpectrumAnalyzer.sampleInterpolated(values, f)
                        val cosA = cos(angle)
                        val sinA = sin(angle)
                        drawLine(
                            color = if (i % 2 == 0) accent else secondary,
                            start = Offset(cx + cosA * baseR, centerY + sinA * baseR),
                            end = Offset(cx + cosA * (baseR + amp * maxSpike), centerY + sinA * (baseR + amp * maxSpike)),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round,
                            alpha = 0.65f + amp * 0.35f,
                        )
                    }
                }

                VisualizerStyle.MINIMAL_LINE -> {
                    val steps = 32
                    topPath.reset()
                    for (i in 0..steps) {
                        val f = i.toFloat() / steps
                        val amp = BeatSpectrumAnalyzer.sampleInterpolated(values, f)
                        val sign = if (i % 2 == 0) 1f else -1f
                        val y = centerY + sign * amp * (h * 0.40f) * sin(f * PI).toFloat()
                        if (i == 0) topPath.moveTo(f * w, y) else topPath.lineTo(f * w, y)
                    }
                    drawPath(topPath, waveBrush, style = Stroke(2f, cap = StrokeCap.Round), alpha = 0.92f)
                }
            }
        }
    }
}

/** Çalma yokken görünen sabit eko şekli (ortada uzun, kenarlara doğru kısalır). */
private fun idleShape(index: Int, count: Int): Float {
    val center = (count - 1) / 2f
    val distance = abs(index - center) / center.coerceAtLeast(1f)
    return (0.55f - distance * 0.38f).coerceAtLeast(0.12f)
}

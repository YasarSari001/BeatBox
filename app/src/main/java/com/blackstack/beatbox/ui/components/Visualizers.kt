package com.blackstack.beatbox.ui.components

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blackstack.beatbox.audio.BeatSpectrumAnalyzer
import com.blackstack.beatbox.audio.VisualizerStyle
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** MediaPlaybackService'in her turda ürettiği visualizer örnek sayısı. */
const val VISUALIZER_BUCKETS = 15

const val PREF_VISUALIZER_STYLE = "visualizer_style"
const val PREF_AMBIENT_EDGE_AURA = "ambient_edge_aura"
const val PREF_VINYL_MODE = "player_vinyl_mode"

fun loadVisualizerStyle(prefs: SharedPreferences): VisualizerStyle {
    val raw = prefs.getString(PREF_VISUALIZER_STYLE, VisualizerStyle.BARS.name)
    return runCatching { VisualizerStyle.valueOf(raw ?: VisualizerStyle.BARS.name) }
        .getOrDefault(VisualizerStyle.BARS)
}

/**
 * Tek `Canvas` üzerinde çalışan, gerçek FFT + AGC + peak-hold + beatPulse
 * destekli 4 stilli görselleştirici:
 * - [VisualizerStyle.BARS]: Tepe noktası şapkalı neon spektrum çubukları.
 * - [VisualizerStyle.AURORA_WAVE]: Simetrik çift akışkan aurora dalgası.
 * - [VisualizerStyle.RADIAL_RING]: Bas vuruşuna duyarlı dairesel hale.
 * - [VisualizerStyle.MINIMAL_LINE]: Sade Hi-Fi osiloskop çizgisi.
 */
@Composable
fun EnhancedRealTimeVisualizer(
    isPlaying: Boolean,
    level: Float,
    waveform: FloatArray,
    modifier: Modifier = Modifier,
    peaks: FloatArray = waveform,
    beatPulse: Float = 0f,
    styleOverride: VisualizerStyle? = null,
    visualizerState: VisualizerState? = null,
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
    }
    var tempoVizEnabled by remember(prefs) {
        mutableStateOf(prefs.getBoolean("tempo_visualization", true))
    }
    var savedStyle by remember(prefs) { mutableStateOf(loadVisualizerStyle(prefs)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "tempo_visualization" -> tempoVizEnabled = sp.getBoolean("tempo_visualization", true)
                PREF_VISUALIZER_STYLE -> savedStyle = loadVisualizerStyle(sp)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val style = styleOverride ?: savedStyle
    val performanceMode = rememberPerformanceMode()
    val reducedMotion = LocalReducedMotion.current
    val animated = tempoVizEnabled && !performanceMode && !reducedMotion && isPlaying
    val hasRealData = remember(waveform, visualizerState) {
        visualizerState != null || waveform.any { it > 0.01f }
    }

    // Yalnızca gerçek FFT verisi yokken (ör. mikrofon izni reddedildiğinde) nazik yedek faz yürütülür.
    var fallbackPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated, hasRealData) {
        if (!animated || hasRealData) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val dtSec = if (lastNanos == 0L) 0f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastNanos = nowNanos
                fallbackPhase = (fallbackPhase + dtSec * 3.33f) % (2f * PI.toFloat())
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val glowBrush = remember(primary, secondary) {
        Brush.verticalGradient(listOf(secondary, primary, primary.copy(alpha = 0.55f)))
    }
    val waveBrush = remember(primary, secondary) {
        Brush.horizontalGradient(listOf(primary, secondary, primary))
    }
    val topPath = remember { Path() }
    val bottomPath = remember { Path() }

    Canvas(
        modifier = modifier
            .widthIn(min = 96.dp)
            .fillMaxWidth()
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val centerY = h / 2f

        val activeLevel = visualizerState?.level ?: level
        val activeWaveform = visualizerState?.waveform ?: waveform
        val activePeaks = visualizerState?.peaks ?: peaks
        val activeBeatPulse = visualizerState?.beatPulse ?: beatPulse
        val hasRealData = activeWaveform.any { it > 0.01f }

        fun sampleBand(fraction: Float, index: Int, count: Int): Float = when {
            !animated -> {
                val center = (count - 1) / 2f
                val dist = abs(index - center) / center.coerceAtLeast(1f)
                if (isPlaying) (0.48f - dist * 0.28f).coerceAtLeast(0.14f) else 0.14f
            }
            hasRealData -> BeatSpectrumAnalyzer.sampleInterpolated(activeWaveform, fraction)
            else -> {
                val wave = (sin(fallbackPhase + index * 0.45f) + 1f) * 0.5f
                (0.18f + wave * 0.62f).coerceIn(0.12f, 0.92f)
            }
        }

        fun samplePeak(fraction: Float, fallback: Float): Float = when {
            !animated || !hasRealData -> fallback
            else -> BeatSpectrumAnalyzer.sampleInterpolated(activePeaks, fraction)
        }

        when (style) {
            VisualizerStyle.BARS -> {
                val count = 15
                val slot = w / count
                val barW = (slot * 0.54f).coerceAtLeast(2.dp.toPx())
                val radius = CornerRadius(barW / 2f)
                val maxBarH = h * (0.86f + activeBeatPulse * 0.12f)
                for (i in 0 until count) {
                    val f = i.toFloat() / (count - 1).coerceAtLeast(1)
                    val amp = sampleBand(f, i, count).coerceIn(0.06f, 1f)
                    val peak = samplePeak(f, amp).coerceIn(amp, 1f)
                    val barH = (maxBarH * amp).coerceAtLeast(barW)
                    val left = i * slot + (slot - barW) / 2f
                    val top = centerY - barH / 2f
                    drawRoundRect(
                        brush = glowBrush,
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = radius,
                        alpha = 0.58f + amp * 0.42f,
                    )
                    if (animated && peak > amp + 0.04f) {
                        val capH = 2.dp.toPx()
                        val capY = (centerY - (maxBarH * peak) / 2f - capH).coerceAtLeast(0f)
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.85f),
                            topLeft = Offset(left, capY),
                            size = Size(barW, capH),
                            cornerRadius = CornerRadius(capH / 2f),
                        )
                    }
                }
            }

            VisualizerStyle.AURORA_WAVE -> {
                val steps = 28
                topPath.rewind()
                bottomPath.rewind()
                for (i in 0..steps) {
                    val f = i.toFloat() / steps
                    val edgeFade = sin(f * PI).toFloat()
                    val amp = sampleBand(f, i, steps + 1) * edgeFade * (0.82f + activeBeatPulse * 0.18f)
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
                drawPath(
                    path = topPath,
                    brush = waveBrush,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    alpha = 0.92f,
                )
                drawPath(
                    path = bottomPath,
                    brush = waveBrush,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    alpha = 0.55f,
                )
                drawLine(
                    brush = waveBrush,
                    start = Offset(0f, centerY),
                    end = Offset(w, centerY),
                    strokeWidth = 1.dp.toPx(),
                    alpha = 0.25f + activeLevel * 0.35f,
                )
            }

            VisualizerStyle.RADIAL_RING -> {
                val cx = w / 2f
                val baseR = (minOf(w, h) * 0.30f) * (1f + activeBeatPulse * 0.12f)
                val maxSpike = minOf(w, h) * 0.20f
                val count = 24
                drawCircle(
                    color = primary.copy(alpha = 0.18f + activeBeatPulse * 0.24f),
                    radius = baseR * 0.95f,
                    center = Offset(cx, centerY),
                )
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * (2f * PI.toFloat())
                    val f = abs(((i.toFloat() / count) * 2f) - 1f)
                    val amp = sampleBand(f, i, count)
                    val r1 = baseR
                    val r2 = baseR + amp * maxSpike
                    val cosA = cos(angle)
                    val sinA = sin(angle)
                    drawLine(
                        color = if (i % 2 == 0) primary else secondary,
                        start = Offset(cx + cosA * r1, centerY + sinA * r1),
                        end = Offset(cx + cosA * r2, centerY + sinA * r2),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        alpha = 0.65f + amp * 0.35f,
                    )
                }
            }

            VisualizerStyle.MINIMAL_LINE -> {
                val steps = 32
                topPath.rewind()
                for (i in 0..steps) {
                    val f = i.toFloat() / steps
                    val x = f * w
                    val amp = sampleBand(f, i, steps + 1)
                    val sign = if (i % 2 == 0) 1f else -1f
                    val y = centerY + sign * amp * (h * 0.40f) * sin(f * PI).toFloat()
                    if (i == 0) topPath.moveTo(x, y) else topPath.lineTo(x, y)
                }
                drawPath(
                    path = topPath,
                    brush = waveBrush,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    alpha = 0.92f,
                )
            }
        }
    }
}

/**
 * Visualizer verisinin kararlı kapsayıcısı.
 */
@Stable
class VisualizerState {
    var level by mutableFloatStateOf(0f)
        private set
    var waveform by mutableStateOf(FloatArray(VISUALIZER_BUCKETS))
        private set
    var peaks by mutableStateOf(FloatArray(VISUALIZER_BUCKETS))
        private set
    var beatPulse by mutableFloatStateOf(0f)
        private set
    var estimatedBpm by mutableIntStateOf(0)
        private set

    fun update(
        level: Float,
        waveform: FloatArray,
        peaks: FloatArray = waveform,
        beatPulse: Float = 0f,
        estimatedBpm: Int = 0,
    ) {
        this.level = level
        this.waveform = waveform
        this.peaks = peaks
        this.beatPulse = beatPulse
        this.estimatedBpm = estimatedBpm
    }

    fun reset() {
        level = 0f
        waveform = FloatArray(VISUALIZER_BUCKETS)
        peaks = FloatArray(VISUALIZER_BUCKETS)
        beatPulse = 0f
        estimatedBpm = 0
    }
}

@Composable
fun MusicVisualizer(
    isPlaying: Boolean,
    state: VisualizerState,
    modifier: Modifier = Modifier,
    styleOverride: VisualizerStyle? = null,
) {
    EnhancedRealTimeVisualizer(
        isPlaying = isPlaying,
        level = 0f,
        waveform = EMPTY_WAVEFORM,
        peaks = EMPTY_WAVEFORM,
        beatPulse = 0f,
        styleOverride = styleOverride,
        visualizerState = state,
        modifier = modifier,
    )
}

private val EMPTY_WAVEFORM = FloatArray(VISUALIZER_BUCKETS)

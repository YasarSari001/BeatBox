/*
 * BeatBox Project (C) 2026
 *
 * İlerleme çubuğu stilleri Metrolist projesinden (GPL-3.0) uyarlanmıştır:
 * PlaybackProgressSlider.kt, WavyProgress.kt, SquigglyProgress.kt
 */

package com.blackstack.beatbox.ui.player

import android.net.Uri
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.components.formatTime
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val StandardDecelerate = CubicBezierEasing(0f, 0f, 0f, 1f)

/**
 * Metrolist'in tüm ilerleme çubuğu stillerini (`DEFAULT`, `WAVY`, `SQUIGGLY`, `SLIM`) ve
 * BeatBox'ın gerçek ses dalgası çubuğunu (`WAVEFORM`) sunan birleşik bileşen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetrolistSeekSection(
    positionProvider: () -> Float,
    durationMs: Long,
    audioKey: Long,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    sliderStyle: PlayerSliderStyle,
    trackThicknessDp: Float,
    accentColor: Color,
    textColor: Color,
    contentDescription: String,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    audioUri: Uri? = null,
    loopStartFraction: Float? = null,
    loopEndFraction: Float? = null,
) {
    val pos = positionProvider()
    val safeDuration = durationMs.toFloat().takeIf { it > 0f } ?: 1f
    val progress = (pos / safeDuration).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        // İlerleme çubuğu RTL dillerde bile zaman ekseninde soldan sağa akar.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (sliderStyle) {
                PlayerSliderStyle.WAVEFORM -> {
                    WaveformSeekBar(
                        progress = progress,
                        durationMs = durationMs,
                        audioKey = audioKey,
                        isPlaying = isPlaying,
                        visualizerState = visualizerState,
                        contentDescription = contentDescription,
                        audioUri = audioUri,
                        loopStartFraction = loopStartFraction,
                        loopEndFraction = loopEndFraction,
                        onScrub = { fraction ->
                            onScrubStart()
                            onScrub(fraction)
                        },
                        onScrubFinished = onScrubFinished,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                PlayerSliderStyle.DEFAULT -> {
                    var draggingFraction by remember(audioKey) { mutableStateOf<Float?>(null) }
                    val displayed = (draggingFraction ?: progress).coerceIn(0f, 1f)
                    val inactiveColor = accentColor.copy(alpha = accentColor.alpha * 0.30f)
                    Slider(
                        value = displayed,
                        onValueChange = { value ->
                            draggingFraction = value
                            onScrubStart()
                            onScrub(value)
                        },
                        onValueChangeFinished = {
                            val target = draggingFraction ?: displayed
                            draggingFraction = null
                            onScrubFinished(target)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = inactiveColor,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .semantics { this.contentDescription = contentDescription },
                    )
                }

                PlayerSliderStyle.WAVY -> {
                    WavyOrSquigglySlider(
                        progress = progress,
                        durationMs = durationMs,
                        audioKey = audioKey,
                        isPlaying = isPlaying,
                        squiggly = false,
                        thickness = trackThicknessDp.coerceIn(2f, 10f).dp,
                        accentColor = accentColor,
                        contentDescription = contentDescription,
                        loopStartFraction = loopStartFraction,
                        loopEndFraction = loopEndFraction,
                        onScrubStart = onScrubStart,
                        onScrub = onScrub,
                        onScrubFinished = onScrubFinished,
                    )
                }

                PlayerSliderStyle.SQUIGGLY -> {
                    WavyOrSquigglySlider(
                        progress = progress,
                        durationMs = durationMs,
                        audioKey = audioKey,
                        isPlaying = isPlaying,
                        squiggly = true,
                        thickness = trackThicknessDp.coerceIn(2f, 10f).dp,
                        accentColor = accentColor,
                        contentDescription = contentDescription,
                        loopStartFraction = loopStartFraction,
                        loopEndFraction = loopEndFraction,
                        onScrubStart = onScrubStart,
                        onScrub = onScrub,
                        onScrubFinished = onScrubFinished,
                    )
                }

                PlayerSliderStyle.SLIM -> {
                    SlimTrackSlider(
                        progress = progress,
                        durationMs = durationMs,
                        audioKey = audioKey,
                        thickness = trackThicknessDp.coerceIn(2f, 10f).dp,
                        accentColor = accentColor,
                        contentDescription = contentDescription,
                        loopStartFraction = loopStartFraction,
                        loopEndFraction = loopEndFraction,
                        onScrubStart = onScrubStart,
                        onScrub = onScrub,
                        onScrubFinished = onScrubFinished,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatTime(pos.toLong()),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = textColor.copy(alpha = 0.78f),
            )
            Text(
                text = formatTime(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = textColor.copy(alpha = 0.62f),
            )
        }
    }
}

@Composable
private fun WavyOrSquigglySlider(
    progress: Float,
    durationMs: Long,
    audioKey: Long,
    isPlaying: Boolean,
    squiggly: Boolean,
    thickness: Dp,
    accentColor: Color,
    contentDescription: String,
    loopStartFraction: Float?,
    loopEndFraction: Float?,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
) {
    var scrubFraction by remember(audioKey) { mutableStateOf<Float?>(null) }
    val shown = (scrubFraction ?: progress).coerceIn(0f, 1f)
    val isDragging = scrubFraction != null

    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val animate = !reducedMotion && !performanceMode
    val flatten = !isPlaying || isDragging

    val heightFraction by animateFloatAsState(
        targetValue = if (flatten) 0f else 1f,
        animationSpec = when {
            !animate -> snap()
            flatten -> tween(durationMillis = 480, easing = StandardDecelerate)
            else -> tween(durationMillis = 720, delayMillis = 50, easing = EmphasizedDecelerate)
        },
        label = "slider_wave_height",
    )

    val phase = if (animate && isPlaying && !isDragging) {
        rememberInfiniteTransition(label = "slider_wave_phase").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (squiggly) 1800 else 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        ).value
    } else {
        0f
    }

    val measurer = rememberTextMeasurer()
    val path = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
            }
            .pointerInput(audioKey) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var fraction = (down.position.x / size.width).coerceIn(0f, 1f)
                    scrubFraction = fraction
                    onScrubStart()
                    onScrub(fraction)
                    drag(down.id) { change ->
                        change.consume()
                        fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                        scrubFraction = fraction
                        onScrub(fraction)
                    }
                    scrubFraction = null
                    onScrubFinished(fraction)
                }
            }
            .drawWithCache {
                val strokeWidth = thickness.toPx()
                val wavelength = if (squiggly) strokeWidth * 9.5f else max(28.dp.toPx(), strokeWidth * 7.5f)
                val maxAmp = if (squiggly) strokeWidth * 0.85f else max(3.dp.toPx(), strokeWidth * 0.80f)
                val amp = (maxAmp * heightFraction).coerceAtMost((size.height - strokeWidth) / 2.2f)
                val inset = if (squiggly) strokeWidth / 2f else max(8.dp.toPx(), strokeWidth)
                val trackWidth = (size.width - inset * 2f).coerceAtLeast(1f)
                val centerY = size.height / 2f
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val inactiveColor = accentColor.copy(alpha = accentColor.alpha * 0.30f)

                onDrawBehind {
                    val playedX = inset + trackWidth * shown

                    // A-B döngüsü vurgusu (varsa).
                    val loopA = loopStartFraction?.coerceIn(0f, 1f)
                    val loopB = loopEndFraction?.coerceIn(0f, 1f)
                    if (loopA != null && loopB != null && loopB > loopA) {
                        val aX = inset + trackWidth * loopA
                        val bX = inset + trackWidth * loopB
                        drawRoundRect(
                            color = accentColor.copy(alpha = 0.18f),
                            topLeft = Offset(aX, centerY - 6.dp.toPx()),
                            size = Size((bX - aX).coerceAtLeast(2f), 12.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx()),
                        )
                    }

                    // Pasif kısım (sağda düz çizgi).
                    val trackStart = if (squiggly) playedX else (playedX + strokeWidth * 1.4f).coerceAtMost(size.width - inset)
                    if (size.width - inset > trackStart) {
                        drawLine(
                            color = inactiveColor,
                            start = Offset(trackStart, centerY),
                            end = Offset(size.width - inset, centerY),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Aktif dalgalı kısım (solda).
                    if (amp <= 0.35f) {
                        if (playedX > inset) {
                            drawLine(
                                color = accentColor,
                                start = Offset(inset, centerY),
                                end = Offset(playedX, centerY),
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                    } else if (playedX > inset + 1f) {
                        path.rewind()
                        val phasePx = phase * wavelength
                        var x = -wavelength - phasePx
                        path.moveTo(x, centerY)
                        val endX = playedX + wavelength
                        var sign = 1f
                        var prevY = 0f
                        while (x < endX) {
                            sign = -sign
                            val nextX = x + wavelength / 2f
                            val midX = x + wavelength / 4f
                            val nextY = sign * amp
                            path.cubicTo(
                                midX, centerY + prevY,
                                midX, centerY + nextY,
                                nextX, centerY + nextY,
                            )
                            prevY = nextY
                            x = nextX
                        }
                        clipRect(left = inset - strokeWidth, top = 0f, right = playedX, bottom = size.height) {
                            drawPath(path, color = accentColor, style = stroke)
                        }
                    }

                    // Thumb: Squiggly için dikey yuvarlatılmış çubuk, Wavy için daire.
                    if (squiggly) {
                        val thumbW = max(4.dp.toPx(), strokeWidth)
                        val thumbH = max(16.dp.toPx(), 2.2f * (maxAmp + strokeWidth))
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(playedX - thumbW / 2f, centerY - thumbH / 2f),
                            size = Size(thumbW, thumbH),
                            cornerRadius = CornerRadius(thumbW / 2f),
                        )
                    } else {
                        val thumbRadius = max(7.5.dp.toPx(), strokeWidth * 1.15f)
                        drawCircle(
                            color = accentColor,
                            radius = if (isDragging) thumbRadius * 1.18f else thumbRadius,
                            center = Offset(playedX, centerY),
                        )
                        // Wavy sağ uç noktası.
                        drawCircle(
                            color = accentColor.copy(alpha = 0.72f),
                            radius = strokeWidth * 0.45f,
                            center = Offset(size.width - inset, centerY),
                        )
                    }

                    if (scrubFraction != null) {
                        val label = measurer.measure(
                            AnnotatedString(formatTime((shown * durationMs).toLong())),
                            style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        )
                        val padH = 8.dp.toPx()
                        val padV = 4.dp.toPx()
                        val bw = label.size.width + padH * 2f
                        val bh = label.size.height + padV * 2f
                        val bx = (playedX - bw / 2f).coerceIn(0f, (size.width - bw).coerceAtLeast(0f))
                        val by = (centerY - bh - 12.dp.toPx()).coerceAtLeast(0f)
                        drawRoundRect(
                            color = Color(0xFF14161F).copy(alpha = 0.94f),
                            topLeft = Offset(bx, by),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(bh / 2f),
                        )
                        drawText(label, topLeft = Offset(bx + padH, by + padV))
                    }
                }
            },
    )
}

@Composable
private fun SlimTrackSlider(
    progress: Float,
    durationMs: Long,
    audioKey: Long,
    thickness: Dp,
    accentColor: Color,
    contentDescription: String,
    loopStartFraction: Float?,
    loopEndFraction: Float?,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
) {
    var scrubFraction by remember(audioKey) { mutableStateOf<Float?>(null) }
    val shown = (scrubFraction ?: progress).coerceIn(0f, 1f)
    val measurer = rememberTextMeasurer()

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
            }
            .pointerInput(audioKey) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var fraction = (down.position.x / size.width).coerceIn(0f, 1f)
                    scrubFraction = fraction
                    onScrubStart()
                    onScrub(fraction)
                    drag(down.id) { change ->
                        change.consume()
                        fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                        scrubFraction = fraction
                        onScrub(fraction)
                    }
                    scrubFraction = null
                    onScrubFinished(fraction)
                }
            },
    ) {
        val strokeWidth = thickness.toPx()
        val inset = max(4.dp.toPx(), strokeWidth / 2f)
        val trackWidth = (size.width - inset * 2f).coerceAtLeast(1f)
        val playedX = inset + trackWidth * shown
        val centerY = size.height / 2f
        val inactiveColor = accentColor.copy(alpha = accentColor.alpha * 0.28f)

        val loopA = loopStartFraction?.coerceIn(0f, 1f)
        val loopB = loopEndFraction?.coerceIn(0f, 1f)
        if (loopA != null && loopB != null && loopB > loopA) {
            val aX = inset + trackWidth * loopA
            val bX = inset + trackWidth * loopB
            drawRoundRect(
                color = accentColor.copy(alpha = 0.20f),
                topLeft = Offset(aX, centerY - 5.dp.toPx()),
                size = Size((bX - aX).coerceAtLeast(2f), 10.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx()),
            )
        }

        drawLine(
            color = inactiveColor,
            start = Offset(inset, centerY),
            end = Offset(size.width - inset, centerY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        if (playedX > inset) {
            drawLine(
                color = accentColor,
                start = Offset(inset, centerY),
                end = Offset(playedX, centerY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
        if (scrubFraction != null) {
            drawCircle(
                color = accentColor,
                radius = max(7.dp.toPx(), strokeWidth * 1.4f),
                center = Offset(playedX, centerY),
            )
            val label = measurer.measure(
                AnnotatedString(formatTime((shown * durationMs).toLong())),
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
            val padH = 8.dp.toPx()
            val padV = 4.dp.toPx()
            val bw = label.size.width + padH * 2f
            val bh = label.size.height + padV * 2f
            val bx = (playedX - bw / 2f).coerceIn(0f, (size.width - bw).coerceAtLeast(0f))
            val by = (centerY - bh - 12.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(
                color = Color(0xFF14161F).copy(alpha = 0.94f),
                topLeft = Offset(bx, by),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bh / 2f),
            )
            drawText(label, topLeft = Offset(bx + padH, by + padV))
        }
    }
}

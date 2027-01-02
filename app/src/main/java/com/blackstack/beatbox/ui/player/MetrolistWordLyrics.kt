/*
 * BeatBox (Neuro)
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 * Word sweep curves adapted from Braccato (MIT) & YouLyPlus (MIT).
 */
package com.blackstack.beatbox.ui.player

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.lyrics.LyricsAnimationStyle
import com.blackstack.beatbox.lyrics.LyricsWord
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.sin

private val BraccatoEase = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

/**
 * Computes effective `[startMs, endMs]` for each word, inferring missing end times
 * from the next word's start or [lineEndMs].
 */
internal fun resolveWordRanges(
    words: List<LyricsWord>,
    lineEndMs: Long,
): List<Pair<Long, Long>> = words.mapIndexed { index, word ->
    val start = word.startMs.coerceAtLeast(0L)
    val explicitEnd = word.endMs.takeIf { it > start }
    val nextStart = words.getOrNull(index + 1)?.startMs?.takeIf { it > start }
    val fallbackEnd = lineEndMs.takeIf { it > start } ?: (start + 450L)
    start to (explicitEnd ?: nextStart ?: fallbackEnd).coerceAtLeast(start + 1L)
}

/** Checks for joining/RTL scripts where per-word canvas splitting can break shaping. */
private fun isComplexScript(text: String): Boolean = text.any { ch ->
    val code = ch.code
    code in 0x0590..0x06FF || // Hebrew & Arabic
        code in 0x0750..0x077F || // Arabic Supplement
        code in 0x08A0..0x08FF || // Arabic Extended
        code in 0x0900..0x0DFF // Indic
}

/**
 * Zero-recomposition Metrolist word-by-word karaoke sweep renderer:
 *
 * Each word is measured ONCE per style/text change. [positionProvider] is read
 * exclusively inside `graphicsLayer` (layout/transform phase) and `Canvas` (draw phase),
 * delivering 0 recompositions/sec and 0 `TextMeasurer` calls/sec at 90/120/144/165 FPS.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MetrolistWordLyrics(
    lineText: String,
    words: List<LyricsWord>,
    lineEndMs: Long,
    positionProvider: () -> Long,
    textStyle: TextStyle,
    litColor: Color,
    unlitColor: Color,
    accentColor: Color,
    glowEnabled: Boolean,
    textAlign: TextAlign,
    animationStyle: LyricsAnimationStyle,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val effectiveStyle = when {
        animationStyle == LyricsAnimationStyle.NONE -> LyricsAnimationStyle.NONE
        reducedMotion -> LyricsAnimationStyle.SIMPLE
        else -> animationStyle
    }

    if (effectiveStyle == LyricsAnimationStyle.NONE || words.isEmpty() || isComplexScript(lineText)) {
        Text(
            text = lineText,
            style = textStyle.copy(color = litColor),
            textAlign = textAlign,
            modifier = modifier.fillMaxWidth(),
        )
        return
    }

    val latestPosition by rememberUpdatedState(positionProvider)
    val ranges = remember(words, lineEndMs) { resolveWordRanges(words, lineEndMs) }
    val textMeasurer = rememberTextMeasurer(cacheSize = 256)
    val density = LocalDensity.current
    val baseStyle = remember(textStyle) { textStyle.copy(shadow = null) }
    val litBrush = remember(litColor) { SolidColor(litColor) }
    val unlitBrush = remember(unlitColor) { SolidColor(unlitColor) }
    val horizontalArrangement = when (textAlign) {
        TextAlign.Left, TextAlign.Start -> Arrangement.Start
        TextAlign.Right, TextAlign.End -> Arrangement.End
        else -> Arrangement.Center
    }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.Center,
    ) {
        words.forEachIndexed { index, word ->
            val (startMs, endMs) = ranges[index]
            val durationMs = (endMs - startMs).coerceAtLeast(1L).toFloat()
            val isHeldWord = durationMs >= 900f
            val impact = ((durationMs - 250f) / 1100f).coerceIn(0f, 1f)

            val measured = remember(word.text, baseStyle) {
                textMeasurer.measure(text = word.text, style = baseStyle)
            }
            val wordWidthDp = remember(measured, density) { with(density) { measured.size.width.toDp() } }
            val wordHeightDp = remember(measured, density) { with(density) { measured.size.height.toDp() } }

            Box(
                modifier = Modifier
                    .height(wordHeightDp)
                    .graphicsLayer {
                        val posMs = latestPosition()
                        val rawProgress = ((posMs - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
                        val isSinging = posMs in startMs..endMs
                        val liftDp: Float
                        val scaleVal: Float

                        when (effectiveStyle) {
                            LyricsAnimationStyle.APPLE -> {
                                val wave = if (isSinging) sin(rawProgress * PI.toFloat()) else 0f
                                liftDp = -2.2f * rawProgress + (-0.8f * wave)
                                scaleVal = if (isHeldWord && isSinging) 1f + 0.065f * wave else 1f + 0.025f * wave
                            }

                            LyricsAnimationStyle.BRACCATO -> {
                                val eased = BraccatoEase.transform(rawProgress)
                                val wave = if (isSinging) sin(eased * PI.toFloat()) else 0f
                                liftDp = -1.8f * wave
                                scaleVal = 1f + (if (isHeldWord) 0.07f else 0.03f) * wave
                            }

                            LyricsAnimationStyle.EXPRESSIVE -> {
                                val wave = if (isSinging) sin(rawProgress * PI.toFloat()) else 0f
                                liftDp = (-3.2f - 2.0f * impact) * wave
                                scaleVal = 1f + (0.055f + 0.045f * impact) * wave
                            }

                            else -> {
                                liftDp = 0f
                                scaleVal = 1f
                            }
                        }
                        translationY = liftDp * density.density
                        scaleX = scaleVal
                        scaleY = scaleVal
                        clip = false
                    },
            ) {
                Canvas(
                    modifier = Modifier
                        .height(wordHeightDp)
                        .width(wordWidthDp),
                ) {
                    val posMs = latestPosition()
                    val rawProgress = ((posMs - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
                    val easedProgress = if (effectiveStyle == LyricsAnimationStyle.BRACCATO) {
                        BraccatoEase.transform(rawProgress)
                    } else {
                        rawProgress
                    }
                    val isSinging = posMs in startMs..endMs

                    val glowAlpha = if (!glowEnabled) {
                        0f
                    } else when (effectiveStyle) {
                        LyricsAnimationStyle.APPLE -> {
                            val wave = if (isSinging) sin(rawProgress * PI.toFloat()) else 0f
                            if (isSinging) 0.35f + 0.35f * wave else if (rawProgress >= 1f) 0.14f else 0f
                        }

                        LyricsAnimationStyle.BRACCATO -> {
                            if (isSinging) 0.55f * sin(easedProgress * PI.toFloat()) else 0f
                        }

                        LyricsAnimationStyle.EXPRESSIVE -> {
                            if (isSinging) (0.50f + 0.35f * impact) * sin(rawProgress * PI.toFloat()) else 0f
                        }

                        else -> 0f
                    }

                    val w = size.width.coerceAtLeast(1f)
                    val brush = when {
                        rawProgress <= 0f -> unlitBrush
                        rawProgress >= 1f -> litBrush
                        else -> {
                            val feather = (0.28f * size.height / w).coerceIn(0.06f, 0.35f)
                            val startStop = (easedProgress - feather).coerceIn(0f, 1f)
                            val endStop = (easedProgress + feather).coerceIn(startStop + 0.001f, 1f)
                            Brush.horizontalGradient(
                                0f to litColor,
                                startStop to litColor,
                                endStop to unlitColor,
                                1f to unlitColor,
                                startX = 0f,
                                endX = w,
                            )
                        }
                    }

                    val shadow = if (glowAlpha > 0.02f) {
                        Shadow(
                            color = accentColor.copy(alpha = glowAlpha),
                            offset = Offset.Zero,
                            blurRadius = 22f,
                        )
                    } else {
                        null
                    }

                    drawText(
                        textLayoutResult = measured,
                        brush = brush,
                        shadow = shadow,
                    )
                }
            }
        }
    }
}

/**
 * Live looping preview card for choosing a Metrolist lyrics animation style
 * inside Settings and Lyrics Options (zero recompositions while animating).
 */
@Composable
internal fun LyricsAnimationPreviewCard(
    style: LyricsAnimationStyle,
    textColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val demoWords = remember {
        listOf(
            LyricsWord("Feel ", 0L, 550L),
            LyricsWord("every ", 550L, 1_100L),
            LyricsWord("single ", 1_100L, 1_750L),
            LyricsWord("beat", 1_750L, 2_800L),
        )
    }
    val demoPos = remember { mutableLongStateOf(0L) }
    val posProvider = remember(demoPos) { { demoPos.longValue } }
    val reducedMotion = LocalReducedMotion.current

    LaunchedEffect(style, reducedMotion) {
        if (reducedMotion) {
            demoPos.longValue = 1_450L
            return@LaunchedEffect
        }
        val startNanos = System.nanoTime()
        while (true) {
            withFrameNanos { now ->
                demoPos.longValue = ((now - startNanos) / 1_000_000L) % 3_300L
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0E1018))
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MetrolistWordLyrics(
                lineText = "Feel every single beat",
                words = demoWords,
                lineEndMs = 2_800L,
                positionProvider = posProvider,
                textStyle = TextStyle(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                litColor = textColor,
                unlitColor = textColor.copy(alpha = 0.32f),
                accentColor = accentColor,
                glowEnabled = true,
                textAlign = TextAlign.Center,
                animationStyle = style,
            )
        }
    }
}

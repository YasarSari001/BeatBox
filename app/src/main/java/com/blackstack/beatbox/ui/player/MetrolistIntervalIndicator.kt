/*
 * BeatBox (Neuro)
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 */
package com.blackstack.beatbox.ui.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.blackstack.beatbox.ui.theme.LocalReducedMotion

/**
 * Animated instrumental break indicator adapted from Metrolist's `IntervalIndicator`.
 * Draws all 3 breathing progress-filling dots inside a single [Canvas] that reads
 * [positionProvider] solely during draw phase (zero 120Hz recompositions).
 */
@Composable
internal fun MetrolistIntervalIndicator(
    gapStartMs: Long,
    gapEndMs: Long,
    positionProvider: () -> Long,
    visible: Boolean,
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val latestPosition by rememberUpdatedState(positionProvider)
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (visible) 260 else 200, easing = FastOutSlowInEasing),
        label = "interval_alpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (visible || reducedMotion) {
            tween(durationMillis = 220, easing = FastOutSlowInEasing)
        } else {
            keyframes {
                durationMillis = 480
                1f at 0
                1.18f at 160
                0f at 480
            }
        },
        label = "interval_scale",
    )

    val breathState: State<Float> = if (visible && isPlaying && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "interval_breath")
        transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "interval_dot_breath",
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    val span = (gapEndMs - gapStartMs).coerceAtLeast(1L).toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (visible || alpha > 0.01f) 56.dp else 12.dp)
            .padding(vertical = 8.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 56.dp, height = 16.dp)) {
            val progress = ((latestPosition() - gapStartMs).toFloat() / span).coerceIn(0f, 1f)
            val breath = breathState.value
            val baseRadius = 5.5.dp.toPx()
            val spacing = 21.dp.toPx()
            val startX = center.x - spacing
            repeat(3) { dotIndex ->
                val segStart = dotIndex / 3f
                val segEnd = (dotIndex + 1) / 3f
                val fill = ((progress - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)
                val dotAlpha = 0.28f + 0.72f * fill
                val dotScale = if (fill in 0.05f..0.95f) breath else (0.85f + 0.15f * fill)
                drawCircle(
                    color = color.copy(alpha = dotAlpha),
                    radius = baseRadius * dotScale,
                    center = Offset(startX + dotIndex * spacing, center.y),
                )
            }
        }
    }
}

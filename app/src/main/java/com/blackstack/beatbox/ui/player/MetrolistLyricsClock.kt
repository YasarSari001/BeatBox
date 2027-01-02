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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import kotlin.math.abs

/**
 * 60/120 FPS smooth lyrics position clock adapted from Metrolist's `LyricsSmoothPosition`.
 *
 * Interpolates elapsed monotonic nanoseconds * [playbackSpeed] between coarse
 * player position polls so word-by-word karaoke gradient sweeps glide silky smooth.
 * Snaps immediately on seeks (`abs(anchor - interpolated) > 120ms`) or pause.
 */
@Composable
internal fun rememberSmoothLyricsPosition(
    anchorPositionProvider: () -> Long,
    isPlaying: Boolean,
    playbackSpeed: Float = 1f,
    resetKey: Any? = null,
): LongState {
    val reducedMotion = LocalReducedMotion.current
    val latestAnchor by rememberUpdatedState(anchorPositionProvider)
    val smoothMs = remember(resetKey) { mutableLongStateOf(anchorPositionProvider().coerceAtLeast(0L)) }

    LaunchedEffect(isPlaying, playbackSpeed, reducedMotion, resetKey) {
        var lastAnchor = latestAnchor().coerceAtLeast(0L)
        var lastAnchorNanos = System.nanoTime()
        smoothMs.longValue = lastAnchor

        if (!isPlaying || reducedMotion) {
            while (true) {
                withFrameNanos {
                    val current = latestAnchor().coerceAtLeast(0L)
                    if (current != smoothMs.longValue) smoothMs.longValue = current
                }
            }
        }

        val speed = playbackSpeed.coerceIn(0.25f, 3f)
        while (true) {
            withFrameNanos { nowNanos ->
                val anchor = latestAnchor().coerceAtLeast(0L)
                if (anchor != lastAnchor) {
                    val predicted = lastAnchor + ((nowNanos - lastAnchorNanos) / 1_000_000.0 * speed).toLong()
                    if (abs(anchor - predicted) > 120L) {
                        lastAnchor = anchor
                        lastAnchorNanos = nowNanos
                        smoothMs.longValue = anchor
                        return@withFrameNanos
                    } else {
                        lastAnchor = anchor
                        lastAnchorNanos = nowNanos
                    }
                }
                val interpolated = lastAnchor + ((nowNanos - lastAnchorNanos) / 1_000_000.0 * speed).toLong()
                smoothMs.longValue = interpolated.coerceAtLeast(0L)
            }
        }
    }

    return smoothMs
}

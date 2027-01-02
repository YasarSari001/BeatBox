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

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.lyrics.LyricsAnimationStyle
import com.blackstack.beatbox.lyrics.LyricsPreferences
import com.blackstack.beatbox.lyrics.LyricsRomanizer
import com.blackstack.beatbox.lyrics.LyricsTextAlignment
import com.blackstack.beatbox.lyrics.SyncedLyricsLine
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import kotlinx.coroutines.flow.first
import kotlin.math.abs

private val LyPlusScrollEasing = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)
private const val MAX_MULTI_SELECT = 5

/**
 * Full Metrolist lyrics renderer:
 * - 60/120 FPS smooth position clock for fluid word-by-word sweeps
 * - 4 animation styles: Apple, Braccato, Expressive, Simple (+ None)
 * - Duet singer alignment (Left/Right opposite sides + 10% inset, centered groups)
 * - Backing vocals (`x-bg`) with smooth reveal & word animation
 * - Animated instrumental break dots (`>= 5s` gaps)
 * - Offline Hangul/Kana/Cyrillic/Greek romanization & Romanize-as-Main mode
 * - Progressive blur (Android 12+) that clears immediately on scroll or selection
 * - Two-finger pinch-to-zoom font sizing
 * - Multi-line selection (up to 5 lines) for sharing lyric cards
 * - Songwriter & provider credits footer
 */
@Composable
internal fun MetrolistLyrics(
    lines: List<SyncedLyricsLine>,
    activeIndex: Int,
    positionProvider: () -> Long,
    strings: Strings,
    onSeek: (Long) -> Unit,
    onLongPress: (Int, SyncedLyricsLine) -> Unit,
    modifier: Modifier = Modifier,
    textSizeSp: Float = LyricsPreferences.DEFAULT_TEXT_SIZE,
    lineSpacing: Float = 1.3f,
    progressiveBlur: Boolean = true,
    showTranslation: Boolean = false,
    showRomanization: Boolean = false,
    glowEnabled: Boolean = true,
    clickToSeek: Boolean = true,
    scrollSpeed: Float = 1f,
    synced: Boolean = true,
    isPlaying: Boolean = true,
    playbackSpeed: Float = 1f,
    animationStyle: LyricsAnimationStyle = LyricsAnimationStyle.APPLE,
    textAlignment: LyricsTextAlignment = LyricsTextAlignment.CENTER,
    respectAgentPositioning: Boolean = true,
    alwaysShowBackgroundLines: Boolean = false,
    neutralColor: Boolean = false,
    autoScrollDefault: Boolean = true,
    romanizeAsMain: Boolean = false,
    providerName: String? = null,
    songwriters: List<String> = emptyList(),
    agents: Map<String, String> = emptyMap(),
    onTextSizeChange: ((Float) -> Unit)? = null,
    onShareSelectedLines: ((List<SyncedLyricsLine>) -> Unit)? = null,
) {
    if (lines.isEmpty()) return

    val listState = rememberLazyListState()
    var autoScroll by remember(lines, synced, autoScrollDefault) { mutableStateOf(synced && autoScrollDefault) }
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var selectedIndices by remember(lines) { mutableStateOf<Set<Int>>(emptySet()) }
    val isSelectionMode = selectedIndices.isNotEmpty()
    var liveTextSizeSp by remember(textSizeSp) { mutableFloatStateOf(textSizeSp) }
    val latestOnTextSizeChange by rememberUpdatedState(onTextSizeChange)

    val smoothPosState = rememberSmoothLyricsPosition(
        anchorPositionProvider = positionProvider,
        isPlaying = isPlaying && synced,
        playbackSpeed = playbackSpeed,
        resetKey = lines.size,
    )
    val smoothPosProvider = remember(smoothPosState) { { smoothPosState.longValue } }

    val activeIndices by remember(lines, synced, activeIndex) {
        derivedStateOf(structuralEqualityPolicy()) {
            if (!synced) emptySet() else findActiveLineIndices(lines, smoothPosState.longValue)
        }
    }
    val primaryActiveIndex = activeIndices.minOrNull() ?: activeIndex.coerceIn(lines.indices)

    val baseTextAlign = remember(textAlignment) { textAlignment.toComposeTextAlign() }
    val lineAlignments = remember(lines, agents, respectAgentPositioning, baseTextAlign) {
        assignLineAlignments(lines, agents, respectAgentPositioning, baseTextAlign)
    }
    val hasMultipleSingers = remember(agents, lines) {
        agents.size > 1 || lines.mapNotNull { it.agent }.distinct().size > 1
    }

    val timelineItems = remember(lines, synced, providerName, songwriters) {
        buildLyricsTimelineItems(lines, synced, providerName, songwriters)
    }

    // Stop auto-scroll when user manually drags.
    LaunchedEffect(dragged) {
        if (dragged) autoScroll = false
    }

    // Find list index matching the active line (or active instrumental interval).
    val targetListIndex by remember(timelineItems, primaryActiveIndex, synced) {
        derivedStateOf {
            if (!synced) return@derivedStateOf 0
            val pos = smoothPosState.longValue
            val intervalIdx = timelineItems.indexOfFirst { item ->
                item is LyricsListItem.Interval && pos in item.gapStartMs until item.gapEndMs
            }
            if (intervalIdx >= 0) return@derivedStateOf intervalIdx
            timelineItems.indexOfFirst { item ->
                item is LyricsListItem.Line && item.index == primaryActiveIndex
            }.coerceAtLeast(0)
        }
    }

    // Smoothly center the active line using Metrolist's LyPlus easing.
    LaunchedEffect(
        targetListIndex,
        autoScroll,
        synced,
        isSelectionMode,
        timelineItems.size,
        showTranslation,
        showRomanization,
        romanizeAsMain,
        liveTextSizeSp,
        lineSpacing,
        scrollSpeed,
    ) {
        if (!synced || !autoScroll || isSelectionMode) return@LaunchedEffect
        val viewport = snapshotFlow {
            listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
        }.first { it > 0 }

        var info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetListIndex }
        if (info == null) {
            listState.scrollToItem(targetListIndex)
            for (attempt in 0 until 8) {
                withFrameNanos { }
                info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetListIndex }
                if (info != null) break
            }
        }
        val item = info ?: return@LaunchedEffect
        val viewportCenter = listState.layoutInfo.viewportStartOffset + viewport / 2f
        val delta = (item.offset + item.size / 2f) - viewportCenter
        if (abs(delta) >= 1f) {
            val duration = (460f / scrollSpeed.coerceIn(0.5f, 2f)).toInt().coerceIn(220, 900)
            listState.animateScrollBy(
                value = delta,
                animationSpec = tween(durationMillis = duration, easing = LyPlusScrollEasing),
            )
        }
    }

    val themeTint = lerp(Color.White, MaterialTheme.colorScheme.primaryContainer, 0.24f)
    val baseTextColor = if (neutralColor) Color.White else themeTint
    val accentColor = if (neutralColor) Color.White else MaterialTheme.colorScheme.primary

    val pinchModifier = if (onTextSizeChange != null && !isSelectionMode) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    if (event.changes.size >= 2) {
                        val zoom = event.calculateZoom()
                        if (abs(zoom - 1f) > 0.015f) {
                            val updated = (liveTextSizeSp * zoom)
                                .coerceIn(LyricsPreferences.MIN_TEXT_SIZE, LyricsPreferences.MAX_TEXT_SIZE)
                            liveTextSizeSp = updated
                            latestOnTextSizeChange?.invoke(updated)
                            event.changes.forEach { it.consume() }
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
    } else {
        Modifier
    }

    BoxWithConstraints(modifier.fillMaxSize().then(pinchModifier)) {
        val half = if (synced) maxHeight / 2f else 56.dp
        val fadeTop = minOf(130.dp, maxHeight / 4)
        val fadeBottom = minOf(160.dp, maxHeight / 4)
        val blurActive = progressiveBlur && synced && autoScroll && !dragged && !isSelectionMode

        Box(
            modifier = Modifier
                .fillMaxSize()
                .lyricsFadeEdges(top = fadeTop, bottom = fadeBottom),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = half, bottom = half),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items(
                    items = timelineItems,
                    key = { it.key },
                ) { item ->
                    when (item) {
                        is LyricsListItem.Interval -> {
                            val inGap by remember(item, synced) {
                                derivedStateOf {
                                    synced && smoothPosState.longValue in item.gapStartMs until item.gapEndMs
                                }
                            }
                            MetrolistIntervalIndicator(
                                gapStartMs = item.gapStartMs,
                                gapEndMs = item.gapEndMs,
                                positionProvider = smoothPosProvider,
                                visible = !isSelectionMode && inGap,
                                isPlaying = isPlaying,
                                color = baseTextColor,
                            )
                        }

                        is LyricsListItem.Line -> {
                            val idx = item.index
                            val line = item.line
                            val isActive = synced && idx in activeIndices
                            val isSelected = idx in selectedIndices
                            val distance = if (synced) abs(idx - primaryActiveIndex) else 0
                            val align = lineAlignments[idx] ?: baseTextAlign

                            MetrolistLyricLine(
                                line = line,
                                isActive = isActive,
                                isSelected = isSelected,
                                isSelectionMode = isSelectionMode,
                                distance = distance,
                                synced = synced,
                                positionProvider = smoothPosProvider,
                                clickToSeek = clickToSeek && synced,
                                glowEnabled = glowEnabled,
                                textSizeSp = liveTextSizeSp,
                                lineSpacing = lineSpacing,
                                progressiveBlur = blurActive,
                                showTranslation = showTranslation,
                                showRomanization = showRomanization,
                                romanizeAsMain = romanizeAsMain,
                                alwaysShowBackgroundLines = alwaysShowBackgroundLines,
                                animationStyle = animationStyle,
                                textAlign = align,
                                hasMultipleSingers = hasMultipleSingers && respectAgentPositioning,
                                textColor = baseTextColor,
                                accentColor = accentColor,
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedIndices = if (idx in selectedIndices) {
                                            selectedIndices - idx
                                        } else if (selectedIndices.size < MAX_MULTI_SELECT) {
                                            selectedIndices + idx
                                        } else {
                                            selectedIndices
                                        }
                                    } else {
                                        autoScroll = true
                                        onSeek(line.timestampMs)
                                    }
                                },
                                onLongClick = {
                                    if (onShareSelectedLines != null && !isSelectionMode) {
                                        selectedIndices = setOf(idx)
                                    } else {
                                        onLongPress(idx, line)
                                    }
                                },
                                modifier = Modifier.padding(bottom = 16.dp),
                            )
                        }

                        is LyricsListItem.Credits -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 20.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
                                horizontalAlignment = when (baseTextAlign) {
                                    TextAlign.Left -> Alignment.Start
                                    TextAlign.Right -> Alignment.End
                                    else -> Alignment.CenterHorizontally
                                },
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (item.songwriters.isNotEmpty()) {
                                    Text(
                                        text = strings.get("lyrics_written_by")
                                            .replace("%s", item.songwriters.joinToString(", ")),
                                        color = baseTextColor.copy(alpha = 0.50f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = baseTextAlign,
                                    )
                                }
                                if (!item.provider.isNullOrBlank()) {
                                    Text(
                                        text = strings.get("lyrics_provided_by")
                                            .replace("%s", item.provider),
                                        color = baseTextColor.copy(alpha = 0.40f),
                                        fontSize = 11.sp,
                                        textAlign = baseTextAlign,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Auto-scroll resume button when user scrolls manually.
        AnimatedVisibility(
            visible = synced && !autoScroll && !isSelectionMode,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        ) {
            FilledTonalButton(
                onClick = { autoScroll = true },
                shape = RoundedCornerShape(24.dp),
            ) {
                Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.get("lyrics_auto_scroll"))
            }
        }

        // Multi-line selection pill bar (up to 5 lines).
        AnimatedVisibility(
            visible = isSelectionMode && onShareSelectedLines != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = { selectedIndices = emptySet() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, strings.get("cancel"), Modifier.size(20.dp))
                    }
                    Text(
                        text = strings.get("lyrics_selected_count").replace("%d", selectedIndices.size.toString()),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FilledTonalButton(
                        onClick = {
                            val chosen = selectedIndices.sorted().mapNotNull { lines.getOrNull(it) }
                            selectedIndices = emptySet()
                            onShareSelectedLines?.invoke(chosen)
                        },
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.get("share_card_title"), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun Modifier.lyricsFadeEdges(top: Dp, bottom: Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val height = size.height.coerceAtLeast(1f)
        val topFraction = (top.toPx() / height).coerceIn(0f, 0.45f)
        val bottomFraction = ((height - bottom.toPx()) / height).coerceIn(0.55f, 1f)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                topFraction to Color.Transparent,
                bottomFraction to Color.Transparent,
                1f to Color.Black,
            ),
            blendMode = BlendMode.DstOut,
        )
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MetrolistLyricLine(
    line: SyncedLyricsLine,
    isActive: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    distance: Int,
    synced: Boolean,
    positionProvider: () -> Long,
    clickToSeek: Boolean,
    glowEnabled: Boolean,
    textSizeSp: Float,
    lineSpacing: Float,
    progressiveBlur: Boolean,
    showTranslation: Boolean,
    showRomanization: Boolean,
    romanizeAsMain: Boolean,
    alwaysShowBackgroundLines: Boolean,
    animationStyle: LyricsAnimationStyle,
    textAlign: TextAlign,
    hasMultipleSingers: Boolean,
    textColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val effectiveSize = if (line.isBackground) textSizeSp * 0.68f else textSizeSp
    val targetAlpha = when {
        isSelected -> 1f
        !synced -> 0.88f
        isActive -> 1f
        line.isBackground && !alwaysShowBackgroundLines -> 0.25f
        else -> 0.35f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 650),
        label = "lyrics_line_alpha",
    )

    val targetScale = if (!synced || isActive || isSelected || reducedMotion) {
        1f
    } else {
        when (distance) {
            1 -> 0.97f
            2, 3 -> 0.93f
            4 -> 0.90f
            else -> 0.85f
        }
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 200f),
        label = "lyrics_line_scale",
    )

    val blurAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reducedMotion
    val blurRadius = if (progressiveBlur && !isActive && !isSelected && blurAllowed) {
        ((distance - 1).coerceAtLeast(0) * 1.15f).coerceAtMost(4.5f).dp
    } else {
        0.dp
    }

    val pivotX = when (textAlign) {
        TextAlign.Left, TextAlign.Start -> 0f
        TextAlign.Right, TextAlign.End -> 1f
        else -> 0.5f
    }
    val hAlign = when (textAlign) {
        TextAlign.Left, TextAlign.Start -> Alignment.Start
        TextAlign.Right, TextAlign.End -> Alignment.End
        else -> Alignment.CenterHorizontally
    }

    val resolvedRoman = remember(line.romanization, line.text, showRomanization) {
        if (!showRomanization) {
            null
        } else {
            line.romanization?.takeIf { it.isNotBlank() } ?: LyricsRomanizer.romanize(line.text)
        }
    }
    val useRomanAsMain = romanizeAsMain && !resolvedRoman.isNullOrBlank()
    val primaryText = if (useRomanAsMain) resolvedRoman!! else line.text
    val secondaryRoman = if (useRomanAsMain) line.text else resolvedRoman

    val textStyle = remember(effectiveSize, lineSpacing, isActive, glowEnabled, accentColor, textAlign) {
        val shadow = if (isActive && glowEnabled && animationStyle != LyricsAnimationStyle.SIMPLE) {
            Shadow(
                color = accentColor.copy(alpha = 0.55f),
                offset = androidx.compose.ui.geometry.Offset.Zero,
                blurRadius = 22f,
            )
        } else {
            Shadow(
                color = Color.Black.copy(alpha = 0.35f),
                offset = androidx.compose.ui.geometry.Offset(0f, 2f),
                blurRadius = 8f,
            )
        }
        TextStyle(
            fontSize = effectiveSize.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (effectiveSize * lineSpacing).sp,
            letterSpacing = (-0.5).sp,
            textAlign = textAlign,
            fontFeatureSettings = "liga 0",
            shadow = shadow,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both,
            ),
        )
    }

    // Metrolist 10% opposite-side inset for multi-singer duets
    val startPad = if (hasMultipleSingers && textAlign == TextAlign.Right) 36.dp else 10.dp
    val endPad = if (hasMultipleSingers && textAlign == TextAlign.Left) 36.dp else 10.dp

    val inferredEndMs = line.endTimeMs?.takeIf { it > line.timestampMs }
        ?: line.words.maxOfOrNull { it.endMs }?.takeIf { it > line.timestampMs }
        ?: (line.timestampMs + 3_500L)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.20f))
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(pivotX, 0.5f)
            }
            .then(if (blurRadius >= 1.dp) Modifier.blur(blurRadius) else Modifier)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (clickToSeek || isSelectionMode) onClick() },
                onLongClick = onLongClick,
            )
            .padding(start = startPad, end = endPad, top = 4.dp, bottom = 4.dp),
        contentAlignment = when (textAlign) {
            TextAlign.Left, TextAlign.Start -> Alignment.CenterStart
            TextAlign.Right, TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.Center
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = hAlign,
        ) {
            val wordsMatch = !useRomanAsMain && line.words.isNotEmpty() &&
                line.words.joinToString("") { it.text }.trim() == line.text.trim()

            if (isActive && wordsMatch && animationStyle != LyricsAnimationStyle.NONE) {
                MetrolistWordLyrics(
                    lineText = primaryText,
                    words = line.words,
                    lineEndMs = inferredEndMs,
                    positionProvider = positionProvider,
                    textStyle = textStyle,
                    litColor = textColor,
                    unlitColor = textColor.copy(alpha = 0.34f),
                    accentColor = accentColor,
                    glowEnabled = glowEnabled,
                    textAlign = textAlign,
                    animationStyle = animationStyle,
                )
            } else {
                Text(
                    text = primaryText,
                    color = textColor,
                    style = textStyle,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Inline backing vocals (Metrolist `LyricsBgReveal`)
            val hasBg = !line.backgroundText.isNullOrBlank()
            AnimatedVisibility(
                visible = hasBg && (alwaysShowBackgroundLines || isActive || isSelectionMode),
                enter = fadeIn(tween(280)) + slideInVertically { it / 4 },
                exit = fadeOut(tween(220)),
            ) {
                val bgSize = textSizeSp * 0.62f
                val bgStyle = textStyle.copy(
                    fontSize = bgSize.sp,
                    lineHeight = (bgSize * lineSpacing).sp,
                )
                val bgWordsMatch = line.backgroundWords.isNotEmpty() &&
                    line.backgroundWords.joinToString("") { it.text }.trim() == line.backgroundText?.trim()
                Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    if (isActive && bgWordsMatch && animationStyle != LyricsAnimationStyle.NONE) {
                        MetrolistWordLyrics(
                            lineText = line.backgroundText.orEmpty(),
                            words = line.backgroundWords,
                            lineEndMs = line.backgroundWords.maxOfOrNull { it.endMs } ?: inferredEndMs,
                            positionProvider = positionProvider,
                            textStyle = bgStyle,
                            litColor = textColor.copy(alpha = 0.85f),
                            unlitColor = textColor.copy(alpha = 0.30f),
                            accentColor = accentColor,
                            glowEnabled = false,
                            textAlign = textAlign,
                            animationStyle = animationStyle,
                        )
                    } else {
                        Text(
                            text = line.backgroundText.orEmpty(),
                            color = textColor.copy(alpha = 0.72f),
                            style = bgStyle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Secondary romanization (or original text when romanizeAsMain is ON)
            AnimatedVisibility(
                visible = !secondaryRoman.isNullOrBlank(),
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut(),
            ) {
                Text(
                    text = secondaryRoman.orEmpty(),
                    color = textColor.copy(alpha = 0.72f),
                    fontSize = (effectiveSize * 0.54f).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                )
            }

            // Translation line
            AnimatedVisibility(
                visible = showTranslation && !line.translation.isNullOrBlank(),
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut(),
            ) {
                Text(
                    text = line.translation.orEmpty(),
                    color = textColor.copy(alpha = 0.68f),
                    fontSize = (effectiveSize * 0.54f).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                )
            }
        }
    }
}

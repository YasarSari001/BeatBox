/*
 * BeatBox
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 */
package com.blackstack.beatbox.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.AlbumArtImage
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.theme.LocalReducedMotion

@Immutable
internal data class PlayerControlPalette(
    val textColor: Color,
    val subTextColor: Color,
    val inactiveContainerColor: Color,
    val inactiveContentColor: Color,
    val activeContainerColor: Color,
    val activeContentColor: Color,
    val accentContentColor: Color,
    val handleColor: Color,
)

/**
 * Metrolist'teki tek renkli (monochrome) ve tema tabanlı kontrol renk paleti.
 * Arka plan koyuysa açık, açıksa koyu kontrastlı yüzeyler üretir.
 */
internal fun resolvePlayerControlPalette(
    monochrome: Boolean,
    backdropIsDark: Boolean,
    colorScheme: ColorScheme,
): PlayerControlPalette {
    val text = if (backdropIsDark) Color.White else colorScheme.onSurface
    val subText = text.copy(alpha = 0.72f)
    return if (monochrome) {
        val accent = if (backdropIsDark) Color.White else Color.Black
        val onAccent = if (backdropIsDark) Color.Black else Color.White
        val container = if (backdropIsDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.12f)
        PlayerControlPalette(
            textColor = text,
            subTextColor = subText,
            inactiveContainerColor = container,
            inactiveContentColor = accent,
            activeContainerColor = accent,
            activeContentColor = onAccent,
            accentContentColor = accent,
            handleColor = accent.copy(alpha = 0.42f),
        )
    } else {
        val inactiveBg = if (backdropIsDark) {
            Color.White.copy(alpha = 0.13f)
        } else {
            colorScheme.secondaryContainer.copy(alpha = 0.85f)
        }
        val inactiveFg = if (backdropIsDark) {
            Color.White.copy(alpha = 0.90f)
        } else {
            colorScheme.onSecondaryContainer
        }
        PlayerControlPalette(
            textColor = text,
            subTextColor = subText,
            inactiveContainerColor = inactiveBg,
            inactiveContentColor = inactiveFg,
            activeContainerColor = colorScheme.primary,
            activeContentColor = colorScheme.onPrimary,
            accentContentColor = colorScheme.primary,
            handleColor = text.copy(alpha = 0.36f),
        )
    }
}

/** Dokununca hafifçe küçülen yuvarlak oynatıcı düğmesi. */
@Composable
internal fun PlayerScaleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    tint: Color = Color.White,
    containerColor: Color = Color.White.copy(alpha = 0.10f),
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.9f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.55f, stiffness = 700f)
        },
        label = "player_icon_scale",
    )
    val tapHaptic = rememberNavigationHaptic()
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    tapHaptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/**
 * Metrolist taşıma kontrolleri: `MODERN`, `VINTAGE` ve `CLASSIC` düzenleri.
 */
@Composable
internal fun MetrolistPrimaryControls(
    playerType: PlayerType,
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    isFav: Boolean,
    useRoundedRectPlayButton: Boolean,
    palette: PlayerControlPalette,
    strings: Strings,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onToggleFav: () -> Unit,
    modifier: Modifier = Modifier,
    compactHeight: Boolean = false,
) {
    when (playerType) {
        PlayerType.MODERN -> ModernPrimaryControls(
            isPlaying = isPlaying,
            useRoundedRectPlayButton = useRoundedRectPlayButton,
            palette = palette,
            strings = strings,
            onPrev = onPrev,
            onPlayPause = onPlayPause,
            onNext = onNext,
            buttonHeight = if (compactHeight) 62.dp else 72.dp,
            modifier = modifier,
        )

        PlayerType.VINTAGE -> VintagePrimaryControls(
            isPlaying = isPlaying,
            palette = palette,
            strings = strings,
            onPrev = onPrev,
            onPlayPause = onPlayPause,
            onNext = onNext,
            buttonSize = if (compactHeight) 64.dp else 78.dp,
            iconSize = if (compactHeight) 44.dp else 54.dp,
            modifier = modifier,
        )

        PlayerType.CLASSIC -> ClassicPrimaryControls(
            isPlaying = isPlaying,
            repeatMode = repeatMode,
            isFav = isFav,
            palette = palette,
            strings = strings,
            onRepeat = onRepeat,
            onPrev = onPrev,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onToggleFav = onToggleFav,
            buttonSize = if (compactHeight) 62.dp else 72.dp,
            modifier = modifier,
        )
    }
}

@Composable
private fun ModernPrimaryControls(
    isPlaying: Boolean,
    useRoundedRectPlayButton: Boolean,
    palette: PlayerControlPalette,
    strings: Strings,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    buttonHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = rememberNavigationHaptic()

    val prevInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    val prevPressed by prevInteraction.collectIsPressedAsState()
    val playPressed by playInteraction.collectIsPressedAsState()
    val nextPressed by nextInteraction.collectIsPressedAsState()

    val weightSpec = if (reducedMotion) {
        tween<Float>(0)
    } else {
        spring(dampingRatio = 0.62f, stiffness = 500f)
    }

    val prevWeight by animateFloatAsState(
        targetValue = when {
            prevPressed -> 0.86f
            playPressed -> 0.44f
            nextPressed -> 0.52f
            else -> 0.60f
        },
        animationSpec = weightSpec,
        label = "modern_prev_w",
    )
    val playWeight by animateFloatAsState(
        targetValue = when {
            playPressed -> 2.18f
            prevPressed || nextPressed -> 1.45f
            else -> 1.90f
        },
        animationSpec = weightSpec,
        label = "modern_play_w",
    )
    val nextWeight by animateFloatAsState(
        targetValue = when {
            nextPressed -> 0.86f
            playPressed -> 0.44f
            prevPressed -> 0.52f
            else -> 0.60f
        },
        animationSpec = weightSpec,
        label = "modern_next_w",
    )

    val cornerDp by animateDpAsState(
        targetValue = when {
            playPressed -> 12.dp
            useRoundedRectPlayButton -> 16.dp
            isPlaying -> 20.dp
            else -> buttonHeight / 2
        },
        animationSpec = if (reducedMotion) tween(0) else spring(stiffness = 550f, dampingRatio = 0.72f),
        label = "modern_play_corner",
    )

    val sideShape = CircleShape
    val playShape = RoundedCornerShape(cornerDp)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(prevWeight)
                .height(buttonHeight),
            shape = sideShape,
            color = palette.inactiveContainerColor,
            contentColor = palette.inactiveContentColor,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = prevInteraction,
                        indication = LocalIndication.current,
                        onClick = {
                            haptic()
                            onPrev()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = strings.get("previous"),
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(playWeight)
                .height(buttonHeight),
            shape = playShape,
            color = palette.activeContainerColor,
            contentColor = palette.activeContentColor,
            shadowElevation = 6.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = playInteraction,
                        indication = LocalIndication.current,
                        onClick = {
                            haptic()
                            onPlayPause()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.9f, animationSpec = tween(150))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.9f, animationSpec = tween(120)))
                        }
                    },
                    label = "modern_play_label",
                ) { playing ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) strings.get("pause") else strings.get("play"),
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = if (playing) strings.get("pause") else strings.get("play"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .weight(nextWeight)
                .height(buttonHeight),
            shape = sideShape,
            color = palette.inactiveContainerColor,
            contentColor = palette.inactiveContentColor,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = nextInteraction,
                        indication = LocalIndication.current,
                        onClick = {
                            haptic()
                            onNext()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = strings.get("next"),
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun VintagePrimaryControls(
    isPlaying: Boolean,
    palette: PlayerControlPalette,
    strings: Strings,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    buttonSize: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberNavigationHaptic()
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }

    LaunchedEffect(pressed, reducedMotion) {
        if (reducedMotion) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        if (pressed) {
            scale.animateTo(0.92f, spring())
        } else if (scale.value != 1f) {
            scale.animateTo(1.18f, tween(100, easing = FastOutSlowInEasing))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                haptic()
                onPrev()
            },
            modifier = Modifier.size(buttonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = strings.get("previous"),
                tint = palette.accentContentColor,
                modifier = Modifier.size(iconSize),
            )
        }
        IconButton(
            onClick = {
                haptic()
                onPlayPause()
            },
            interactionSource = interaction,
            modifier = Modifier
                .size(buttonSize)
                .scale(scale.value),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) strings.get("pause") else strings.get("play"),
                tint = palette.accentContentColor,
                modifier = Modifier.size((iconSize + 10.dp).coerceAtMost(buttonSize)),
            )
        }
        IconButton(
            onClick = {
                haptic()
                onNext()
            },
            modifier = Modifier.size(buttonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = strings.get("next"),
                tint = palette.accentContentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun ClassicPrimaryControls(
    isPlaying: Boolean,
    repeatMode: Int,
    isFav: Boolean,
    palette: PlayerControlPalette,
    strings: Strings,
    onRepeat: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFav: () -> Unit,
    buttonSize: Dp,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberNavigationHaptic()
    val reducedMotion = LocalReducedMotion.current
    val cornerDp by animateDpAsState(
        targetValue = if (isPlaying) buttonSize / 3 else buttonSize / 2,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 110, easing = LinearEasing),
        label = "classic_play_corner",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IconButton(
                onClick = {
                    haptic()
                    onRepeat()
                },
                modifier = Modifier.size(48.dp).alpha(if (repeatMode == 0) 0.5f else 1f),
            ) {
                Icon(
                    imageVector = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = strings.get("repeat"),
                    tint = palette.accentContentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IconButton(
                onClick = {
                    haptic()
                    onPrev()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = strings.get("previous"),
                    tint = palette.accentContentColor,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(buttonSize)
                .clip(RoundedCornerShape(cornerDp))
                .background(palette.activeContainerColor)
                .clickable(role = Role.Button) {
                    haptic()
                    onPlayPause()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) strings.get("pause") else strings.get("play"),
                tint = palette.activeContentColor,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IconButton(
                onClick = {
                    haptic()
                    onNext()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = strings.get("next"),
                    tint = palette.accentContentColor,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IconButton(
                onClick = {
                    haptic()
                    onToggleFav()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = strings.get("favorite"),
                    tint = if (isFav) Color(0xFFFF4D8D) else palette.accentContentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * Şarkı başlığının yanındaki Metrolist bağlantılı eylem düğmeleri:
 * - Normal durumda: Paylaş + Favori
 * - Sözler açıkken: Tam ekrana büyüt + Söz seçenekleri
 * - Klasik modda: İki ayrı yuvarlak düğme
 */
@Composable
internal fun MetrolistActionRow(
    playerType: PlayerType,
    isLyricsVisible: Boolean,
    isFav: Boolean,
    palette: PlayerControlPalette,
    strings: Strings,
    onToggleFav: () -> Unit,
    onShare: () -> Unit,
    onExpandLyrics: () -> Unit,
    onShowLyricsOptions: () -> Unit,
    onShowTools: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberNavigationHaptic()
    val groupHeight = 40.dp
    val buttonWidth = 46.dp

    if (playerType == PlayerType.CLASSIC) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLyricsVisible) {
                PlayerScaleIconButton(
                    icon = Icons.Rounded.Fullscreen,
                    contentDescription = strings.get("lyrics_fullscreen"),
                    onClick = onExpandLyrics,
                    size = groupHeight,
                    iconSize = 20.dp,
                    tint = palette.inactiveContentColor,
                    containerColor = palette.inactiveContainerColor,
                )
                PlayerScaleIconButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = strings.get("lyrics_options"),
                    onClick = onShowLyricsOptions,
                    size = groupHeight,
                    iconSize = 20.dp,
                    tint = palette.inactiveContentColor,
                    containerColor = palette.inactiveContainerColor,
                )
            } else {
                PlayerScaleIconButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = strings.get("share"),
                    onClick = onShare,
                    size = groupHeight,
                    iconSize = 20.dp,
                    tint = palette.activeContentColor,
                    containerColor = palette.activeContainerColor,
                )
                PlayerScaleIconButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = strings.get("more_options"),
                    onClick = onShowTools,
                    size = groupHeight,
                    iconSize = 20.dp,
                    tint = palette.activeContentColor,
                    containerColor = palette.activeContainerColor,
                )
            }
        }
        return
    }

    Row(
        modifier = modifier.height(groupHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val leadingShape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
        val trailingShape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
        val checkedShape = CircleShape

        if (isLyricsVisible) {
            ConnectedPillSegment(
                icon = Icons.Rounded.Fullscreen,
                contentDescription = strings.get("lyrics_fullscreen"),
                checked = false,
                shape = leadingShape,
                checkedShape = checkedShape,
                palette = palette,
                width = buttonWidth,
                height = groupHeight,
                onClick = {
                    haptic()
                    onExpandLyrics()
                },
            )
            ConnectedPillSegment(
                icon = Icons.Rounded.MoreHoriz,
                contentDescription = strings.get("lyrics_options"),
                checked = false,
                shape = trailingShape,
                checkedShape = checkedShape,
                palette = palette,
                width = buttonWidth,
                height = groupHeight,
                onClick = {
                    haptic()
                    onShowLyricsOptions()
                },
            )
        } else {
            ConnectedPillSegment(
                icon = Icons.Rounded.Share,
                contentDescription = strings.get("share"),
                checked = false,
                shape = leadingShape,
                checkedShape = checkedShape,
                palette = palette,
                width = buttonWidth,
                height = groupHeight,
                onClick = {
                    haptic()
                    onShare()
                },
            )
            ConnectedPillSegment(
                icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = strings.get("favorite"),
                checked = isFav,
                shape = trailingShape,
                checkedShape = checkedShape,
                palette = palette,
                width = buttonWidth,
                height = groupHeight,
                onClick = {
                    haptic()
                    onToggleFav()
                },
            )
        }
    }
}

@Composable
private fun ConnectedPillSegment(
    icon: ImageVector,
    contentDescription: String,
    checked: Boolean,
    shape: Shape,
    checkedShape: Shape,
    palette: PlayerControlPalette,
    width: Dp,
    height: Dp,
    label: String? = null,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (checked) palette.activeContainerColor else palette.inactiveContainerColor,
        animationSpec = tween(180),
        label = "pill_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (checked) palette.activeContentColor else palette.inactiveContentColor,
        animationSpec = tween(180),
        label = "pill_fg",
    )
    val activeShape = if (checked) checkedShape else shape
    Surface(
        modifier = Modifier
            .then(if (label != null) Modifier.widthIn(min = width) else Modifier.width(width))
            .height(height)
            .clip(activeShape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = activeShape,
        color = bg,
        contentColor = fg,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = if (label != null) 10.dp else 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.semantics { this.contentDescription = contentDescription },
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Metrolist'teki alt kontrol sırası ve yukarı sürüklenebilir sıra tutamacı (`QueuePeek`).
 */
@Composable
internal fun MetrolistBottomControls(
    playerType: PlayerType,
    isShuffle: Boolean,
    repeatMode: Int,
    isLyricsVisible: Boolean,
    sleepTimerLabel: String?,
    isSleepTimerActive: Boolean,
    showCollapseButton: Boolean,
    actionsAtBottom: Boolean,
    palette: PlayerControlPalette,
    strings: Strings,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onSleepTimer: () -> Unit,
    onShuffle: () -> Unit,
    onToggleLyrics: () -> Unit,
    onRepeat: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberNavigationHaptic()
    var dragAccumulated = 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onVerticalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                    onDragEnd = {
                        if (dragAccumulated < -48f) {
                            haptic()
                            onOpenQueue()
                        }
                    },
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Sıra çekmecesi tutamacı (yukarı sürükle veya dokun).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptic()
                        onOpenQueue()
                    },
                )
                .padding(top = 6.dp, bottom = if (actionsAtBottom) 4.dp else 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.handleColor),
            )
        }

        if (playerType == PlayerType.CLASSIC) {
            VintageClassicBottomBarRow(
                sleepTimerLabel = sleepTimerLabel,
                isSleepTimerActive = isSleepTimerActive,
                palette = palette,
                strings = strings,
                onQueue = onOpenQueue,
                onSleepTimer = onSleepTimer,
                onLyrics = onToggleLyrics,
            )
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (actionsAtBottom && showCollapseButton) {
                Arrangement.spacedBy(8.dp)
            } else {
                Arrangement.SpaceBetween
            },
        ) {
            if (actionsAtBottom && showCollapseButton) {
                PlayerScaleIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = strings.get("collapse"),
                    onClick = onCollapse,
                    size = 40.dp,
                    iconSize = 24.dp,
                    tint = palette.inactiveContentColor,
                    containerColor = palette.inactiveContainerColor,
                )
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = if (actionsAtBottom && showCollapseButton) Alignment.Center else Alignment.CenterStart,
            ) {
                val buttonHeight = 40.dp
                val btnWidth = if (actionsAtBottom && showCollapseButton) 40.dp else 44.dp
                val leadShape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                val midShape = RoundedCornerShape(6.dp)
                val trailShape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConnectedPillSegment(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = strings.get("queue"),
                        checked = false,
                        shape = leadShape,
                        checkedShape = CircleShape,
                        palette = palette,
                        width = btnWidth,
                        height = buttonHeight,
                        onClick = {
                            haptic()
                            onOpenQueue()
                        },
                    )
                    if (!actionsAtBottom) {
                        ConnectedPillSegment(
                            icon = Icons.Rounded.Nightlight,
                            contentDescription = strings.get("sleep_timer"),
                            checked = isSleepTimerActive,
                            shape = midShape,
                            checkedShape = CircleShape,
                            palette = palette,
                            width = btnWidth,
                            height = buttonHeight,
                            label = if (isSleepTimerActive) sleepTimerLabel else null,
                            onClick = {
                                haptic()
                                onSleepTimer()
                            },
                        )
                    }
                    ConnectedPillSegment(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = strings.get("shuffle"),
                        checked = isShuffle,
                        shape = midShape,
                        checkedShape = CircleShape,
                        palette = palette,
                        width = btnWidth,
                        height = buttonHeight,
                        onClick = {
                            haptic()
                            onShuffle()
                        },
                    )
                    ConnectedPillSegment(
                        icon = Icons.Rounded.Subtitles,
                        contentDescription = strings.get("lyrics"),
                        checked = isLyricsVisible,
                        shape = midShape,
                        checkedShape = CircleShape,
                        palette = palette,
                        width = btnWidth,
                        height = buttonHeight,
                        onClick = {
                            haptic()
                            onToggleLyrics()
                        },
                    )
                    ConnectedPillSegment(
                        icon = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = strings.get("repeat"),
                        checked = repeatMode > 0,
                        shape = trailShape,
                        checkedShape = CircleShape,
                        palette = palette,
                        width = btnWidth,
                        height = buttonHeight,
                        onClick = {
                            haptic()
                            onRepeat()
                        },
                    )
                }
            }

            PlayerScaleIconButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = strings.get("more_options"),
                onClick = onMore,
                size = 40.dp,
                iconSize = 22.dp,
                tint = palette.inactiveContentColor,
                containerColor = palette.inactiveContainerColor,
            )
        }
    }
}

@Composable
private fun VintageClassicBottomBarRow(
    sleepTimerLabel: String?,
    isSleepTimerActive: Boolean,
    palette: PlayerControlPalette,
    strings: Strings,
    onQueue: () -> Unit,
    onSleepTimer: () -> Unit,
    onLyrics: () -> Unit,
) {
    val haptic = rememberNavigationHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextIconAction(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            label = strings.get("queue"),
            iconTint = palette.accentContentColor,
            labelTint = palette.textColor,
            onClick = {
                haptic()
                onQueue()
            },
        )
        TextIconAction(
            icon = Icons.Rounded.Nightlight,
            label = sleepTimerLabel?.takeIf { isSleepTimerActive } ?: strings.get("sleep_timer"),
            iconTint = if (isSleepTimerActive) palette.activeContainerColor else palette.accentContentColor,
            labelTint = palette.textColor,
            onClick = {
                haptic()
                onSleepTimer()
            },
        )
        TextIconAction(
            icon = Icons.Rounded.Subtitles,
            label = strings.get("lyrics"),
            iconTint = palette.accentContentColor,
            labelTint = palette.textColor,
            onClick = {
                haptic()
                onLyrics()
            },
        )
    }
}

@Composable
private fun TextIconAction(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    labelTint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = labelTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ── Geriye Dönük Uyumluluk Bileşenleri (`LyricsScreen` tarafından kullanılır) ──────────────

/**
 * Şarkı sözü ekranı (`LyricsScreen`) için geniş hap biçimli taşıma kontrolleri.
 */
@Composable
internal fun PlayerPrimaryControls(
    isPlaying: Boolean,
    strings: Strings,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val palette = remember(colorScheme) {
        resolvePlayerControlPalette(monochrome = false, backdropIsDark = true, colorScheme = colorScheme)
    }
    ModernPrimaryControls(
        isPlaying = isPlaying,
        useRoundedRectPlayButton = false,
        palette = palette,
        strings = strings,
        onPrev = onPrev,
        onPlayPause = onPlayPause,
        onNext = onNext,
        buttonHeight = 68.dp,
        modifier = modifier,
    )
}

/** Şarkı satırı: küçük kapak, ad/sanatçı, büyüt ve menü düğmeleri (`LyricsScreen`). */
@Composable
internal fun PlayerTrackRow(
    audio: AudioFile,
    strings: Strings,
    onExpand: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artistLabel = audio.artist
        .takeIf { it.isNotBlank() && it != "<unknown>" }
        ?: strings.get("unknown_artist")
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtImage(
            a = audio,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp)),
            isHQ = true,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = audio.title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = artistLabel,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        PlayerSquareButton(
            icon = Icons.Rounded.Fullscreen,
            contentDescription = strings.get("lyrics_fullscreen"),
            onClick = onExpand,
            size = 52.dp,
            radius = 20.dp,
            iconSize = 24.dp,
        )
        Spacer(Modifier.width(6.dp))
        PlayerSquareButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = strings.get("more_options"),
            onClick = onMenu,
            size = 52.dp,
            radius = 20.dp,
            iconSize = 24.dp,
        )
    }
}

/** Yuvarlatılmış kare düğme (`LyricsScreen`). */
@Composable
internal fun PlayerSquareButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    radius: Dp = 16.dp,
    active: Boolean = false,
    activeContainer: Color? = null,
    activeTint: Color? = null,
    tint: Color = Color.White.copy(alpha = 0.88f),
    containerColor: Color = Color.White.copy(alpha = 0.10f),
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.9f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.55f, stiffness = 700f)
        },
        label = "player_square_scale",
    )
    val tapHaptic = rememberNavigationHaptic()
    val bg = if (active) activeContainer ?: MaterialTheme.colorScheme.primary else containerColor
    val fg = if (active) activeTint ?: MaterialTheme.colorScheme.onPrimary else tint
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    tapHaptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = fg, modifier = Modifier.size(iconSize))
    }
}

/** `LyricsScreen` alt çubuğu. */
@Composable
internal fun PlayerBottomBar(
    isShuffle: Boolean,
    repeatMode: Int,
    isLyricsActive: Boolean,
    isSleepTimerAvailable: Boolean,
    strings: Strings,
    onQueue: () -> Unit,
    onSleepTimer: () -> Unit,
    onShuffle: () -> Unit,
    onLyrics: () -> Unit,
    onRepeat: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerSquareButton(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = strings.get("queue"),
            onClick = onQueue,
        )
        Spacer(Modifier.width(4.dp))
        if (isSleepTimerAvailable) {
            PlayerSquareButton(
                icon = Icons.Rounded.Nightlight,
                contentDescription = strings.get("sleep_timer"),
                onClick = onSleepTimer,
            )
            Spacer(Modifier.width(4.dp))
        }
        PlayerSquareButton(
            icon = Icons.Rounded.Shuffle,
            contentDescription = strings.get("shuffle"),
            onClick = onShuffle,
            active = isShuffle,
        )
        Spacer(Modifier.width(4.dp))
        PlayerSquareButton(
            icon = Icons.Rounded.Subtitles,
            contentDescription = strings.get("lyrics"),
            onClick = onLyrics,
            active = isLyricsActive,
        )
        Spacer(Modifier.width(4.dp))
        PlayerSquareButton(
            icon = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = strings.get("repeat"),
            onClick = onRepeat,
            active = repeatMode > 0,
        )
        Spacer(Modifier.weight(1f))
        PlayerSquareButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = strings.get("more_options"),
            onClick = onMore,
        )
    }
}

/** `LyricsScreen` ilerleme çubuğu sarmalayıcısı. */
@Composable
internal fun PlayerSeekSection(
    positionProvider: () -> Float,
    durationMs: Long,
    audioKey: Long,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    contentDescription: String,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    audioUri: android.net.Uri? = null,
    loopStartFraction: Float? = null,
    loopEndFraction: Float? = null,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(ctx) { ctx.getSharedPreferences("BeatBoxSettings", android.content.Context.MODE_PRIVATE) }
    val styleConfig = rememberPlayerStyleConfig(prefs)
    MetrolistSeekSection(
        positionProvider = positionProvider,
        durationMs = durationMs,
        audioKey = audioKey,
        isPlaying = isPlaying,
        visualizerState = visualizerState,
        sliderStyle = styleConfig.sliderStyle,
        trackThicknessDp = styleConfig.sliderThicknessDp,
        accentColor = MaterialTheme.colorScheme.primary,
        textColor = Color.White,
        contentDescription = contentDescription,
        onScrubStart = onScrubStart,
        onScrub = onScrub,
        onScrubFinished = onScrubFinished,
        modifier = modifier,
        audioUri = audioUri,
        loopStartFraction = loopStartFraction,
        loopEndFraction = loopEndFraction,
    )
}

/** Menüden açılan ses düzeyi paneli. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerVolumePanel(
    volume: Int,
    maxVolume: Int,
    strings: Strings,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeMax = maxVolume.coerceAtLeast(1)
    val volumeLabel = strings.get("volume")
    val scheme = MaterialTheme.colorScheme
    val iconTint = com.blackstack.beatbox.ui.settings.SettingsAccents.cyan()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (volume == 0) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Slider(
                value = volume.toFloat(),
                onValueChange = { onVolumeChange(it.toInt()) },
                valueRange = 0f..safeMax.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.primary,
                    inactiveTrackColor = scheme.onSurface.copy(alpha = 0.16f),
                ),
                thumb = {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        colors = SliderDefaults.colors(
                            activeTrackColor = scheme.primary,
                            inactiveTrackColor = scheme.onSurface.copy(alpha = 0.16f),
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent,
                        ),
                        drawStopIndicator = {},
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = volumeLabel },
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${volume * 100 / safeMax}%",
                color = scheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

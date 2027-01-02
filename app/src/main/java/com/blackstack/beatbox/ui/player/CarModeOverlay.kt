package com.blackstack.beatbox.ui.player

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.AlbumArtImage
import com.blackstack.beatbox.ui.components.formatTime
import com.blackstack.beatbox.ui.components.pressSpring
import kotlinx.coroutines.delay
import java.util.Date

/**
 * High-contrast, big-touch Car Mode supporting both Portrait & Landscape cleanly.
 * Features live clock, album artwork glow, interactive seek bar, swipe-anywhere skip,
 * giant transport buttons, quick Favorite/Shuffle/Repeat pills, and keepScreenOn.
 */
@Composable
internal fun CarModeOverlay(
    audio: AudioFile,
    nextAudio: AudioFile?,
    isPlaying: Boolean,
    isFav: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    strings: Strings,
    positionProvider: () -> Int,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleFav: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 80.dp.toPx() }

    var positionMs by remember(audio.id) { mutableFloatStateOf(positionProvider().toFloat()) }
    var scrubbing by remember { mutableStateOf(false) }
    var clockText by remember { mutableStateOf(DateFormat.getTimeFormat(ctx).format(Date())) }

    LaunchedEffect(audio.id, isPlaying) {
        while (true) {
            if (!scrubbing) {
                positionMs = positionProvider().toFloat()
            }
            delay(300)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = DateFormat.getTimeFormat(ctx).format(Date())
            delay(15_000)
        }
    }

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06070B))
                .pointerInput(audio.id) {
                    var totalX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalX = 0f },
                        onHorizontalDrag = { _, delta -> totalX += delta },
                        onDragEnd = {
                            if (totalX <= -swipeThresholdPx) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNext()
                            } else if (totalX >= swipeThresholdPx) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPrev()
                            }
                        },
                    )
                },
        ) {
            // Subtle high-contrast ambient artwork tint (18% opacity)
            Box(Modifier.fillMaxSize().alpha(0.18f)) {
                AlbumArtImage(a = audio, modifier = Modifier.fillMaxSize(), isHQ = false)
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC06070B),
                                Color(0xE006070B),
                                Color(0xF506070B),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                // Top Bar: Car badge + live clock + huge Exit pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(primary.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, null, tint = primary, modifier = Modifier.size(22.dp))
                        }
                        Text(
                            text = strings.get("car_mode"),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "•  $clockText",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(role = Role.Button, onClick = onDismiss),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text(
                                text = strings.get("car_mode_exit_label"),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val isLandscape = maxWidth > maxHeight
                    val safeDur = durationMs.coerceAtLeast(1L).toFloat()

                    val seekSection: @Composable () -> Unit = {
                        Column(Modifier.fillMaxWidth()) {
                            Slider(
                                value = positionMs.coerceIn(0f, safeDur),
                                onValueChange = {
                                    scrubbing = true
                                    positionMs = it
                                },
                                onValueChangeFinished = {
                                    scrubbing = false
                                    onSeekTo(positionMs.toLong())
                                },
                                valueRange = 0f..safeDur,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                                ),
                                modifier = Modifier.fillMaxWidth().height(40.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatTime(positionMs.toLong()),
                                    color = primary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = formatTime(durationMs),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    val quickActionsRow: @Composable (Dp) -> Unit = { pillHeight ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CarActionPill(
                                icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                active = isFav,
                                activeColor = Color(0xFFFF3D5A),
                                height = pillHeight,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleFav()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            CarActionPill(
                                icon = Icons.Rounded.Shuffle,
                                active = isShuffle,
                                activeColor = primary,
                                height = pillHeight,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onShuffle()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            CarActionPill(
                                icon = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                active = repeatMode != 0,
                                activeColor = primary,
                                height = pillHeight,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onRepeat()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    val transportRow: @Composable (Dp, Dp, Dp) -> Unit = { sideSize, playSize, gap ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CarTransportButton(
                                icon = Icons.Rounded.SkipPrevious,
                                size = sideSize,
                                iconSize = sideSize * 0.54f,
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White,
                                description = strings.get("previous"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPrev()
                                },
                            )
                            CarTransportButton(
                                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                size = playSize,
                                iconSize = playSize * 0.54f,
                                containerColor = primary,
                                contentColor = Color(0xFF06070B),
                                description = strings.get(if (isPlaying) "pause" else "play"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPlayPause()
                                },
                            )
                            CarTransportButton(
                                icon = Icons.Rounded.SkipNext,
                                size = sideSize,
                                iconSize = sideSize * 0.54f,
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White,
                                description = strings.get("next"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNext()
                                },
                            )
                        }
                    }

                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(0.47f).fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.Start,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    AlbumArtImage(
                                        a = audio,
                                        modifier = Modifier
                                            .size(96.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp)),
                                        isHQ = true,
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = audio.title,
                                            color = Color.White,
                                            fontSize = 24.sp,
                                            lineHeight = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = audio.artist,
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                nextAudio?.let { next ->
                                    Text(
                                        text = strings.get("car_mode_up_next").replace("%s", next.title),
                                        color = primary.copy(alpha = 0.9f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                seekSection()
                            }

                            Column(
                                modifier = Modifier.weight(0.53f).fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                transportRow(78.dp, 108.dp, 20.dp)
                                quickActionsRow(52.dp)
                                Text(
                                    text = strings.get("car_mode_swipe_hint"),
                                    color = Color.White.copy(alpha = 0.48f),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AlbumArtImage(
                                    a = audio,
                                    modifier = Modifier
                                        .size(124.dp)
                                        .clip(RoundedCornerShape(26.dp))
                                        .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(26.dp)),
                                    isHQ = true,
                                )
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = audio.title,
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = audio.artist,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                nextAudio?.let { next ->
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.10f),
                                    ) {
                                        Text(
                                            text = strings.get("car_mode_up_next").replace("%s", next.title),
                                            color = primary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }

                            seekSection()

                            transportRow(84.dp, 120.dp, 22.dp)

                            quickActionsRow(58.dp)

                            Text(
                                text = strings.get("car_mode_swipe_hint"),
                                color = Color.White.copy(alpha = 0.48f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarTransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    size: Dp,
    iconSize: Dp,
    containerColor: Color,
    contentColor: Color,
    description: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .pressSpring(interaction, 0.90f)
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun CarActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active) activeColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) activeColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f),
        ),
        modifier = modifier
            .pressSpring(interaction, 0.94f)
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeColor else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

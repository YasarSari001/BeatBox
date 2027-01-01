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

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.ui.components.AlbumArtCache
import com.blackstack.beatbox.ui.components.AlbumArtImage
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.components.formatTime
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Metrolist oynatıcısındaki gibi tam ekran bulanık albüm kapağı.
 *
 * Kapak bit eşlemi yalnızca bellek önbelleğinde varsa çizilir; ana kapak
 * yüklenirken burada ikinci bir ağ isteği veya yükleme göstergesi oluşmaz.
 * API 31 öncesinde gerçek blur bulunmadığından kapak düşük opaklıkta doku
 * olarak kalır ve tema renklerinden bir gradyan devreye girer.
 */
@Composable
internal fun PlayerBackdrop(
    audio: AudioFile,
    modifier: Modifier = Modifier,
    beatPulseProvider: () -> Float = { 0f },
    edgeAuraEnabled: Boolean = true,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    // Tam ekran blur en pahalı efekt; performans modunda ve eski cihazlarda
    // atlanır, yerine yarı saydam kapak dokusu kullanılır.
    val performanceMode = rememberPerformanceMode()
    val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !performanceMode
    var bitmap by remember(audio.id) { mutableStateOf(AlbumArtCache.bitmapCache.get(audio.id)) }

    LaunchedEffect(audio.id) {
        var attempts = 0
        while (bitmap == null && attempts < 40) {
            delay(150)
            bitmap = AlbumArtCache.bitmapCache.get(audio.id)
            attempts++
        }
    }

    // API 31 öncesi gerçek bulanıklık yok. Bunun yerine kapak önceden küçültülür;
    // küçük görüntü büyütülünce yumuşak bir arka plan elde edilir.
    var smallArt by remember(audio.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(bitmap, useBlur) {
        val art = bitmap
        smallArt = if (art != null && !useBlur && art.width > 48) {
            withContext(Dispatchers.Default) {
                val height = (48f * art.height / art.width).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(art, 48, height, true)
            }
        } else {
            null
        }
    }

    Box(modifier.fillMaxSize().background(Color(0xFF07080D))) {
        bitmap?.let { art ->
            val shown = if (useBlur) art else (smallArt ?: art)
            Image(
                bitmap = shown.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (useBlur) 1.2f else 1.05f
                        scaleY = if (useBlur) 1.2f else 1.05f
                        // Kapak daha görünür olsun diye saydamlık yükseltildi.
                        alpha = if (useBlur) 0.78f else 0.30f
                    }
                    .then(if (useBlur) Modifier.blur(90.dp) else Modifier)
            )
        }
        // Aurora ışıkları çok yavaşça süzülür. Hareket azaltma veya
        // performans modu açıkken ışıklar sabit kalır.
        val reducedMotion = LocalReducedMotion.current
        val animateAurora = !reducedMotion && !performanceMode
        val auroraPhase = if (animateAurora) {
            val transition = rememberInfiniteTransition(label = "aurora_drift")
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 14000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "aurora_phase"
            )
        } else {
            remember { mutableStateOf(0f) }
        }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    // Faz ve beat yalnızca çizim aşamasında okunur; her karede
                    // recomposition olmaz, sadece bu katman yeniden çizilir.
                    val drift = auroraPhase.value
                    val pulse = if (animateAurora) beatPulseProvider().coerceIn(0f, 1f) else 0f
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.30f + pulse * 0.16f), Color.Transparent),
                            center = Offset(
                                size.width * (0.48f + 0.14f * drift),
                                size.height * (0.18f + 0.08f * drift)
                            ),
                            radius = size.width * (0.95f - 0.08f * drift + pulse * 0.12f)
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(secondary.copy(alpha = 0.18f + pulse * 0.12f), Color.Transparent),
                            center = Offset(
                                size.width * (0.12f + 0.16f * (1f - drift)),
                                size.height * (0.78f - 0.10f * drift)
                            ),
                            radius = size.width * (0.88f + 0.10f * drift + pulse * 0.10f)
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(tertiary.copy(alpha = 0.14f + pulse * 0.10f), Color.Transparent),
                            center = Offset(
                                size.width * (0.86f - 0.18f * drift),
                                size.height * (0.52f + 0.16f * (1f - drift))
                            ),
                            radius = size.width * (0.72f + pulse * 0.14f)
                        )
                    )
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.16f),
                            0.45f to Color.Black.copy(alpha = 0.04f),
                            1f to Color.Black.copy(alpha = 0.84f)
                        )
                    )
                    // Ambient Edge Aura: ekran kenarlarında tempoya duyarlı ince ışık.
                    if (animateAurora && edgeAuraEnabled) {
                        val edgeAlpha = (0.08f + pulse * 0.28f).coerceIn(0f, 0.40f)
                        val edgeDepth = 26.dp.toPx() + pulse * 24.dp.toPx()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(primary.copy(alpha = edgeAlpha), Color.Transparent),
                                startY = 0f,
                                endY = edgeDepth,
                            ),
                            size = androidx.compose.ui.geometry.Size(size.width, edgeDepth),
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, secondary.copy(alpha = edgeAlpha)),
                                startY = size.height - edgeDepth,
                                endY = size.height,
                            ),
                            topLeft = Offset(0f, size.height - edgeDepth),
                            size = androidx.compose.ui.geometry.Size(size.width, edgeDepth),
                        )
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(primary.copy(alpha = edgeAlpha * 0.8f), Color.Transparent),
                                startX = 0f,
                                endX = edgeDepth * 0.8f,
                            ),
                            size = androidx.compose.ui.geometry.Size(edgeDepth * 0.8f, size.height),
                        )
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, secondary.copy(alpha = edgeAlpha * 0.8f)),
                                startX = size.width - edgeDepth * 0.8f,
                                endX = size.width,
                            ),
                            topLeft = Offset(size.width - edgeDepth * 0.8f, 0f),
                            size = androidx.compose.ui.geometry.Size(edgeDepth * 0.8f, size.height),
                        )
                    }
                }
        )
    }
}

/**
 * Dokununca hafifçe küçülen yuvarlak oynatıcı düğmesi.
 * [LocalReducedMotion] etkinse ölçek animasyonu atlanır.
 */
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
    enabled: Boolean = true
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
        label = "player_icon_scale"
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
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Oynatıcının üst çubuğu: daralt, "şimdi çalıyor" ve sağdaki eylemler. */
@Composable
internal fun PlayerTopBar(
    strings: Strings,
    onCollapse: () -> Unit,
    onOpenEQ: (() -> Unit)?,
    moreMenu: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxWidth().height(52.dp)) {
        PlayerScaleIconButton(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDescription = strings.get("collapse"),
            onClick = onCollapse,
            modifier = Modifier.align(Alignment.CenterStart),
            iconSize = 26.dp
        )
        Text(
            text = strings.get("now_playing_badge"),
            modifier = Modifier.align(Alignment.Center),
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            maxLines = 1
        )
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onOpenEQ != null) {
                PlayerScaleIconButton(
                    icon = Icons.Rounded.Equalizer,
                    contentDescription = strings.get("equalizer"),
                    onClick = onOpenEQ
                )
            }
            moreMenu()
        }
    }
}

/** Kapak altındaki başlık, sanatçı, favori ve paylaş satırı. */
@Composable
internal fun PlayerTrackInfo(
    audio: AudioFile,
    isFav: Boolean,
    strings: Strings,
    onToggleFav: () -> Unit,
    onShare: () -> Unit,
    onShareCard: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val artistLabel = audio.artist
        .takeIf { it.isNotBlank() && it != "<unknown>" }
        ?: strings.get("unknown_artist")
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = audio.title,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = artistLabel,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        PlayerScaleIconButton(
            icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = strings.get("favorite"),
            onClick = onToggleFav,
            tint = if (isFav) Color(0xFFFF4D8D) else Color.White,
            containerColor = if (isFav) {
                Color(0xFFFF4D8D).copy(alpha = 0.18f)
            } else {
                Color.White.copy(alpha = 0.16f)
            }
        )
        if (onShareCard != null) {
            Spacer(Modifier.width(8.dp))
            PlayerScaleIconButton(
                icon = Icons.Rounded.Image,
                contentDescription = strings.get("share_card_title"),
                onClick = onShareCard
            )
        }
        Spacer(Modifier.width(8.dp))
        PlayerScaleIconButton(
            icon = Icons.Rounded.Share,
            contentDescription = strings.get("share"),
            onClick = onShare
        )
    }
}

/**
 * Metrolist'teki geniş hap biçimli taşıma kontrolleri:
 * önceki, etiketli oynat/duraklat ve sonraki.
 */
@Composable
internal fun PlayerPrimaryControls(
    isPlaying: Boolean,
    strings: Strings,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PlayerTransportButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = strings.get("previous"),
            onClick = onPrev,
            modifier = Modifier.weight(0.62f).height(68.dp),
            containerColor = Color.White.copy(alpha = 0.10f),
            contentColor = Color.White
        )
        PlayerTransportButton(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) strings.get("pause") else strings.get("play"),
            label = if (isPlaying) strings.get("pause") else strings.get("play"),
            onClick = onPlayPause,
            modifier = Modifier.weight(1.9f).height(74.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
        PlayerTransportButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = strings.get("next"),
            onClick = onNext,
            modifier = Modifier.weight(0.62f).height(68.dp),
            containerColor = Color.White.copy(alpha = 0.10f),
            contentColor = Color.White
        )
    }
}

@Composable
private fun PlayerTransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    containerColor: Color,
    contentColor: Color
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.94f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 600f)
        },
        label = "player_transport_scale"
    )
    val tapHaptic = rememberNavigationHaptic()
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(10.dp, shape, spotColor = containerColor),
        shape = shape,
        color = containerColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = {
                        tapHaptic()
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (label == null) {
                Icon(
                    icon,
                    contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = contentColor, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = label,
                        color = contentColor,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Yüzen kontrol dock'u: karıştır, önceki, büyük oynat/duraklat, sonraki,
 * tekrar. Cam bir hap içinde ortalanmıştır.
 */
@Composable
internal fun PlayerControlsDock(
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    strings: Strings,
    onShuffle: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(34.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PlayerScaleIconButton(
                icon = Icons.Rounded.Shuffle,
                contentDescription = strings.get("shuffle"),
                onClick = onShuffle,
                size = 48.dp,
                tint = if (isShuffle) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.82f),
                containerColor = if (isShuffle) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    Color.Transparent
                }
            )
            PlayerScaleIconButton(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = strings.get("previous"),
                onClick = onPrev,
                size = 48.dp,
                iconSize = 30.dp,
                containerColor = Color.Transparent
            )
            // Oynat/duraklat: dock'un ortasındaki büyük yuvarlak düğme.
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val tapHaptic = rememberNavigationHaptic()
            val reducedMotion = LocalReducedMotion.current
            val playScale by animateFloatAsState(
                targetValue = if (pressed && !reducedMotion) 0.92f else 1f,
                animationSpec = if (reducedMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 700f)
                },
                label = "player_dock_play_scale"
            )
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .graphicsLayer {
                        scaleX = playScale
                        scaleY = playScale
                    }
                    .shadow(12.dp, CircleShape, spotColor = MaterialTheme.colorScheme.primary)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        onClick = {
                            tapHaptic()
                            onPlayPause()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) strings.get("pause") else strings.get("play"),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }
            PlayerScaleIconButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = strings.get("next"),
                onClick = onNext,
                size = 48.dp,
                iconSize = 30.dp,
                containerColor = Color.Transparent
            )
            PlayerScaleIconButton(
                icon = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = strings.get("repeat"),
                onClick = onRepeat,
                size = 48.dp,
                tint = if (repeatMode > 0) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.82f),
                containerColor = if (repeatMode > 0) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    Color.Transparent
                }
            )
        }
    }
}

/**
 * Metrolist'teki bağlı düğme grubu: karıştır, tekrar, sözler, sıra ve
 * uyku zamanlayıcısı tek bir hap içinde.
 */
@Composable
internal fun PlayerConnectedBar(
    isShuffle: Boolean,
    repeatMode: Int,
    isLyricsActive: Boolean,
    isSleepTimerAvailable: Boolean,
    strings: Strings,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConnectedAction(
                icon = Icons.Rounded.Shuffle,
                contentDescription = strings.get("shuffle"),
                active = isShuffle,
                onClick = onShuffle,
                modifier = Modifier.weight(1f)
            )
            ConnectedDivider()
            ConnectedAction(
                icon = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = strings.get("repeat"),
                active = repeatMode > 0,
                onClick = onRepeat,
                modifier = Modifier.weight(1f)
            )
            ConnectedDivider()
            ConnectedAction(
                icon = Icons.Rounded.Subtitles,
                contentDescription = strings.get("lyrics"),
                active = isLyricsActive,
                onClick = onLyrics,
                modifier = Modifier.weight(1f)
            )
            ConnectedDivider()
            ConnectedAction(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = strings.get("queue"),
                active = false,
                onClick = onQueue,
                modifier = Modifier.weight(1f)
            )
            if (isSleepTimerAvailable) {
                ConnectedDivider()
                ConnectedAction(
                    icon = Icons.Rounded.Nightlight,
                    contentDescription = strings.get("sleep_timer"),
                    active = false,
                    onClick = onSleepTimer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ConnectedAction(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.84f else 1f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 700f)
        },
        label = "player_connected_scale"
    )
    val tapHaptic = rememberNavigationHaptic()
    val tint = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.White.copy(alpha = 0.74f)
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    tapHaptic()
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .then(
                    if (active) {
                        Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ConnectedDivider() {
    Box(
        Modifier
            .width(1.dp)
            .height(18.dp)
            .background(Color.White.copy(alpha = 0.10f))
    )
}

/** Şarkı satırı: küçük kapak, ad/sanatçı, büyüt ve menü düğmeleri. */
@Composable
internal fun PlayerTrackRow(
    audio: AudioFile,
    strings: Strings,
    onExpand: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val artistLabel = audio.artist
        .takeIf { it.isNotBlank() && it != "<unknown>" }
        ?: strings.get("unknown_artist")
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtImage(
            a = audio,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp)),
            isHQ = true
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = audio.title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = artistLabel,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        PlayerSquareButton(
            icon = Icons.Rounded.Fullscreen,
            contentDescription = strings.get("lyrics_fullscreen"),
            onClick = onExpand,
            size = 52.dp,
            radius = 20.dp,
            iconSize = 24.dp
        )
        Spacer(Modifier.width(6.dp))
        PlayerSquareButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = strings.get("more_options"),
            onClick = onMenu,
            size = 52.dp,
            radius = 20.dp,
            iconSize = 24.dp
        )
    }
}

/**
 * Alt sıradaki yuvarlatılmış kare düğme.
 * Etkin düğme vurgu rengiyle dolar; simge koyu renk olur.
 */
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
    enabled: Boolean = true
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
        label = "player_square_scale"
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
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = fg, modifier = Modifier.size(iconSize))
    }
}

/**
 * Alt eylem sırası: sıra, uyku zamanlayıcısı, karıştır, sözler, tekrar ve menü.
 * Her düğme ayrı yuvarlatılmış karedir; fotoğraftaki gibi tek hap içinde değil.
 */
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
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerSquareButton(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = strings.get("queue"),
            onClick = onQueue
        )
        Spacer(Modifier.width(4.dp))
        if (isSleepTimerAvailable) {
            PlayerSquareButton(
                icon = Icons.Rounded.Nightlight,
                contentDescription = strings.get("sleep_timer"),
                onClick = onSleepTimer
            )
            Spacer(Modifier.width(4.dp))
        }
        PlayerSquareButton(
            icon = Icons.Rounded.Shuffle,
            contentDescription = strings.get("shuffle"),
            onClick = onShuffle,
            active = isShuffle
        )
        Spacer(Modifier.width(4.dp))
        PlayerSquareButton(
            icon = Icons.Rounded.Subtitles,
            contentDescription = strings.get("lyrics"),
            onClick = onLyrics,
            active = isLyricsActive
        )
        Spacer(Modifier.width(4.dp))
        PlayerSquareButton(
            icon = if (repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = strings.get("repeat"),
            onClick = onRepeat,
            active = repeatMode > 0
        )
        Spacer(Modifier.weight(1f))
        PlayerSquareButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = strings.get("more_options"),
            onClick = onMore
        )
    }
}

/**
 * Dalga formu ilerleme çubuğu ve süre satırı.
 *
 * Oynatma konumu yalnızca burada okunur; saniyede birkaç kez güncellenen
 * konum, oynatıcının tüm ağacını değil yalnızca bu bölümü geçersiz kılar.
 * Tam ekran oynatıcı ve söz ekranı aynı bileşeni kullanır.
 */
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
    loopEndFraction: Float? = null
) {
    val pos = positionProvider()
    val trackDuration = durationMs.toFloat().takeIf { it > 0f } ?: 1f
    Column(modifier.fillMaxWidth()) {
        WaveformSeekBar(
            progress = (pos / trackDuration).coerceIn(0f, 1f),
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
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTime(pos.toLong()),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.72f)
            )
            Text(
                text = formatTime(durationMs),
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.55f)
            )
        }
    }
}

/** Menüden açılan ses düzeyi paneli. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerVolumePanel(
    volume: Int,
    maxVolume: Int,
    strings: Strings,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeMax = maxVolume.coerceAtLeast(1)
    val volumeLabel = strings.get("volume")
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (volume == 0) {
                    Icons.AutoMirrored.Rounded.VolumeOff
                } else {
                    Icons.AutoMirrored.Rounded.VolumeUp
                },
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Slider(
                value = volume.toFloat(),
                onValueChange = { onVolumeChange(it.toInt()) },
                valueRange = 0f..safeMax.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                ),
                thumb = {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        colors = SliderDefaults.colors(
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent
                        ),
                        drawStopIndicator = {}
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = volumeLabel }
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${volume * 100 / safeMax}%",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

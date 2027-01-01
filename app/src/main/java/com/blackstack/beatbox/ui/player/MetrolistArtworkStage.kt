/*
 * BeatBox Project (C) 2026
 *
 * Kapak kaydırma, komşu parça önizlemesi, çift dokunuşla sarma geri bildirimi ve
 * plak modu etkileşimi Metrolist projesinden (GPL-3.0) uyarlanmıştır:
 * PlayerScreen.kt (ArtworkSwipeBox, artworkSeekGestures, SeekFeedbackOverlay)
 */

package com.blackstack.beatbox.ui.player

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.AlbumArtImage
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp

@Immutable
internal data class SeekFeedbackState(
    val deltaSeconds: Int,
    val nonce: Int,
)

/**
 * Metrolist'teki hassasiyet formülü: sensitivity 0..100 arası, eşiği %60..%12 arasına ölçekler.
 */
private fun swipeThresholdPx(paneWidthPx: Float, sensitivity: Float): Float {
    val norm = (sensitivity.coerceIn(0f, 100f)) / 100f
    val fraction = 0.56f - norm * 0.42f
    return (paneWidthPx * fraction).coerceIn(64f, maxOf(120f, paneWidthPx * 0.65f))
}

/**
 * Metrolist orta sahne alanı:
 * - Yatay sürüklemede önceki/sonraki şarkı kapağını ve `SwipeSongPreview` kartını gösterir
 * - Sol/sağ çift dokunuşla ±sarma (`seekDurationSeconds`) + kademeli çarpan + animasyonlu geri bildirim
 * - Aşağı lastik bant sürükleme ile oynatıcıyı kapatır
 * - `COMPACT` modda Plak modu, 3D eğim paralaksı ve beat-reactive hale destekler
 * - `FULLSCREEN` modda kapağı gizleyip tam ekran akışı ortaya çıkarır, jestleri korur
 */
@Composable
internal fun MetrolistArtworkStage(
    audio: AudioFile,
    prevAudio: AudioFile?,
    nextAudio: AudioFile?,
    isPlaying: Boolean,
    styleConfig: PlayerStyleConfig,
    beatPulseProvider: () -> Float,
    morphAlphaProvider: () -> Float,
    activeLyricLine: String?,
    strings: Strings,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCollapse: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleVinylMode: () -> Unit,
    onOpenLyrics: () -> Unit,
    onArtBoundsChange: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reducedMotion = LocalReducedMotion.current
    val haptic = rememberNavigationHaptic()
    val scope = rememberCoroutineScope()

    var seekFeedback by remember { mutableStateOf<SeekFeedbackState?>(null) }
    var seekFeedbackVisible by remember { mutableStateOf(false) }
    var seekMultiplier by remember { mutableIntStateOf(1) }
    var lastDoubleTapMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(seekFeedback?.nonce) {
        if (seekFeedback != null) {
            seekFeedbackVisible = true
            delay(680)
            seekFeedbackVisible = false
        }
    }

    var dragX by remember(audio.id) { mutableFloatStateOf(0f) }
    var dragY by remember(audio.id) { mutableFloatStateOf(0f) }
    var dismissDrag by remember(audio.id) { mutableFloatStateOf(0f) }
    var isHorizontalSwiping by remember(audio.id) { mutableStateOf(false) }
    var showSwipePreview by remember(audio.id) { mutableStateOf(false) }
    var thresholdCrossed by remember(audio.id) { mutableStateOf(false) }

    // Yatay sürükleme yeterince tutulursa komşu şarkı önizleme kartı belirir.
    LaunchedEffect(isHorizontalSwiping) {
        if (isHorizontalSwiping) {
            delay(180)
            showSwipePreview = true
        } else {
            showSwipePreview = false
        }
    }

    val settledDragX by animateFloatAsState(
        targetValue = if (isHorizontalSwiping) dragX else 0f,
        animationSpec = if (isHorizontalSwiping) tween(0) else spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "swipe_drag_x",
    )

    val activeLyricBlock: @Composable () -> Unit = {
        val text = activeLyricLine
        if (!text.isNullOrBlank() && styleConfig.showLyricsOnPlayer && styleConfig.thumbnailStyle == PlayerThumbnailStyle.COMPACT) {
            ActiveLyricPill(
                text = text,
                onClick = onOpenLyrics,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val stageWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val artSize = minOf(maxWidth * 0.82f, maxHeight * 0.88f)
        val dismissThresholdPx = with(density) { artSize.toPx() }.coerceAtLeast(220f) * 0.24f

        val gestureModifier = Modifier
            .fillMaxSize()
            .pointerInput(audio.id, styleConfig.seekDurationSeconds, styleConfig.seekExtraSeconds, styleConfig.thumbnailStyle) {
                detectTapGestures(
                    onTap = {
                        haptic()
                        if (styleConfig.thumbnailStyle == PlayerThumbnailStyle.COMPACT) {
                            onToggleVinylMode()
                        }
                    },
                    onDoubleTap = { offset ->
                        val now = SystemClock.uptimeMillis()
                        seekMultiplier = if (styleConfig.seekExtraSeconds && (now - lastDoubleTapMs) in 0..1000) {
                            seekMultiplier + 1
                        } else {
                            1
                        }
                        lastDoubleTapMs = now
                        val forward = offset.x >= size.width / 2f
                        val secs = styleConfig.seekDurationSeconds * seekMultiplier * (if (forward) 1 else -1)
                        haptic()
                        onSeekBy(secs * 1_000L)
                        seekFeedback = SeekFeedbackState(secs, (seekFeedback?.nonce ?: 0) + 1)
                    },
                )
            }
            .pointerInput(audio.id, styleConfig.swipeThumbnail, styleConfig.swipeSensitivity) {
                var totalX = 0f
                var totalY = 0f
                detectDragGestures(
                    onDragStart = {
                        totalX = 0f
                        totalY = 0f
                        dragX = 0f
                        dragY = 0f
                        isHorizontalSwiping = false
                        thresholdCrossed = false
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        totalX += amount.x
                        totalY += amount.y
                        val horizontal = abs(totalX) >= abs(totalY)
                        if (horizontal && styleConfig.swipeThumbnail) {
                            isHorizontalSwiping = true
                            val clamped = totalX.coerceIn(-stageWidthPx * 0.72f, stageWidthPx * 0.72f)
                            dragX = clamped
                            dismissDrag = 0f
                        } else if (!horizontal) {
                            isHorizontalSwiping = false
                            dragX = 0f
                            dismissDrag = if (totalY > 0f) rubberBandDistance(totalY, dismissThresholdPx) else 0f
                            val crossed = totalY > dismissThresholdPx
                            if (crossed && !thresholdCrossed) {
                                thresholdCrossed = true
                                haptic()
                            } else if (!crossed) {
                                thresholdCrossed = false
                            }
                        }
                    },
                    onDragEnd = {
                        val horiz = abs(totalX) >= abs(totalY)
                        if (horiz && styleConfig.swipeThumbnail) {
                            val thresh = swipeThresholdPx(stageWidthPx, styleConfig.swipeSensitivity)
                            if (abs(totalX) >= thresh) {
                                haptic()
                                val fromLeft = totalX > 0f
                                if (isRtl) {
                                    if (fromLeft) onNext() else onPrev()
                                } else {
                                    if (fromLeft) onPrev() else onNext()
                                }
                            }
                            isHorizontalSwiping = false
                            dragX = 0f
                        } else if (!horiz && totalY > dismissThresholdPx) {
                            dismissDrag = 0f
                            onCollapse()
                        } else {
                            scope.launch {
                                animate(dismissDrag, 0f) { v, _ -> dismissDrag = v }
                            }
                        }
                        thresholdCrossed = false
                    },
                    onDragCancel = {
                        isHorizontalSwiping = false
                        dragX = 0f
                        thresholdCrossed = false
                        scope.launch {
                            animate(dismissDrag, 0f) { v, _ -> dismissDrag = v }
                        }
                    },
                )
            }

        Box(modifier = gestureModifier, contentAlignment = Alignment.Center) {
            if (styleConfig.thumbnailStyle == PlayerThumbnailStyle.COMPACT) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (styleConfig.activeLyricsAboveArtwork) activeLyricBlock()

                    val effectiveX = settledDragX
                    val neighborAudio = when {
                        effectiveX > 12f -> if (isRtl) nextAudio else prevAudio
                        effectiveX < -12f -> if (isRtl) prevAudio else nextAudio
                        else -> null
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Sürükleme sırasında yan taraftan gelen komşu kapak.
                        if (neighborAudio != null && abs(effectiveX) > 4f) {
                            val offsetNeighborPx = if (effectiveX > 0f) effectiveX - stageWidthPx * 0.90f else effectiveX + stageWidthPx * 0.90f
                            Box(
                                modifier = Modifier
                                    .size(artSize)
                                    .graphicsLayer {
                                        translationX = offsetNeighborPx
                                        alpha = (abs(effectiveX) / (stageWidthPx * 0.45f)).coerceIn(0.25f, 1f)
                                    }
                                    .clip(RoundedCornerShape(24.dp)),
                            ) {
                                AlbumArtImage(neighborAudio, Modifier.fillMaxSize(), isHQ = true)
                            }
                        }

                        // Mevcut kapak / plak.
                        Box(
                            modifier = Modifier.graphicsLayer { translationX = effectiveX },
                            contentAlignment = Alignment.Center,
                        ) {
                            PlayerArtworkCard(
                                audio = audio,
                                size = artSize,
                                dismissDrag = dismissDrag,
                                dismissThreshold = dismissThresholdPx,
                                alphaProvider = morphAlphaProvider,
                                isPlaying = isPlaying,
                                vinylMode = styleConfig.vinylMode,
                                beatPulseProvider = beatPulseProvider,
                                onBoundsChange = onArtBoundsChange,
                            )
                        }
                    }

                    if (!styleConfig.activeLyricsAboveArtwork) activeLyricBlock()
                }
            } else {
                // Tam ekran kapak stilinde merkezde kapak kartı çizilmez;
                // ancak hero morph koordinatları ve dokunma alanı korunur.
                Box(
                    modifier = Modifier
                        .size(artSize)
                        .onGloballyPositioned { onArtBoundsChange(it.boundsInRoot()) },
                )
            }

            // Yatay kaydırma sırasında komşu şarkı bilgi kartı (`SwipeSongPreview`).
            val previewTrack = when {
                dragX > 20f -> if (isRtl) nextAudio else prevAudio
                dragX < -20f -> if (isRtl) prevAudio else nextAudio
                else -> null
            }
            AnimatedVisibility(
                visible = showSwipePreview && previewTrack != null,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)),
                exit = fadeOut(tween(240)),
                modifier = Modifier
                    .align(if (dragX > 0f) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(12.dp),
            ) {
                previewTrack?.let { SwipeSongPreviewCard(it, strings) }
            }

            // Çift dokunuşla ileri/geri sarma göstergesi (`SeekFeedbackOverlay`).
            SeekFeedbackBadge(
                feedback = seekFeedback,
                visible = seekFeedbackVisible,
                reducedMotion = reducedMotion,
                strings = strings,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun ActiveLyricPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .widthIn(max = 340.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.Black.copy(alpha = 0.34f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.94f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun SwipeSongPreviewCard(
    song: AudioFile,
    strings: Strings,
) {
    val art = rememberResolvedArtwork(song)
    val cardBg = lerp(art.seedColor, Color(0xFF141620), 0.58f).copy(alpha = 0.92f)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 230.dp)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AlbumArtImage(
                a = song,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp)),
                isHQ = false,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: strings.get("unknown_artist"),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SeekFeedbackBadge(
    feedback: SeekFeedbackState?,
    visible: Boolean,
    reducedMotion: Boolean,
    strings: Strings,
    modifier: Modifier = Modifier,
) {
    val delta = feedback?.deltaSeconds ?: 0
    val forward = delta >= 0
    val text = strings.get("seconds_short").replace("%d", abs(delta).toString())
    val nudge = remember { Animatable(0f) }
    LaunchedEffect(feedback?.nonce, reducedMotion) {
        if (feedback != null && !reducedMotion) {
            nudge.snapTo(if (forward) 14f else -14f)
            nudge.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 420f))
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.75f, animationSpec = tween(180)) + fadeIn(tween(150)),
        exit = scaleOut(targetScale = 0.92f, animationSpec = tween(220)) + fadeOut(tween(200)),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black.copy(alpha = 0.62f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 92.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (forward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer { translationX = nudge.value },
                )
                Text(
                    text = if (forward) "+$text" else "-$text",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PlayerArtworkCard(
    audio: AudioFile,
    size: Dp,
    dismissDrag: Float,
    dismissThreshold: Float,
    alphaProvider: () -> Float,
    isPlaying: Boolean,
    vinylMode: Boolean,
    beatPulseProvider: () -> Float,
    onBoundsChange: (Rect) -> Unit,
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    var coverTiltX by remember { mutableFloatStateOf(0f) }
    var coverTiltY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(sensorManager, reducedMotion, performanceMode) {
        val sensor = if (sensorManager != null && !reducedMotion && !performanceMode) {
            sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        } else {
            null
        }
        if (sensor == null || sensorManager == null) {
            coverTiltX = 0f
            coverTiltY = 0f
            onDispose { }
        } else {
            var smoothX = coverTiltX
            var smoothY = coverTiltY
            var lastUpdate = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val gx = event.values[0] / SensorManager.GRAVITY_EARTH
                    val gy = event.values[1] / SensorManager.GRAVITY_EARTH
                    smoothX = smoothX * 0.82f + (gy / 0.7f).coerceIn(-1f, 1f) * 0.18f
                    smoothY = smoothY * 0.82f + (gx / 0.7f).coerceIn(-1f, 1f) * 0.18f
                    val now = SystemClock.uptimeMillis()
                    if (now - lastUpdate >= 80L) {
                        lastUpdate = now
                        if (abs(smoothX - coverTiltX) > 0.02f) coverTiltX = smoothX
                        if (abs(smoothY - coverTiltY) > 0.02f) coverTiltY = smoothY
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose {
                sensorManager.unregisterListener(listener)
                coverTiltX = 0f
                coverTiltY = 0f
            }
        }
    }

    val vinylAngle = remember { Animatable(0f) }
    LaunchedEffect(vinylMode, isPlaying, reducedMotion, performanceMode) {
        if (!vinylMode || !isPlaying || reducedMotion || performanceMode) return@LaunchedEffect
        while (true) {
            vinylAngle.animateTo(
                targetValue = vinylAngle.value + 360f,
                animationSpec = tween(durationMillis = 8_000, easing = LinearEasing),
            )
            vinylAngle.snapTo(vinylAngle.value % 360f)
        }
    }
    val tonearmAngle by animateFloatAsState(
        targetValue = if (vinylMode && isPlaying) 24f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "tonearm_angle",
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val shape = if (vinylMode) CircleShape else RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .size(size)
            .onGloballyPositioned { onBoundsChange(it.boundsInRoot()) }
            .graphicsLayer {
                val progress = (dismissDrag / dismissThreshold.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val pulse = if (!reducedMotion && !performanceMode) beatPulseProvider().coerceIn(0f, 1f) else 0f
                alpha = alphaProvider() * (1f - 0.18f * progress)
                translationY = dismissDrag
                val dragScale = (1f - 0.06f * progress) * (1f + pulse * 0.028f)
                scaleX = dragScale
                scaleY = dragScale
                rotationX = -coverTiltX * 4.5f
                rotationY = coverTiltY * 5.5f
                translationX = coverTiltY * 5.dp.toPx()
                cameraDistance = 16f * density
            }
            .shadow(22.dp, shape, spotColor = Color.Black)
            .clip(shape),
    ) {
        if (vinylMode) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = vinylAngle.value },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = this.size.minDimension / 2f
                        val c = Offset(this.size.width / 2f, this.size.height / 2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF1A1B22), Color(0xFF0A0A0E), Color(0xFF16171E)),
                            ),
                            radius = r,
                            center = c,
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.08f),
                            startAngle = -35f,
                            sweepAngle = 55f,
                            useCenter = true,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f),
                        )
                        val grooveCount = 12
                        for (g in 1..grooveCount) {
                            val gr = r * (0.44f + (g / grooveCount.toFloat()) * 0.52f)
                            drawCircle(
                                color = Color.White.copy(alpha = if (g % 3 == 0) 0.09f else 0.04f),
                                radius = gr,
                                center = c,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.35f),
                            radius = r - 1.dp.toPx(),
                            center = c,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                    AlbumArtImage(
                        audio,
                        Modifier
                            .size(size * 0.44f)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        true,
                    )
                    Box(
                        Modifier
                            .size(14.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0A0E))
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.86f, 0.14f)
                            rotationZ = tonearmAngle
                        },
                ) {
                    val pivot = Offset(this.size.width * 0.86f, this.size.height * 0.14f)
                    val tip = Offset(this.size.width * 0.72f, this.size.height * 0.52f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.82f),
                        start = pivot,
                        end = tip,
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = Color(0xFF232530), radius = 10.dp.toPx(), center = pivot)
                    drawCircle(color = primaryColor, radius = 4.dp.toPx(), center = pivot)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(tip.x - 5.dp.toPx(), tip.y - 2.dp.toPx()),
                        size = Size(10.dp.toPx(), 14.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
        } else {
            AlbumArtImage(audio, Modifier.fillMaxSize(), true)
            Box(
                Modifier
                    .fillMaxSize()
                    .border(1.dp, Color.White.copy(alpha = 0.10f), shape),
            )
        }
        if (!reducedMotion && !performanceMode) {
            Canvas(Modifier.fillMaxSize()) {
                val pulse = beatPulseProvider().coerceIn(0f, 1f)
                if (pulse > 0.02f) {
                    val strokeW = (2.dp.toPx() + pulse * 4.dp.toPx())
                    if (vinylMode) {
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                            radius = size.toPx() / 2f - strokeW / 2f,
                            style = Stroke(width = strokeW),
                            alpha = pulse * 0.58f,
                        )
                    } else {
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
                            cornerRadius = CornerRadius(18.dp.toPx()),
                            style = Stroke(width = strokeW),
                            alpha = pulse * 0.52f,
                        )
                    }
                }
            }
        }
    }
}

private fun rubberBandDistance(distance: Float, threshold: Float): Float {
    if (distance <= 0f) return 0f
    if (distance <= threshold) return distance
    val limit = threshold * 1.6f
    return threshold + (limit - threshold) * (1f - exp(-(distance - threshold) / threshold))
}

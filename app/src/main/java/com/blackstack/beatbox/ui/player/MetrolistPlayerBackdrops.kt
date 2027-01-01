/*
 * BeatBox Project (C) 2026
 *
 * Tam ekran oynatıcı arka plan ve tam ekran kapak akışı Metrolist projesinden
 * (GPL-3.0, https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır:
 * PlayerArtworkBackground.kt, FullscreenArtworkBleed.kt, LiquidBackground.kt,
 * ArtworkBackgroundShader.kt, PlatformLiquidBackgroundCanvas.android.kt
 */

package com.blackstack.beatbox.ui.player

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.metadata.ArtworkDecoder
import com.blackstack.beatbox.metadata.SongMetadataRepository
import com.blackstack.beatbox.ui.components.AlbumArtCache
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.PlayerColorExtractor
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint

@Immutable
internal data class ResolvedArtwork(
    val audioId: Long,
    val bitmap: Bitmap?,
    val paletteColors: List<Color>,
    val seedColor: Color,
    val bleedTone: Color,
)

/**
 * Arka planın koyu olup olmadığını belirler. Metin ve tek renkli kontrol
 * renkleri buna göre seçilir.
 */
@Composable
internal fun isPlayerBackdropDark(
    style: PlayerBackgroundStyle,
    thumbnailStyle: PlayerThumbnailStyle,
    lyricsVisible: Boolean,
    hasArtwork: Boolean,
): Boolean {
    if (thumbnailStyle == PlayerThumbnailStyle.FULLSCREEN && hasArtwork && !lyricsVisible) {
        return true
    }
    return when (style) {
        PlayerBackgroundStyle.SOLID -> MaterialTheme.colorScheme.surface.luminance() < 0.5f
        PlayerBackgroundStyle.LIQUID ->
            !hasArtwork || MaterialTheme.colorScheme.surface.luminance() < 0.5f
        PlayerBackgroundStyle.BLURRED_ARTWORK ->
            !hasArtwork || true
        PlayerBackgroundStyle.GRADIENT,
        PlayerBackgroundStyle.ANIMATED_GRADIENT,
        -> true
    }
}

/**
 * Şarkının albüm kapağını bellek önbelleğinden veya medyadan çözümler,
 * arka plan gradyan renklerini ve tam ekran taşma tonunu çıkarır.
 */
@Composable
internal fun rememberResolvedArtwork(
    audio: AudioFile?,
    fallbackSeed: Color = MaterialTheme.colorScheme.primary,
): ResolvedArtwork {
    val context = LocalContext.current
    val resolvedPath = audio?.id?.let { SongMetadataRepository.resolvedArtwork[it] }
    val initialBitmap = audio?.let { AlbumArtCache.bitmapCache.get(it.id) }
    var state by remember(audio?.id, resolvedPath) {
        val seed = initialBitmap?.let {
            PlayerColorExtractor.extractColors(it, fallbackSeed)
        }
        mutableStateOf(
            ResolvedArtwork(
                audioId = audio?.id ?: -1L,
                bitmap = initialBitmap,
                paletteColors = seed?.let { listOf(it.dominant, it.secondary, Color(0xFF0A0B10)) }
                    ?: listOf(fallbackSeed),
                seedColor = seed?.dominant ?: fallbackSeed,
                bleedTone = seed?.dominant?.let { lerp(it, Color.Black, 0.55f) } ?: Color(0xFF0B0D14),
            ),
        )
    }

    LaunchedEffect(audio?.id, audio?.artworkPath, resolvedPath, fallbackSeed) {
        if (audio == null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            loadArtworkBitmapForPlayer(context, audio, resolvedPath)
        }
        if (loaded != null) {
            val extracted = withContext(Dispatchers.Default) {
                PlayerColorExtractor.extractColors(loaded, fallbackSeed)
            }
            state = ResolvedArtwork(
                audioId = audio.id,
                bitmap = loaded,
                paletteColors = listOf(
                    extracted.dominant,
                    lerp(extracted.secondary, Color.Black, 0.28f),
                    lerp(extracted.dominant, Color.Black, 0.72f),
                ),
                seedColor = extracted.dominant,
                bleedTone = lerp(extracted.dominant, Color.Black, 0.55f),
            )
        }
    }
    return state
}

internal suspend fun loadArtworkBitmapForPlayer(
    context: Context,
    audio: AudioFile,
    resolvedPath: String? = SongMetadataRepository.resolvedArtwork[audio.id],
    targetSize: Int = 512,
): Bitmap? {
    AlbumArtCache.bitmapCache.get(audio.id)?.takeIf { !it.isRecycled && it.width >= 256 }?.let { return it }

    var bitmap: Bitmap? = null
    if (audio.albumId > 0) {
        bitmap = runCatching {
            val uri = ContentUris.withAppendedId("content://media/external/audio/albumart".toUri(), audio.albumId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(uri, android.util.Size(targetSize, targetSize), null)
            } else {
                ArtworkDecoder.decode(context, uri, targetSize)
            }
        }.getOrNull()
    }
    if (bitmap == null) {
        bitmap = runCatching {
            context.contentResolver.openFileDescriptor(audio.uri, "r")?.use { pfd ->
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(pfd.fileDescriptor)
                    retriever.embeddedPicture?.let { bytes -> ArtworkDecoder.decode(bytes, targetSize) }
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }.getOrNull()
    }
    if (bitmap == null) {
        val path = audio.artworkPath ?: resolvedPath
        if (!path.isNullOrBlank()) {
            bitmap = runCatching { ArtworkDecoder.decode(java.io.File(path), targetSize) }.getOrNull()
        }
    }
    if (bitmap == null) {
        bitmap = AlbumArtCache.bitmapCache.get(audio.id)?.takeIf { !it.isRecycled }
    } else if (AlbumArtCache.bitmapCache.get(audio.id) == null) {
        AlbumArtCache.bitmapCache.put(audio.id, bitmap)
    }
    return bitmap
}

/**
 * Şarkı sözü ekranıyla (`LyricsScreen`) geriye dönük uyumluluğu koruyan varsayılan
 * bulanık kapak arka plan sarmalayıcısı.
 */
@Composable
internal fun PlayerBackdrop(
    audio: AudioFile,
    modifier: Modifier = Modifier,
    beatPulseProvider: () -> Float = { 0f },
    edgeAuraEnabled: Boolean = true,
) {
    val art = rememberResolvedArtwork(audio)
    MetrolistPlayerBackdrop(
        audio = audio,
        resolvedArtwork = art,
        backgroundStyle = PlayerBackgroundStyle.BLURRED_ARTWORK,
        thumbnailStyle = PlayerThumbnailStyle.COMPACT,
        isPlaying = true,
        isLyricsVisible = false,
        textBounds = null,
        beatPulseProvider = beatPulseProvider,
        edgeAuraEnabled = edgeAuraEnabled,
        modifier = modifier,
    )
}

/**
 * Metrolist oynatıcısının tüm arka plan stillerini çizer:
 * - `BLURRED_ARTWORK`: Bulanık tam ekran kapak + ambient mesh
 * - `SOLID`: Material tema yüzey rengi
 * - `GRADIENT`: Kapaktan çıkarılan statik 3 duraklı gradyan
 * - `ANIMATED_GRADIENT`: Sürekli yumuşak faz kaymalı animasyonlu gradyan
 * - `LIQUID`: Çok katmanlı dönen sıvı kapak gölgelendiricisi (API 33+ AGSL / CPU yedek)
 *
 * `thumbnailStyle == FULLSCREEN` (ve sözler kapalı) iken Metrolist'teki
 * `FullscreenArtworkBleed` devreye girer.
 */
@Composable
internal fun MetrolistPlayerBackdrop(
    audio: AudioFile,
    resolvedArtwork: ResolvedArtwork,
    backgroundStyle: PlayerBackgroundStyle,
    thumbnailStyle: PlayerThumbnailStyle,
    isPlaying: Boolean,
    isLyricsVisible: Boolean,
    textBounds: Rect?,
    beatPulseProvider: () -> Float = { 0f },
    edgeAuraEnabled: Boolean = true,
    canvasLayer: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val performanceMode = rememberPerformanceMode()
    val reducedMotion = LocalReducedMotion.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() >= 0.5f

    val animateVisuals = isPlaying && !reducedMotion && !performanceMode
    val usesFullscreenBleed = thumbnailStyle == PlayerThumbnailStyle.FULLSCREEN &&
        !isLyricsVisible &&
        resolvedArtwork.bitmap != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (backgroundStyle == PlayerBackgroundStyle.SOLID && !usesFullscreenBleed) {
                    surfaceColor
                } else {
                    Color(0xFF07080D)
                },
            ),
    ) {
        if (usesFullscreenBleed) {
            FullscreenArtworkBleedLayer(
                audioId = audio.id,
                bitmap = resolvedArtwork.bitmap,
                bleedTone = resolvedArtwork.bleedTone,
                textBounds = textBounds,
                allowBlur = !performanceMode,
            )
        } else {
            when (backgroundStyle) {
                PlayerBackgroundStyle.SOLID -> {
                    // Temiz tek renk zemin (surfaceContainer).
                }

                PlayerBackgroundStyle.BLURRED_ARTWORK -> {
                    BlurredArtworkBackdrop(
                        audioId = audio.id,
                        bitmap = resolvedArtwork.bitmap,
                        performanceMode = performanceMode,
                        isLyricsVisible = isLyricsVisible,
                        primary = primary,
                        secondary = secondary,
                        tertiary = tertiary,
                        animateAurora = !reducedMotion && !performanceMode,
                        beatPulseProvider = beatPulseProvider,
                    )
                }

                PlayerBackgroundStyle.GRADIENT,
                PlayerBackgroundStyle.ANIMATED_GRADIENT,
                -> {
                    AnimatedGradientBackdrop(
                        colors = resolvedArtwork.paletteColors,
                        animate = backgroundStyle == PlayerBackgroundStyle.ANIMATED_GRADIENT && animateVisuals,
                        isLyricsVisible = isLyricsVisible,
                    )
                }

                PlayerBackgroundStyle.LIQUID -> {
                    val bmp = resolvedArtwork.bitmap
                    if (bmp != null) {
                        LiquidBackdropLayer(
                            audioId = audio.id,
                            bitmap = bmp,
                            animate = animateVisuals && !performanceMode,
                            isLightTheme = isLightSurface && !isLyricsVisible,
                        )
                    } else {
                        AnimatedGradientBackdrop(
                            colors = resolvedArtwork.paletteColors,
                            animate = false,
                            isLyricsVisible = isLyricsVisible,
                        )
                    }
                }
            }
        }

        // Aktif Canvas / hareketli kapak klibi (hazır olduğunda yumuşakça belirir).
        canvasLayer()

        // BeatBox Ambient Edge Aura (yalnızca koyu/zengin zeminlerde ve performans modu kapalıyken).
        if (!reducedMotion && !performanceMode && edgeAuraEnabled &&
            (backgroundStyle != PlayerBackgroundStyle.SOLID || usesFullscreenBleed)
        ) {
            AmbientEdgeAuraOverlay(
                primary = primary,
                secondary = secondary,
                beatPulseProvider = beatPulseProvider,
            )
        }
    }
}

@Composable
private fun BlurredArtworkBackdrop(
    audioId: Long,
    bitmap: Bitmap?,
    performanceMode: Boolean,
    isLyricsVisible: Boolean,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    animateAurora: Boolean,
    beatPulseProvider: () -> Float,
) {
    val useNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !performanceMode
    var smallArt by remember(audioId, bitmap, useNativeBlur) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(audioId, bitmap, useNativeBlur) {
        smallArt = if (bitmap != null && !useNativeBlur && bitmap.width > 64) {
            withContext(Dispatchers.Default) {
                val h = (64f * bitmap.height / bitmap.width).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmap, 64, h, true)
            }
        } else {
            null
        }
    }

    Crossfade(targetState = bitmap to smallArt, animationSpec = tween(420), label = "blurred_bg") { (art, fallbackArt) ->
        val shown = if (useNativeBlur) art else (fallbackArt ?: art)
        if (shown != null && !shown.isRecycled) {
            Image(
                bitmap = shown.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = if (useNativeBlur) 1.22f else 1.08f
                        scaleX = s
                        scaleY = s
                        alpha = if (useNativeBlur) 0.78f else 0.42f
                    }
                    .then(if (useNativeBlur) Modifier.blur(90.dp) else Modifier),
            )
        }
    }

    val auroraPhase = if (animateAurora) {
        rememberInfiniteTransition(label = "aurora_drift").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "aurora_phase",
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val drift = auroraPhase.value
                val pulse = if (animateAurora) beatPulseProvider().coerceIn(0f, 1f) else 0f
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.26f + pulse * 0.14f), Color.Transparent),
                        center = Offset(size.width * (0.48f + 0.14f * drift), size.height * (0.18f + 0.08f * drift)),
                        radius = size.width * (0.95f - 0.08f * drift + pulse * 0.10f),
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(secondary.copy(alpha = 0.16f + pulse * 0.10f), Color.Transparent),
                        center = Offset(size.width * (0.12f + 0.16f * (1f - drift)), size.height * (0.78f - 0.10f * drift)),
                        radius = size.width * (0.88f + 0.10f * drift + pulse * 0.10f),
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(tertiary.copy(alpha = 0.12f + pulse * 0.08f), Color.Transparent),
                        center = Offset(size.width * (0.86f - 0.18f * drift), size.height * (0.52f + 0.16f * (1f - drift))),
                        radius = size.width * (0.72f + pulse * 0.12f),
                    ),
                )
                val bottomDark = if (isLyricsVisible) 0.72f else 0.84f
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.24f),
                        0.45f to Color.Black.copy(alpha = 0.14f),
                        1f to Color.Black.copy(alpha = bottomDark),
                    ),
                )
            },
    )
}

@Composable
private fun AnimatedGradientBackdrop(
    colors: List<Color>,
    animate: Boolean,
    isLyricsVisible: Boolean,
) {
    val paletteColors = remember(colors) {
        when {
            colors.size >= 3 -> listOf(colors[0], colors[1], colors[2])
            colors.size == 2 -> listOf(colors[0], colors[1], Color(0xFF0A0B10))
            colors.size == 1 -> listOf(colors[0], lerp(colors[0], Color.Black, 0.55f), Color(0xFF090A0F))
            else -> listOf(Color(0xFF1F2438), Color(0xFF101320), Color(0xFF08090E))
        }
    }
    val c0 by animateColorAsState(paletteColors[0], tween(500), label = "grad_0")
    val c1 by animateColorAsState(paletteColors[1], tween(500), label = "grad_1")
    val c2 by animateColorAsState(paletteColors[2], tween(500), label = "grad_2")

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = System.nanoTime()
        while (isActive) {
            delay(50)
            val now = System.nanoTime()
            val dtMs = ((now - last) / 1_000_000f).coerceIn(0f, 120f)
            last = now
            phase = (phase + dtMs * 0.00025f) % 3f
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val base = phase.toInt() % 3
                val frac = phase - phase.toInt()
                val resolved = listOf(c0, c1, c2)
                val top = lerp(resolved[base], resolved[(base + 1) % 3], frac)
                val mid = lerp(resolved[(base + 1) % 3], resolved[(base + 2) % 3], frac)
                val bot = lerp(resolved[(base + 2) % 3], resolved[base], frac)
                drawRect(
                    Brush.verticalGradient(
                        0.0f to top,
                        0.52f to mid,
                        1.0f to bot,
                    ),
                )
                drawRect(Color.Black.copy(alpha = if (isLyricsVisible) 0.34f else 0.22f))
            },
    )
}

@Composable
private fun AmbientEdgeAuraOverlay(
    primary: Color,
    secondary: Color,
    beatPulseProvider: () -> Float,
) {
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val pulse = beatPulseProvider().coerceIn(0f, 1f)
                val edgeAlpha = (0.07f + pulse * 0.26f).coerceIn(0f, 0.36f)
                val edgeDepth = 24.dp.toPx() + pulse * 22.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(primary.copy(alpha = edgeAlpha), Color.Transparent),
                        startY = 0f,
                        endY = edgeDepth,
                    ),
                    size = Size(size.width, edgeDepth),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, secondary.copy(alpha = edgeAlpha)),
                        startY = size.height - edgeDepth,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, size.height - edgeDepth),
                    size = Size(size.width, edgeDepth),
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(primary.copy(alpha = edgeAlpha * 0.78f), Color.Transparent),
                        startX = 0f,
                        endX = edgeDepth * 0.75f,
                    ),
                    size = Size(edgeDepth * 0.75f, size.height),
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, secondary.copy(alpha = edgeAlpha * 0.78f)),
                        startX = size.width - edgeDepth * 0.75f,
                        endX = size.width,
                    ),
                    topLeft = Offset(size.width - edgeDepth * 0.75f, 0f),
                    size = Size(edgeDepth * 0.75f, size.height),
                )
            },
    )
}

// ── Metrolist Tam Ekran Kapak Taşması (FullscreenArtworkBleed) ─────────────────────────

private const val FULLSCREEN_COVER_FRACTION = 0.64f
private const val FULLSCREEN_MAX_ZOOM = 1.6f
private const val FULLSCREEN_SCRIM_FADE = 0.20f
private const val FULLSCREEN_SCRIM_TEXT_ALPHA = 0.64f
private const val FULLSCREEN_SCRIM_BOTTOM_ALPHA = 0.84f

@Composable
private fun FullscreenArtworkBleedLayer(
    audioId: Long,
    bitmap: Bitmap?,
    bleedTone: Color,
    textBounds: Rect?,
    allowBlur: Boolean,
) {
    if (bitmap == null || bitmap.isRecycled) return
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(bleedTone),
    ) {
        val vw = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val vh = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val topInsetPx = with(density) { 42.dp.toPx() }.coerceIn(0f, vh * 0.14f)

        val bw = bitmap.width.coerceAtLeast(1)
        val bh = bitmap.height.coerceAtLeast(1)
        val cropSide = min(bw, bh)
        val cropOffset = IntOffset((bw - cropSide) / 2, 0)
        val cropSize = IntSize(cropSide, bh)
        val baseHeight = vw * bh / cropSide.toFloat()
        val zoom = ((vh * FULLSCREEN_COVER_FRACTION - topInsetPx) / baseHeight).coerceIn(1f, FULLSCREEN_MAX_ZOOM)
        val displayW = (vw * zoom).roundToInt().coerceAtLeast(1)
        val displayH = (displayW * bh / cropSide.toFloat()).roundToInt().coerceAtLeast(1)

        // Alt devam için düşük çözünürlüklü bulanık şerit: bellek dostu ve hızlı.
        var softStrip by remember(audioId, bitmap, allowBlur) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(audioId, bitmap, allowBlur) {
            softStrip = withContext(Dispatchers.Default) {
                val stripW = 96
                val stripH = 96
                val srcStrip = Bitmap.createBitmap(stripW, stripH, Bitmap.Config.ARGB_8888)
                val c = AndroidCanvas(srcStrip)
                val srcBottomY = (bh * 0.72f).toInt().coerceIn(0, (bh - 1).coerceAtLeast(0))
                val srcRect = android.graphics.Rect(cropOffset.x, srcBottomY, cropOffset.x + cropSide, bh)
                c.drawBitmap(bitmap, srcRect, android.graphics.Rect(0, 0, stripW, stripH), null)
                if (allowBlur) {
                    val pixels = IntArray(stripW * stripH)
                    fastStackBlurInPlace(srcStrip, 12, pixels, FastStackBlurBuffers(stripW, stripH, 12))
                }
                srcStrip.asImageBitmap()
            }
        }

        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
        Box(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val textTop = textBounds?.takeUnless { it.isEmpty }?.top ?: (size.height * FULLSCREEN_COVER_FRACTION)
                    val fadeTop = (textTop - size.height * FULLSCREEN_SCRIM_FADE).coerceAtLeast(0f)
                    val scrimBase = lerp(bleedTone, Color.Black, 0.55f)
                    val topFadeH = topInsetPx * 1.8f

                    val coverBottom = topInsetPx + displayH
                    onDrawBehind {
                        drawRect(bleedTone)
                        softStrip?.let { strip ->
                            val stripTop = (coverBottom - 40f).coerceAtLeast(0f)
                            drawImage(
                                image = strip,
                                dstOffset = IntOffset(0, stripTop.roundToInt()),
                                dstSize = IntSize(size.width.roundToInt(), (size.height - stripTop).roundToInt().coerceAtLeast(1)),
                                filterQuality = FilterQuality.Medium,
                            )
                        }
                        translate(left = (size.width - displayW) / 2f, top = topInsetPx) {
                            drawImage(
                                image = imageBitmap,
                                srcOffset = cropOffset,
                                srcSize = cropSize,
                                dstSize = IntSize(displayW, displayH),
                                filterQuality = FilterQuality.High,
                            )
                        }
                        // Alt dikiş yumuşatması: keskin kapak kenarını akışa eritir.
                        drawRect(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.55f to scrimBase.copy(alpha = 0.42f),
                                1.0f to scrimBase.copy(alpha = 0.90f),
                                startY = (coverBottom - size.height * 0.14f).coerceAtLeast(0f),
                                endY = coverBottom + 8.dp.toPx(),
                            ),
                        )
                        // Metin okunabilirliği için kademeli gölge perdesi.
                        drawRect(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.4f to scrimBase.copy(alpha = FULLSCREEN_SCRIM_TEXT_ALPHA * 0.45f),
                                1.0f to scrimBase.copy(alpha = FULLSCREEN_SCRIM_TEXT_ALPHA),
                                startY = fadeTop,
                                endY = textTop,
                            ),
                        )
                        drawRect(
                            Brush.verticalGradient(
                                0.0f to scrimBase.copy(alpha = FULLSCREEN_SCRIM_TEXT_ALPHA),
                                1.0f to scrimBase.copy(alpha = FULLSCREEN_SCRIM_BOTTOM_ALPHA),
                                startY = textTop,
                                endY = size.height,
                            ),
                        )
                        // Durum çubuğu üst gölge geçişi.
                        drawRect(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.56f),
                                0.55f to Color.Black.copy(alpha = 0.22f),
                                1.0f to Color.Transparent,
                                startY = 0f,
                                endY = topFadeH,
                            ),
                        )
                    }
                },
        )
    }
}

// ── Metrolist Liquid Arka Plan (AGSL RuntimeShader + CPU StackBlur Yedeği) ─────────────────

private const val LIQUID_SHADER_SOURCE = """
    uniform shader artwork;
    uniform shader previous;
    uniform float2 viewport;
    uniform float2 ratios;
    uniform float3 cosines;
    uniform float3 sines;
    uniform float crossfade;

    float2 unrotate(float2 p, float c, float s) {
        return float2(c*p.x + s*p.y, -s*p.x + c*p.y);
    }
    half4 over(half4 a, half4 b) { return a + b*(1.0-a.a); }
    half4 sampleArt(float2 uv, float old) {
        float2 p = uv*128.0 + 48.0;
        return old > 0.5 ? previous.eval(p) : artwork.eval(p);
    }
    half4 layers(float2 p, float ratio, float old, float alpha) {
        float d = max(viewport.x, viewport.y)*1.3;
        float2 pivot = float2(d*0.5);
        float2 offset = (viewport-float2(d))*0.5;
        float2 dimensions = float2(d*ratio, d);
        float2 a = (unrotate(p-offset-pivot, cosines.x, sines.x)+pivot)/dimensions;
        float2 b = (unrotate(p-offset+viewport*float2(0.95,0.7)-pivot, cosines.y, sines.y)+pivot)/dimensions;
        float2 q = unrotate(p-viewport*0.5, cosines.z, sines.z)+viewport*0.5;
        float2 c = (unrotate(q-offset+viewport*float2(0.5,-0.7)-pivot, cosines.z, sines.z)+pivot)/dimensions;
        half4 first = sampleArt(a,old)*alpha;
        half4 second = sampleArt(b,old)*alpha;
        half4 third = sampleArt(c,old)*alpha;
        return third + (second + first*(1.0-second.a))*(1.0-third.a);
    }
    half4 main(float2 p) {
        p = (p-viewport*0.5)/1.3+viewport*0.5;
        half4 color = layers(p, ratios.x, 0.0, crossfade);
        if (crossfade < 1.0) color = over(color, layers(p, ratios.y, 1.0, 1.0-crossfade));
        color = over(half4(0.0,0.0,0.0,136.0/255.0), color);
        return over(half4(13.0/255.0),color);
    }
"""

@Composable
private fun LiquidBackdropLayer(
    audioId: Long,
    bitmap: Bitmap,
    animate: Boolean,
    isLightTheme: Boolean,
) {
    var activeBitmap by remember { mutableStateOf(bitmap) }
    var previousBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val crossfadeAlpha = remember { Animatable(1f) }

    LaunchedEffect(audioId, bitmap) {
        if (bitmap !== activeBitmap) {
            previousBitmap = activeBitmap
            activeBitmap = bitmap
            crossfadeAlpha.snapTo(0f)
            crossfadeAlpha.animateTo(1f, tween(900))
            previousBitmap = null
        }
    }

    val rotationTimeMs = remember { mutableLongStateOf(0L) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = System.nanoTime()
        while (isActive) {
            delay(50)
            val now = System.nanoTime()
            val dtMs = ((now - last) / 1_000_000L).coerceIn(0L, 120L)
            last = now
            rotationTimeMs.longValue += dtMs
        }
    }

    val shaderRenderer = remember { if (Build.VERSION.SDK_INT >= 33) LiquidShaderRenderer() else null }
    val cpuCache = remember { mutableStateOf<CpuLiquidRenderer?>(null) }

    LaunchedEffect(activeBitmap, shaderRenderer) {
        if (Build.VERSION.SDK_INT >= 33) {
            shaderRenderer?.prepare(activeBitmap)
        }
    }
    LaunchedEffect(previousBitmap, shaderRenderer) {
        if (Build.VERSION.SDK_INT >= 33) {
            previousBitmap?.let { shaderRenderer?.prepare(it) }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val time = rotationTimeMs.longValue
        val alpha = crossfadeAlpha.value
        var drew = false
        if (Build.VERSION.SDK_INT >= 33 && shaderRenderer?.available == true) {
            shaderRenderer.textureVersion
            drew = shaderRenderer.draw(this, activeBitmap, previousBitmap, alpha, time)
        }
        if (!drew) {
            val w = size.width
            val h = size.height
            if (w > 0f && h > 0f) {
                val aspect = w / h
                val scaledW = if (aspect >= 1f) 112 else (112f * aspect).roundToInt().coerceAtLeast(24)
                val scaledH = if (aspect >= 1f) (112f / aspect).roundToInt().coerceAtLeast(24) else 112
                var renderer = cpuCache.value
                if (renderer == null || renderer.width != scaledW || renderer.height != scaledH) {
                    renderer = CpuLiquidRenderer(scaledW, scaledH, blurRadius = 16)
                    cpuCache.value = renderer
                }
                val rendered = renderer.render(activeBitmap, previousBitmap, alpha, time)
                val bw = (w * 1.3f).roundToInt()
                val bh = (h * 1.3f).roundToInt()
                drawImage(
                    image = rendered,
                    dstOffset = IntOffset(-(bw - w.roundToInt()) / 2, -(bh - h.roundToInt()) / 2),
                    dstSize = IntSize(bw, bh),
                    filterQuality = FilterQuality.Low,
                )
            }
        }
        if (isLightTheme) {
            drawRect(Color.White.copy(alpha = 0.56f))
        }
    }
}

@RequiresApi(33)
private class LiquidShaderRenderer {
    private val shader = runCatching { RuntimeShader(LIQUID_SHADER_SOURCE) }.getOrNull()
    var available by mutableStateOf(shader != null)
        private set
    private val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
    private val textures = linkedMapOf<Bitmap, BitmapShader>()
    private var lastTexture: BitmapShader? = null
    private var lastRatio: Float = 1f
    var textureVersion by mutableIntStateOf(0)
        private set

    suspend fun prepare(bmp: Bitmap) {
        if (!available || bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0 || bmp in textures) return
        val built = withContext(Dispatchers.Default) {
            buildLiquidTexture(bmp)
        }
        if (textures.size >= 4) textures.remove(textures.keys.first())
        textures[bmp] = built
        lastTexture = built
        lastRatio = bmp.width.toFloat() / bmp.height
        textureVersion++
    }

    fun draw(scope: DrawScope, active: Bitmap, previous: Bitmap?, alpha: Float, timeMs: Long): Boolean {
        val s = shader ?: return false
        if (!available || scope.size.width <= 0f || scope.size.height <= 0f) return false
        val tex = textures[active] ?: lastTexture ?: return false
        val ratio = if (active in textures) active.width.toFloat() / active.height else lastRatio
        val prevTex = previous?.let { textures[it] } ?: tex
        val prevRatio = if (prevTex !== tex && previous != null) previous.width.toFloat() / previous.height else ratio
        return try {
            s.setInputShader("artwork", tex)
            s.setInputShader("previous", prevTex)
            s.setFloatUniform("viewport", scope.size.width, scope.size.height)
            s.setFloatUniform("ratios", ratio, prevRatio)
            val a0 = (-2.0 * PI * (timeMs % 130_000L) / 130_000.0).toFloat()
            val a1 = (2.0 * PI * (timeMs % 90_000L) / 90_000.0).toFloat()
            val a2 = (2.0 * PI * (timeMs % 70_000L) / 70_000.0).toFloat()
            s.setFloatUniform("cosines", cos(a0), cos(a1), cos(a2))
            s.setFloatUniform("sines", sin(a0), sin(a1), sin(a2))
            s.setFloatUniform("crossfade", if (previous == null) 1f else alpha)
            paint.shader = s
            scope.drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, scope.size.width, scope.size.height, paint) }
            true
        } catch (_: Exception) {
            available = false
            false
        }
    }

    private fun buildLiquidTexture(raw: Bitmap): BitmapShader {
        val src = if (Build.VERSION.SDK_INT >= 31 && raw.config == Bitmap.Config.HARDWARE) {
            raw.copy(Bitmap.Config.ARGB_8888, false) ?: raw
        } else {
            raw
        }
        val side = 128 + 48 * 2
        val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(out)
        val p = AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(2.5f) })
        }
        c.drawBitmap(src, null, RectF(48f, 48f, 176f, 176f), p)
        val pixels = IntArray(side * side)
        fastStackBlurInPlace(out, 7, pixels, FastStackBlurBuffers(side, side, 7))
        return BitmapShader(out, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
        }
    }
}

private class CpuLiquidRenderer(
    val width: Int,
    val height: Int,
    private val blurRadius: Int,
) {
    private val bmpA = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val bmpB = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val imgA = bmpA.asImageBitmap()
    private val imgB = bmpB.asImageBitmap()
    private val canvasA = AndroidCanvas(bmpA)
    private val canvasB = AndroidCanvas(bmpB)
    private var useA = true

    private val pixels = IntArray(width * height)
    private val buffers = FastStackBlurBuffers(width, height, blurRadius)
    private val matrix = Matrix()
    private val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(2.4f) })
    }
    private val maxDim = (max(width, height) * 1.3f).roundToInt().toFloat()
    private val pivot = maxDim / 2f
    private val offsetX = -(maxDim - width) / 2f
    private val offsetY = -(maxDim - height) / 2f

    private var lastActive: Bitmap? = null
    private var lastPrev: Bitmap? = null
    private var lastAlpha = -1f
    private var lastTime = Long.MIN_VALUE
    private var lastResult: ImageBitmap? = null

    fun render(active: Bitmap, prev: Bitmap?, alpha: Float, timeMs: Long): ImageBitmap {
        lastResult?.let {
            if (active === lastActive && prev === lastPrev && alpha == lastAlpha && timeMs == lastTime) return it
        }
        lastActive = active
        lastPrev = prev
        lastAlpha = alpha
        lastTime = timeMs

        useA = !useA
        val target = if (useA) bmpA else bmpB
        val canvas = if (useA) canvasA else canvasB
        target.eraseColor(0)

        val r0 = -360f * (timeMs % 130_000L) / 130_000f
        val r1 = 360f * (timeMs % 90_000L) / 90_000f
        val r2 = 360f * (timeMs % 70_000L) / 70_000f

        if (prev != null && alpha < 1f) drawLayers(canvas, prev, 1f - alpha, r0, r1, r2)
        drawLayers(canvas, active, alpha, r0, r1, r2)
        canvas.drawColor(0x88000000.toInt())
        fastStackBlurInPlace(target, blurRadius, pixels, buffers)
        return (if (useA) imgA else imgB).also { lastResult = it }
    }

    private fun drawLayers(c: AndroidCanvas, src: Bitmap, alpha: Float, r0: Float, r1: Float, r2: Float) {
        if (alpha <= 0f || src.isRecycled || src.height <= 0) return
        paint.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        val scale = maxDim / src.height.toFloat()

        matrix.setScale(scale, scale)
        matrix.postRotate(r0, pivot, pivot)
        matrix.postTranslate(offsetX, offsetY)
        c.drawBitmap(src, matrix, paint)

        matrix.setScale(scale, scale)
        matrix.postRotate(r1, pivot, pivot)
        matrix.postTranslate(offsetX - 0.95f * width, offsetY - 0.7f * height)
        c.drawBitmap(src, matrix, paint)

        matrix.setScale(scale, scale)
        matrix.postRotate(r2, pivot, pivot)
        matrix.postTranslate(offsetX - 0.5f * width, offsetY + 0.7f * height)
        c.drawBitmap(src, matrix, paint)
    }
}

private class FastStackBlurBuffers(width: Int, height: Int, radius: Int) {
    val wh = width * height
    val r = IntArray(wh)
    val g = IntArray(wh)
    val b = IntArray(wh)
    val div = radius + radius + 1
    val divsum = ((div + 1) shr 1) * ((div + 1) shr 1)
    val temp = IntArray(256 * divsum) { it / divsum }
    val stack = IntArray(div * 3)
}

private fun fastStackBlurInPlace(bitmap: Bitmap, radius: Int, pix: IntArray, buffers: FastStackBlurBuffers) {
    if (radius < 1) return
    val w = bitmap.width
    val h = bitmap.height
    bitmap.getPixels(pix, 0, w, 0, 0, w, h)
    val wm = w - 1
    val hm = h - 1
    val div = buffers.div
    val r = buffers.r
    val g = buffers.g
    val b = buffers.b
    val temp = buffers.temp
    val stack = buffers.stack
    var yi = 0

    for (y in 0 until h) {
        val rowStart = y * w
        var rinsum = 0; var ginsum = 0; var binsum = 0
        var routsum = 0; var goutsum = 0; var boutsum = 0
        var rsum = 0; var gsum = 0; var bsum = 0
        for (i in -radius..radius) {
            val p = pix[rowStart + minOf(wm, maxOf(i, 0))]
            val si = (i + radius) * 3
            val pr = (p shr 16) and 0xff
            val pg = (p shr 8) and 0xff
            val pb = p and 0xff
            stack[si] = pr; stack[si + 1] = pg; stack[si + 2] = pb
            val rbs = radius + 1 - if (i < 0) -i else i
            rsum += pr * rbs; gsum += pg * rbs; bsum += pb * rbs
            if (i > 0) { rinsum += pr; ginsum += pg; binsum += pb }
            else { routsum += pr; goutsum += pg; boutsum += pb }
        }
        var spIdx = radius
        for (x in 0 until w) {
            r[yi] = temp[rsum]; g[yi] = temp[gsum]; b[yi] = temp[bsum]
            rsum -= routsum; gsum -= goutsum; bsum -= boutsum
            val so = ((spIdx - radius + div).let { if (it >= div) it - div else it }) * 3
            routsum -= stack[so]; goutsum -= stack[so + 1]; boutsum -= stack[so + 2]
            val p = pix[rowStart + minOf(x + radius + 1, wm)]
            val pr = (p shr 16) and 0xff; val pg = (p shr 8) and 0xff; val pb = p and 0xff
            stack[so] = pr; stack[so + 1] = pg; stack[so + 2] = pb
            rinsum += pr; ginsum += pg; binsum += pb
            rsum += rinsum; gsum += ginsum; bsum += binsum
            spIdx = if (spIdx + 1 == div) 0 else spIdx + 1
            val sp = spIdx * 3
            routsum += stack[sp]; goutsum += stack[sp + 1]; boutsum += stack[sp + 2]
            rinsum -= stack[sp]; ginsum -= stack[sp + 1]; binsum -= stack[sp + 2]
            yi++
        }
    }

    for (x in 0 until w) {
        var rinsum = 0; var ginsum = 0; var binsum = 0
        var routsum = 0; var goutsum = 0; var boutsum = 0
        var rsum = 0; var gsum = 0; var bsum = 0
        for (i in -radius..radius) {
            val idx = x + maxOf(0, i) * w
            val si = (i + radius) * 3
            val pr = r[idx]; val pg = g[idx]; val pb = b[idx]
            stack[si] = pr; stack[si + 1] = pg; stack[si + 2] = pb
            val rbs = radius + 1 - if (i < 0) -i else i
            rsum += pr * rbs; gsum += pg * rbs; bsum += pb * rbs
            if (i > 0) { rinsum += pr; ginsum += pg; binsum += pb }
            else { routsum += pr; goutsum += pg; boutsum += pb }
        }
        yi = x
        var spIdx = radius
        for (y in 0 until h) {
            pix[yi] = (0xFF shl 24) or (temp[rsum] shl 16) or (temp[gsum] shl 8) or temp[bsum]
            rsum -= routsum; gsum -= goutsum; bsum -= boutsum
            val so = ((spIdx - radius + div).let { if (it >= div) it - div else it }) * 3
            routsum -= stack[so]; goutsum -= stack[so + 1]; boutsum -= stack[so + 2]
            val p = x + minOf(y + radius + 1, hm) * w
            val pr = r[p]; val pg = g[p]; val pb = b[p]
            stack[so] = pr; stack[so + 1] = pg; stack[so + 2] = pb
            rinsum += pr; ginsum += pg; binsum += pb
            rsum += rinsum; gsum += ginsum; bsum += binsum
            spIdx = if (spIdx + 1 == div) 0 else spIdx + 1
            val sp = spIdx * 3
            routsum += stack[sp]; goutsum += stack[sp + 1]; boutsum += stack[sp + 2]
            rinsum -= stack[sp]; ginsum -= stack[sp + 1]; binsum -= stack[sp + 2]
            yi += w
        }
    }
    bitmap.setPixels(pix, 0, w, 0, 0, w, h)
}

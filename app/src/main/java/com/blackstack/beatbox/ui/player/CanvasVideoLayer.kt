package com.blackstack.beatbox.ui.player

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Matrix
import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.metadata.ResolvedCanvas
import com.blackstack.beatbox.metadata.SongCanvasRepository
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * MP4 Canvas video dosyalarını diskte önbelleğe alan tekil Media3 önbellek yöneticisi.
 */
@OptIn(UnstableApi::class)
object CanvasVideoCache {
    private const val MAX_CACHE_BYTES = 150L * 1024L * 1024L

    private var cache: SimpleCache? = null
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Synchronized
    fun getSimpleCache(context: Context): SimpleCache {
        cache?.let { return it }
        val appContext = context.applicationContext
        val dir = File(appContext.cacheDir, "canvas_media").apply { mkdirs() }
        return SimpleCache(
            dir,
            LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
            StandaloneDatabaseProvider(appContext),
        ).also { cache = it }
    }

    fun buildDataSourceFactory(
        context: Context,
        url: String,
    ): androidx.media3.datasource.DataSource.Factory {
        val appContext = context.applicationContext
        if (url.startsWith("file://", ignoreCase = true) || url.startsWith("content://", ignoreCase = true)) {
            return DefaultDataSource.Factory(appContext)
        }
        val httpFactory = OkHttpDataSource.Factory(httpClient)
            .setUserAgent(
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            )
        if (url.contains(".m3u8", ignoreCase = true)) {
            // HLS akışlarını doğrudan DefaultMediaSourceFactory / HlsMediaSource ile akıt.
            return DefaultDataSource.Factory(appContext, httpFactory)
        }
        return CacheDataSource.Factory()
            .setCache(getSimpleCache(appContext))
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    /** İleri sarma/oynatma öncesi progressive MP4 Canvas klibinin ilk 4 MB'ını diske ön-önbelleğe alır. */
    fun prefetchMp4(context: Context, url: String, maxBytes: Long = 4L * 1024L * 1024L) {
        if (!url.startsWith("https://", ignoreCase = true) || url.contains(".m3u8", ignoreCase = true)) {
            return
        }
        runCatching {
            val appContext = context.applicationContext
            val dataSource = (buildDataSourceFactory(appContext, url) as? CacheDataSource.Factory)
                ?.createDataSource()
                ?: return
            val dataSpec = DataSpec.Builder()
                .setUri(url.toUri())
                .setPosition(0L)
                .setLength(maxBytes)
                .build()
            CacheWriter(dataSource, dataSpec, null, null).cache()
        }
    }

    @Synchronized
    fun clear(context: Context) {
        val activeCache = cache
        if (activeCache != null) {
            activeCache.keys.toList().forEach { key ->
                runCatching { activeCache.removeResource(key) }
            }
        } else {
            val dir = File(context.applicationContext.cacheDir, "canvas_media")
            runCatching { dir.deleteRecursively() }
        }
    }
}

/**
 * Tam ekran oynatıcının arkasında sessiz, döngülü Spotify Canvas / hareketli kapak
 * videosunu [TextureView] + [ExoPlayer] ile çizer. Ses odağını asla ele geçirmez.
 */
@Composable
internal fun CanvasVideoLayer(
    audio: AudioFile,
    resolvedCanvas: ResolvedCanvas?,
    isPlaying: Boolean,
    visible: Boolean,
    onVideoVisibleChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCanvas = resolvedCanvas?.takeIf { visible }
    if (activeCanvas == null) {
        LaunchedEffect(audio.id, resolvedCanvas?.url, visible) {
            onVideoVisibleChanged(false)
        }
        return
    }

    CanvasPlayerSurface(
        audio = audio,
        canvas = activeCanvas,
        isPlaying = isPlaying,
        onVideoVisibleChanged = onVideoVisibleChanged,
        modifier = modifier,
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun CanvasPlayerSurface(
    audio: AudioFile,
    canvas: ResolvedCanvas,
    isPlaying: Boolean,
    onVideoVisibleChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentAudio by rememberUpdatedState(audio)
    val currentCanvasUrl by rememberUpdatedState(canvas.url)
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val callbackVisible by rememberUpdatedState(onVideoVisibleChanged)

    var lifecycleResumed by remember { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(audio.id, canvas.url) { mutableStateOf(false) }
    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }

    val lifecycleOwner = remember(context) { context.findLifecycleOwner() }
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose { }
        lifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val observer = LifecycleEventObserver { _, _ ->
            lifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exoPlayer = remember(context) {
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .setTrackTypeDisabled(C.TRACK_TYPE_METADATA, true)
                .build()
        }
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setRenderersFactory(DefaultRenderersFactory(context).setEnableDecoderFallback(true))
            .build()
            .apply {
                // Müzik oynatımıyla asla çakışmaması için ses odağı kapalı ve ses sıfır.
                setAudioAttributes(AudioAttributes.DEFAULT, false)
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                // Arka plan 24/30fps Canvas kliplerinin 90/120/144Hz ekranı 60Hz'e düşürmesini engeller.
                videoChangeFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
            }
    }

    var attachedTextureView by remember { mutableStateOf<TextureView?>(null) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                callbackVisible(true)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoWidth = videoSize.width
                videoHeight = videoSize.height
                attachedTextureView?.let { tv ->
                    applyCenterCropMatrix(tv, videoSize.width, videoSize.height)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                hasRenderedFirstFrame = false
                callbackVisible(false)
                SongCanvasRepository.markPlaybackFailed(currentAudio, currentCanvasUrl)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            callbackVisible(false)
            exoPlayer.removeListener(listener)
            attachedTextureView?.let { tv ->
                runCatching { exoPlayer.clearVideoTextureView(tv) }
            }
            exoPlayer.release()
        }
    }

    LaunchedEffect(canvas.url, context) {
        hasRenderedFirstFrame = false
        callbackVisible(false)
        val factory = DefaultMediaSourceFactory(
            CanvasVideoCache.buildDataSourceFactory(context, canvas.url),
        )
        val mediaItem = MediaItem.fromUri(parseCanvasUri(canvas.url))
        val mediaSource = factory.createMediaSource(mediaItem)
        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = currentIsPlaying && lifecycleResumed
    }

    LaunchedEffect(isPlaying, lifecycleResumed) {
        exoPlayer.playWhenReady = isPlaying && lifecycleResumed
    }

    val videoAlpha by animateFloatAsState(
        targetValue = if (hasRenderedFirstFrame) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "canvas_video_alpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .graphicsLayer { alpha = videoAlpha },
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                        (v as? TextureView)?.let { tv ->
                            applyCenterCropMatrix(tv, videoWidth, videoHeight)
                        }
                    }
                    attachedTextureView = this
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { tv ->
                if (attachedTextureView !== tv) {
                    attachedTextureView = tv
                    exoPlayer.setVideoTextureView(tv)
                }
                applyCenterCropMatrix(tv, videoWidth, videoHeight)
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Beyaz kontrollerin ve metinlerin okunaklı kalması için üst/alt koyu degrade perde.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.56f),
                        0.28f to Color.Black.copy(alpha = 0.24f),
                        0.60f to Color.Black.copy(alpha = 0.42f),
                        1.00f to Color.Black.copy(alpha = 0.84f),
                    ),
                ),
        )
    }
}

private fun parseCanvasUri(url: String): Uri =
    if (url.startsWith("/")) Uri.fromFile(File(url)) else url.toUri()

internal fun applyCenterCropMatrix(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int,
) {
    val viewW = textureView.width.toFloat()
    val viewH = textureView.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val viewRatio = viewW / viewH
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
    }
    textureView.setTransform(matrix)
}

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}

/*
 * BeatBox
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır:
 * PlayerScreen.kt, PlayerLayout.kt
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 */
package com.blackstack.beatbox.ui.player

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import com.blackstack.beatbox.ui.dialogs.AudioTrimmerSheet
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.MainActivity
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.auth.findActivity
import com.blackstack.beatbox.lyrics.LyricsDatabase
import com.blackstack.beatbox.lyrics.LyricsAnimationStyle
import com.blackstack.beatbox.lyrics.LyricsPreferences
import com.blackstack.beatbox.lyrics.LyricsTextAlignment
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import com.blackstack.beatbox.lyrics.LyricsProvider
import com.blackstack.beatbox.lyrics.LyricsState
import com.blackstack.beatbox.lyrics.LyricsViewModel
import com.blackstack.beatbox.ui.components.AlbumArtImage
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.components.formatTime
import com.blackstack.beatbox.ui.components.nextSongInQueue
import com.blackstack.beatbox.ui.components.pressSpring
import com.blackstack.beatbox.ui.components.previousSongInQueue
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.lyrics.LyricsScreen
import com.blackstack.beatbox.ui.lyrics.LyricsShareCardSheet
import com.blackstack.beatbox.ui.lyrics.ShareCardLine
import com.blackstack.beatbox.ui.lyrics.findLyricsLineIndex
import com.blackstack.beatbox.ui.lyrics.shiftLyrics
import com.blackstack.beatbox.listentogether.ListenTogetherManager
import com.blackstack.beatbox.metadata.CanvasSourceKind
import com.blackstack.beatbox.metadata.SongCanvasRepository
import androidx.compose.foundation.layout.displayCutoutPadding
import com.blackstack.beatbox.ui.settings.PlayerStyleSettingsScreen
import com.blackstack.beatbox.ui.settings.playerBackgroundLabel
import com.blackstack.beatbox.ui.settings.playerTypeLabel
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Metrolist (`MetrolistGroup/Metrolist`) tam ekran oynatıcı yapısı:
 * - Tüm 5 arka plan stili (`Blurred Artwork`, `Solid`, `Gradient`, `Animated Gradient`, `Liquid`)
 * - 2 kapak modu (`Compact` yuvarlak / Plak modu veya `Full screen bleed`)
 * - 3 oynatıcı türü (`Modern`, `Vintage`, `Classic`) ve `Actions at bottom` / `Monochrome controls`
 * - 5 ilerleme çubuğu stili (`Wavy`, `Squiggly`, `Slim`, `Waveform`, `Default`)
 * - Oynatıcı içinde canlı satır içi senkronize söz görünümü + tam ekran `LyricsScreen` büyütme
 * - Kapak üzerinde komşu önizlemeli yatay kaydırma, çift dokunuşla ±sarma ve alt sıra tutamacı
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FullScreenPlayer(
    player: MainActivity,
    a: AudioFile,
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    animDir: Int,
    strings: Strings,
    isFav: Boolean,
    onToggleFav: () -> Unit,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onAdd: () -> Unit,
    currentPlaylist: List<AudioFile> = emptyList(),
    onSelectFromQueue: ((AudioFile) -> Unit)? = null,
    onQueueChange: ((List<AudioFile>) -> Unit)? = null,
    onOpenEQ: (() -> Unit)? = null,
    onOpenSleepTimer: (() -> Unit)? = null,
    onOpenListenTogether: (() -> Unit)? = null,
    visualizerState: VisualizerState,
    heroSourceBounds: Rect? = null,
) {
    val context = LocalContext.current
    val styleConfig = rememberPlayerStyleConfig(player.prefs)
    val resolvedArtwork = rememberResolvedArtwork(a)

    var pos by remember { mutableFloatStateOf(0f) }
    var drag by remember { mutableStateOf(false) }
    var currentSpeed by remember { mutableFloatStateOf(player.prefs.getFloat("playback_speed", 1.0f)) }

    var inlineLyricsVisible by remember { mutableStateOf(false) }
    var showFullscreenLyrics by remember { mutableStateOf(false) }
    var showLyricsOptionsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showPlayerStyleSettings by remember { mutableStateOf(false) }
    var showSongInfoDialog by remember { mutableStateOf(false) }
    var showShareCard by remember { mutableStateOf(false) }
    var showSongCard by remember { mutableStateOf(false) }
    var showTrimmerSheet by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTagEditDialog by remember { mutableStateOf(false) }
    var showCarMode by remember { mutableStateOf(false) }

    var loopStartMs by remember(a.id) { mutableStateOf<Long?>(null) }
    var loopEndMs by remember(a.id) { mutableStateOf<Long?>(null) }
    var lyricsStartFullscreen by remember { mutableStateOf(false) }

    val navHaptic = rememberNavigationHaptic()
    LaunchedEffect(
        showFullscreenLyrics,
        showQueueSheet,
        showToolsSheet,
        showPlayerStyleSettings,
        showSongInfoDialog,
        showShareCard,
        showSongCard,
        showTrimmerSheet,
        showSpeedDialog,
    ) {
        if (showFullscreenLyrics || showQueueSheet || showToolsSheet || showPlayerStyleSettings ||
            showSongInfoDialog || showShareCard || showSongCard || showSpeedDialog
        ) {
            navHaptic()
        }
    }

    var isCanvasVideoVisible by remember(a.id) { mutableStateOf(false) }
    val backdropIsDark = isCanvasVideoVisible || isPlayerBackdropDark(
        style = styleConfig.backgroundStyle,
        thumbnailStyle = styleConfig.thumbnailStyle,
        lyricsVisible = inlineLyricsVisible,
        hasArtwork = resolvedArtwork.bitmap != null,
    )
    val palette = resolvePlayerControlPalette(
        monochrome = styleConfig.monochromeControls,
        backdropIsDark = backdropIsDark,
        colorScheme = MaterialTheme.colorScheme,
    )

    // Ekran uyanık tutma + sürükleyici sistem çubuğu yönetimi + durum çubuğu ikon kontrastı.
    val view = LocalView.current
    val activity = context.findActivity()
    val appIsDark = isSystemInDarkTheme()
    val lyricsVisibleNow = inlineLyricsVisible || showFullscreenLyrics
    DisposableEffect(styleConfig.keepScreenOnMode, isPlaying, lyricsVisibleNow) {
        view.keepScreenOn = styleConfig.keepScreenOnMode.keepsAwake(isPlaying, lyricsVisibleNow)
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(styleConfig.immersivePlayer, backdropIsDark) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = !backdropIsDark
        controller?.isAppearanceLightNavigationBars = !backdropIsDark
        if (styleConfig.immersivePlayer) {
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            controller?.isAppearanceLightStatusBars = !appIsDark
            controller?.isAppearanceLightNavigationBars = !appIsDark
        }
    }

    // Hero morph (mini oynatıcı kapağından tam ekrana yumuşak geçiş).
    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val scope = rememberCoroutineScope()

    val canvasCacheKey = remember(a.uri) { SongCanvasRepository.cacheKey(a) }
    val canvasPrefsAllowed = styleConfig.canvasEnabled && !performanceMode && !reducedMotion
    val canvasHidden = SongCanvasRepository.hiddenFlags[canvasCacheKey] ?: SongCanvasRepository.isHidden(context, a)
    val reactiveCanvas = SongCanvasRepository.activeCanvases[canvasCacheKey]
    var fetchedCanvas by remember(a.id) { mutableStateOf(reactiveCanvas) }
    val hasLocalCanvasClip = (reactiveCanvas?.isLocal == true) || remember(canvasCacheKey, reactiveCanvas) {
        SongCanvasRepository.hasLocalClip(context, a)
    }
    LaunchedEffect(
        canvasCacheKey,
        canvasPrefsAllowed,
        styleConfig.canvasOnlineEnabled,
        styleConfig.canvasDisableOnMobileData,
        canvasHidden,
    ) {
        if (!canvasPrefsAllowed || canvasHidden) {
            fetchedCanvas = null
            return@LaunchedEffect
        }
        fetchedCanvas = SongCanvasRepository.resolveForTrack(
            context = context,
            audio = a,
            allowOnline = styleConfig.canvasOnlineEnabled,
            disableOnMobileData = styleConfig.canvasDisableOnMobileData,
        )
    }
    val activeCanvas = if (canvasPrefsAllowed && !canvasHidden) {
        reactiveCanvas ?: fetchedCanvas
    } else {
        null
    }
    val pickCanvasVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { pickedUri ->
        if (pickedUri != null) {
            scope.launch {
                val saved = SongCanvasRepository.assignLocalClip(context, a, pickedUri)
                if (saved) {
                    PlayerStylePreferences.update(player.prefs) { it.copy(canvasEnabled = true) }
                }
                Toast.makeText(
                    context,
                    strings.get(if (saved) "canvas_clip_saved" else "canvas_clip_error"),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val validSource = heroSourceBounds?.takeIf {
        it.width > 1f && it.height > 1f && styleConfig.thumbnailStyle == PlayerThumbnailStyle.COMPACT
    }
    val morph = remember { Animatable(if (validSource == null) 1f else 0f) }
    var artBounds by remember { mutableStateOf<Rect?>(null) }
    var textBounds by remember { mutableStateOf<Rect?>(null) }
    var closeStarted by remember { mutableStateOf(false) }

    LaunchedEffect(artBounds) {
        val target = artBounds
        if (validSource != null && target != null && morph.value < 1f && !closeStarted) {
            if (reducedMotion) {
                morph.snapTo(1f)
            } else {
                morph.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = if (performanceMode) 240 else BeatBoxMotion.Cinematic,
                        easing = BeatBoxMotion.ExpressiveEasing,
                    ),
                )
            }
        }
    }

    val closePlayer: () -> Unit = {
        when {
            showPlayerStyleSettings -> showPlayerStyleSettings = false
            showFullscreenLyrics -> showFullscreenLyrics = false
            !closeStarted -> {
                closeStarted = true
                if (validSource != null && !reducedMotion && morph.value > 0.98f) {
                    scope.launch {
                        try {
                            morph.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = if (performanceMode) 180 else 280,
                                    easing = FastOutLinearInEasing,
                                ),
                            )
                        } finally {
                            onCollapse()
                        }
                    }
                } else {
                    onCollapse()
                }
            }
        }
    }

    BackHandler { closePlayer() }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
    }
    var currentVolume by remember(audioManager) {
        mutableIntStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0)
    }
    DisposableEffect(context, audioManager, showToolsSheet) {
        if (!showToolsSheet || audioManager == null) {
            onDispose { }
        } else {
            currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                }
            }
            runCatching {
                context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
            }
            onDispose {
                runCatching { context.contentResolver.unregisterContentObserver(observer) }
            }
        }
    }

    val lyricsViewModel: LyricsViewModel = viewModel(
        key = "lyrics_viewmodel_${strings.lang.code}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return (try {
                    val ctx = player.applicationContext
                    val database = LyricsDatabase.getDatabase(ctx)
                    val provider = LyricsProvider(
                        context = ctx,
                        lyricsCache = database.lyricsCacheDao(),
                        strings = strings,
                    )
                    LyricsViewModel(provider, strings)
                } catch (e: Exception) {
                    android.util.Log.e("FullScreenPlayer", "Error creating LyricsViewModel", e)
                    LyricsViewModel(null, strings)
                }) as T
            }
        },
    )

    val lyricsPrefsStore = remember(context) {
        context.getSharedPreferences(LyricsPreferences.PREFS_NAME, Context.MODE_PRIVATE)
    }
    var lyricsUserPrefs by remember { mutableStateOf(LyricsPreferences.load(lyricsPrefsStore)) }
    val lyricsOffsetMs = remember(a.id, showFullscreenLyrics, inlineLyricsVisible, showLyricsOptionsSheet, lyricsUserPrefs.globalSyncOffsetMs) {
        LyricsPreferences.loadSyncOffset(lyricsPrefsStore, a.id) + lyricsUserPrefs.globalSyncOffsetMs
    }
    LaunchedEffect(showFullscreenLyrics, showLyricsOptionsSheet) {
        lyricsUserPrefs = LyricsPreferences.load(lyricsPrefsStore)
    }

    LaunchedEffect(isPlaying, performanceMode, a.id) {
        while (isPlaying) {
            if (!drag) {
                val nowMs = player.getCurrentPosition().toLong()
                val startMs = loopStartMs
                val endMs = loopEndMs
                if (startMs != null && endMs != null && endMs > startMs + 500L && nowMs >= endMs) {
                    player.seekTo(startMs.toInt())
                    pos = startMs.toFloat()
                } else {
                    pos = nowMs.toFloat()
                }
                if (inlineLyricsVisible || styleConfig.showLyricsOnPlayer) {
                    lyricsViewModel.updatePlaybackPosition(pos.toLong())
                }
            }
            delay(if (performanceMode) 280 else 32)
        }
    }

    LaunchedEffect(a.id) {
        pos = player.getCurrentPosition().toFloat()
        currentVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVolume
        lyricsViewModel.loadLyrics(a)
    }

    LaunchedEffect(showShareCard) {
        if (showShareCard) lyricsViewModel.loadLyrics(a)
    }

    LaunchedEffect(showFullscreenLyrics) {
        if (showFullscreenLyrics) {
            player.musicService?.setLyricsPositionCallback { p -> lyricsViewModel.updatePlaybackPosition(p) }
        } else {
            player.musicService?.removeLyricsPositionCallback()
        }
    }
    DisposableEffect(Unit) { onDispose { player.musicService?.removeLyricsPositionCallback() } }

    val lyricsState by lyricsViewModel.lyricsState.collectAsState()
    val rawLyrics = (lyricsState as? LyricsState.Success)?.lyrics
    val shiftedLyrics = remember(rawLyrics, lyricsOffsetMs) {
        rawLyrics?.let { shiftLyrics(it, lyricsOffsetMs) }
    }
    val hasTimedLyrics = remember(shiftedLyrics) {
        shiftedLyrics?.lines?.let { lines -> lines.size > 1 && lines.any { it.timestampMs > 0L } } == true
    }
    val activeLyricIndex by remember(shiftedLyrics) {
        derivedStateOf {
            val lines = shiftedLyrics?.lines.orEmpty()
            if (lines.isEmpty()) 0 else findLyricsLineIndex(lines, pos.toLong())
        }
    }
    val activeLyricLine = if (hasTimedLyrics) {
        shiftedLyrics?.lines?.getOrNull(activeLyricIndex)?.text
    } else {
        null
    }

    // Komşu şarkılar (kapak kaydırma önizlemesi için).
    val neighborQueue = remember(currentPlaylist) { currentPlaylist }
    val prevNeighbor = remember(neighborQueue, a.id, isShuffle) {
        if (neighborQueue.size > 1 && !isShuffle) previousSongInQueue(neighborQueue, a.id, false) else null
    }
    val nextNeighbor = remember(neighborQueue, a.id, isShuffle) {
        if (neighborQueue.size > 1 && !isShuffle) nextSongInQueue(neighborQueue, a.id, false) else null
    }

    val shareSong: () -> Unit = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${a.title} - ${a.artist}")
            putExtra(
                Intent.EXTRA_TEXT,
                "${strings.get("share_message")}\n\"${a.title}\" - ${a.artist}\n\n#Neuro #Music",
            )
        }
        context.startActivity(Intent.createChooser(shareIntent, strings.get("share_song")))
    }

    val sleepBadgeLabel = remember(
        player.isSleepTimerRunning,
        player.sleepAfterCurrentSong,
        player.sleepTimerMinutes,
        player.sleepTimerSeconds,
    ) {
        when {
            player.isSleepTimerRunning -> String.format(
                Locale.ROOT,
                "%02d:%02d",
                player.sleepTimerMinutes,
                player.sleepTimerSeconds,
            )
            player.sleepAfterCurrentSong -> strings.get("sleep_after_song_short")
            else -> null
        }
    }
    val sleepActive = player.isSleepTimerRunning || player.sleepAfterCurrentSong

    val onSeekBy: (Long) -> Unit = { deltaMs ->
        val dur = a.duration.coerceAtLeast(1L)
        val target = (pos.toLong() + deltaMs).coerceIn(0L, dur)
        pos = target.toFloat()
        player.seekTo(target.toInt())
    }

    val topHeader: @Composable (Modifier) -> Unit = { headerMod ->
        Box(
            modifier = headerMod
                .fillMaxWidth()
                .height(48.dp)
                .chromeEntrance(1),
        ) {
            if (styleConfig.showCollapseButton) {
                PlayerScaleIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = strings.get("collapse"),
                    onClick = closePlayer,
                    iconSize = 24.dp,
                    size = 38.dp,
                    tint = palette.inactiveContentColor,
                    containerColor = palette.inactiveContainerColor,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 88.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = strings.get("now_playing_badge"),
                    color = palette.textColor.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    maxLines = 1,
                )
                LiveBpmBadge(
                    visualizerState = visualizerState,
                    isPlaying = isPlaying,
                    color = palette.accentContentColor.copy(alpha = 0.90f),
                )
            }
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onOpenEQ != null) {
                    PlayerScaleIconButton(
                        icon = Icons.Rounded.Equalizer,
                        contentDescription = strings.get("equalizer"),
                        onClick = onOpenEQ,
                        size = 38.dp,
                        iconSize = 20.dp,
                        tint = palette.inactiveContentColor,
                        containerColor = palette.inactiveContainerColor,
                    )
                }
                PlayerScaleIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = strings.get("tools_title"),
                    onClick = { showToolsSheet = true },
                    size = 38.dp,
                    iconSize = 20.dp,
                    tint = palette.inactiveContentColor,
                    containerColor = palette.inactiveContainerColor,
                )
            }
        }
    }

    val centerStage: @Composable (Modifier) -> Unit = { stageMod ->
        AnimatedContent(
            targetState = inlineLyricsVisible,
            transitionSpec = {
                fadeIn(tween(340, delayMillis = 60)) togetherWith fadeOut(tween(260))
            },
            label = "player_center_lyrics_toggle",
            modifier = stageMod,
        ) { showInlineLyrics ->
            if (showInlineLyrics) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when (val state = lyricsState) {
                        is LyricsState.Success -> {
                            val lines = shiftedLyrics?.lines.orEmpty()
                            if (lines.isEmpty()) {
                                InlineLyricsEmpty(
                                    message = strings.get("no_lyrics_found"),
                                    strings = strings,
                                    textColor = palette.textColor,
                                    onRetry = { lyricsViewModel.retry(a) },
                                    onOpenFullscreen = {
                                        lyricsStartFullscreen = false
                                        showFullscreenLyrics = true
                                    },
                                )
                            } else {
                                MetrolistLyrics(
                                    lines = lines,
                                    activeIndex = activeLyricIndex,
                                    positionProvider = { pos.toLong() },
                                    strings = strings,
                                    onSeek = { ms ->
                                        pos = ms.toFloat()
                                        player.seekTo(ms.toInt())
                                    },
                                    onLongPress = { _, _ -> showLyricsOptionsSheet = true },
                                    modifier = Modifier.fillMaxSize(),
                                    textSizeSp = lyricsUserPrefs.textSizeSp.coerceAtMost(30f),
                                    lineSpacing = lyricsUserPrefs.lineSpacing,
                                    progressiveBlur = lyricsUserPrefs.progressiveBlur,
                                    showTranslation = lyricsUserPrefs.showTranslation,
                                    showRomanization = lyricsUserPrefs.showRomanization,
                                    glowEnabled = lyricsUserPrefs.glowEnabled,
                                    clickToSeek = lyricsUserPrefs.clickToSeek,
                                    scrollSpeed = lyricsUserPrefs.scrollSpeed,
                                    synced = hasTimedLyrics,
                                    isPlaying = isPlaying,
                                    playbackSpeed = currentSpeed,
                                    animationStyle = lyricsUserPrefs.animationStyle,
                                    textAlignment = lyricsUserPrefs.textAlignment,
                                    respectAgentPositioning = lyricsUserPrefs.respectAgentPositioning,
                                    alwaysShowBackgroundLines = lyricsUserPrefs.alwaysShowBackgroundLines,
                                    neutralColor = lyricsUserPrefs.neutralColor,
                                    autoScrollDefault = lyricsUserPrefs.autoScrollEnabled,
                                    romanizeAsMain = lyricsUserPrefs.romanizeAsMain,
                                    providerName = shiftedLyrics?.metadata?.source,
                                    songwriters = shiftedLyrics?.metadata?.songwriters.orEmpty(),
                                    agents = shiftedLyrics?.metadata?.agents.orEmpty(),
                                    onTextSizeChange = { updated ->
                                        LyricsPreferences.saveTextSize(lyricsPrefsStore, updated)
                                        lyricsUserPrefs = lyricsUserPrefs.copy(textSizeSp = updated)
                                    },
                                )
                            }
                        }

                        is LyricsState.Error -> {
                            InlineLyricsEmpty(
                                message = state.message,
                                strings = strings,
                                textColor = palette.textColor,
                                onRetry = { lyricsViewModel.retry(a) },
                                onOpenFullscreen = {
                                    lyricsStartFullscreen = false
                                    showFullscreenLyrics = true
                                },
                            )
                        }

                        LyricsState.Loading, LyricsState.Idle -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    color = palette.accentContentColor,
                                    strokeWidth = 2.5.dp,
                                )
                                Text(
                                    text = strings.get("loading_lyrics"),
                                    color = palette.subTextColor,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            } else {
                MetrolistArtworkStage(
                    audio = a,
                    prevAudio = prevNeighbor,
                    nextAudio = nextNeighbor,
                    isPlaying = isPlaying,
                    styleConfig = styleConfig,
                    beatPulseProvider = { visualizerState.beatPulse },
                    morphAlphaProvider = { morph.value },
                    activeLyricLine = activeLyricLine,
                    strings = strings,
                    onPrev = onPrev,
                    onNext = onNext,
                    onCollapse = closePlayer,
                    onSeekBy = onSeekBy,
                    onOpenLyrics = { inlineLyricsVisible = true },
                    onArtBoundsChange = { rect -> artBounds = rect },
                )
            }
        }
    }

    val titleAndActionRow: @Composable () -> Unit = {
        val showSmallArtBesideTitle = inlineLyricsVisible
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { textBounds = it.let { coords ->
                    val rootPos = coords.localToRoot(Offset.Zero)
                    Rect(rootPos.x, rootPos.y, rootPos.x + coords.size.width, rootPos.y + coords.size.height)
                } }
                .chromeEntrance(2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = showSmallArtBesideTitle,
                    enter = expandHorizontally(tween(240)) + fadeIn(tween(200)),
                    exit = shrinkHorizontally(tween(200)) + fadeOut(tween(150)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AlbumArtImage(
                            a = a,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { inlineLyricsVisible = false },
                            isHQ = true,
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = a.title,
                        color = palette.textColor,
                        style = if (showSmallArtBesideTitle) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2500),
                    )
                    Text(
                        text = a.artist.takeIf { it.isNotBlank() && it != "<unknown>" }
                            ?: strings.get("unknown_artist"),
                        color = palette.subTextColor,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 3000),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            MetrolistActionRow(
                playerType = styleConfig.playerType,
                isLyricsVisible = inlineLyricsVisible,
                isFav = isFav,
                palette = palette,
                strings = strings,
                onToggleFav = onToggleFav,
                onShare = shareSong,
                onExpandLyrics = {
                    lyricsStartFullscreen = true
                    showFullscreenLyrics = true
                },
                onShowLyricsOptions = { showLyricsOptionsSheet = true },
                onShowTools = { showToolsSheet = true },
            )
        }
    }

    val seekAndBadgesSection: @Composable (ColumnScope.() -> Unit) = {
        MetrolistSeekSection(
            positionProvider = { pos },
            durationMs = a.duration,
            audioKey = a.id,
            isPlaying = isPlaying,
            visualizerState = visualizerState,
            sliderStyle = styleConfig.sliderStyle,
            trackThicknessDp = styleConfig.sliderThicknessDp,
            accentColor = palette.activeContainerColor,
            textColor = palette.textColor,
            contentDescription = strings.get("seek_position"),
            audioUri = a.uri,
            loopStartFraction = loopStartMs?.let { (it / trackDurationOf(a.duration)).coerceIn(0f, 1f) },
            loopEndFraction = loopEndMs?.let { (it / trackDurationOf(a.duration)).coerceIn(0f, 1f) },
            onScrubStart = { drag = true },
            onScrub = { fraction -> pos = fraction * trackDurationOf(a.duration) },
            onScrubFinished = { fraction ->
                val target = (fraction * trackDurationOf(a.duration)).toInt()
                pos = target.toFloat()
                player.seekTo(target)
                drag = false
            },
            modifier = Modifier.chromeEntrance(3),
        )

        if (loopStartMs != null || sleepActive) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (loopStartMs != null) {
                    val startText = formatTime(loopStartMs ?: 0L)
                    val endText = loopEndMs?.let(::formatTime) ?: "…"
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.inactiveContainerColor)
                            .clickable {
                                loopStartMs = null
                                loopEndMs = null
                            }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Repeat, contentDescription = null, tint = palette.accentContentColor, modifier = Modifier.size(14.dp))
                        Text("A $startText → B $endText", color = palette.textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.Rounded.Close, contentDescription = strings.get("ab_loop_clear"), tint = palette.subTextColor, modifier = Modifier.size(13.dp))
                    }
                }
                if (sleepActive && sleepBadgeLabel != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.inactiveContainerColor)
                            .clickable { onOpenSleepTimer?.invoke() }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Nightlight, contentDescription = strings.get("sleep_timer"), tint = palette.accentContentColor, modifier = Modifier.size(13.dp))
                        Text(sleepBadgeLabel, color = palette.textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // Tam ekran katmanı alttaki ekrana dokunuşları geçirmemeli.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) { },
    ) {
        MetrolistPlayerBackdrop(
            audio = a,
            resolvedArtwork = resolvedArtwork,
            backgroundStyle = styleConfig.backgroundStyle,
            thumbnailStyle = styleConfig.thumbnailStyle,
            isPlaying = isPlaying,
            isLyricsVisible = inlineLyricsVisible,
            textBounds = textBounds,
            beatPulseProvider = { visualizerState.beatPulse },
            edgeAuraEnabled = styleConfig.ambientEdgeAura,
            canvasLayer = {
                CanvasVideoLayer(
                    audio = a,
                    resolvedCanvas = activeCanvas,
                    isPlaying = isPlaying,
                    visible = !inlineLyricsVisible && !showFullscreenLyrics && canvasPrefsAllowed && !canvasHidden,
                    onVideoVisibleChanged = { visibleNow -> isCanvasVideoVisible = visibleNow },
                )
            },
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding(),
        ) {
            val isLandscapeTwoPane = maxWidth >= 500.dp && maxWidth > maxHeight
            val compactHeight = maxHeight < 660.dp
            val shortLandscape = maxHeight < 440.dp

            if (isLandscapeTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(0.46f).fillMaxHeight()) {
                        MetrolistArtworkStage(
                            audio = a,
                            prevAudio = prevNeighbor,
                            nextAudio = nextNeighbor,
                            isPlaying = isPlaying,
                            styleConfig = styleConfig,
                            beatPulseProvider = { visualizerState.beatPulse },
                            morphAlphaProvider = { morph.value },
                            activeLyricLine = activeLyricLine,
                            strings = strings,
                            onPrev = onPrev,
                            onNext = onNext,
                            onCollapse = closePlayer,
                            onSeekBy = onSeekBy,
                            onOpenLyrics = { inlineLyricsVisible = true },
                            onArtBoundsChange = { artBounds = it },
                        )
                        if (styleConfig.showCollapseButton && !styleConfig.actionsAtBottom) {
                            PlayerScaleIconButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = strings.get("collapse"),
                                onClick = closePlayer,
                                size = 38.dp,
                                tint = palette.inactiveContentColor,
                                containerColor = palette.inactiveContainerColor,
                                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(0.54f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (!styleConfig.actionsAtBottom || styleConfig.playerType == PlayerType.CLASSIC) {
                            topHeader(Modifier)
                        }
                        if (inlineLyricsVisible) {
                            centerStage(Modifier.weight(1f).fillMaxWidth())
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            titleAndActionRow()
                            Spacer(Modifier.height(if (shortLandscape) 4.dp else 8.dp))
                            seekAndBadgesSection()
                            Spacer(Modifier.height(if (shortLandscape) 4.dp else 10.dp))
                            MetrolistPrimaryControls(
                                playerType = styleConfig.playerType,
                                isPlaying = isPlaying,
                                isShuffle = isShuffle,
                                repeatMode = repeatMode,
                                isFav = isFav,
                                useRoundedRectPlayButton = styleConfig.useRoundedRectPlayButton,
                                palette = palette,
                                strings = strings,
                                onPrev = onPrev,
                                onPlayPause = onPlayPause,
                                onNext = onNext,
                                onRepeat = onRepeat,
                                onToggleFav = onToggleFav,
                                compactHeight = true,
                                modifier = Modifier.chromeEntrance(4),
                            )
                            Spacer(Modifier.height(if (shortLandscape) 2.dp else 6.dp))
                            MetrolistBottomControls(
                                playerType = styleConfig.playerType,
                                isShuffle = isShuffle,
                                repeatMode = repeatMode,
                                isLyricsVisible = inlineLyricsVisible,
                                sleepTimerLabel = sleepBadgeLabel,
                                isSleepTimerActive = sleepActive,
                                showCollapseButton = styleConfig.showCollapseButton,
                                actionsAtBottom = styleConfig.actionsAtBottom,
                                palette = palette,
                                strings = strings,
                                onCollapse = closePlayer,
                                onOpenQueue = { showQueueSheet = true },
                                onSleepTimer = { onOpenSleepTimer?.invoke() ?: run { showToolsSheet = true } },
                                onShuffle = onShuffle,
                                onToggleLyrics = { inlineLyricsVisible = !inlineLyricsVisible },
                                onRepeat = onRepeat,
                                onMore = { showToolsSheet = true },
                                modifier = Modifier.chromeEntrance(5),
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                ) {
                    if (!styleConfig.actionsAtBottom || styleConfig.playerType == PlayerType.CLASSIC) {
                        Spacer(Modifier.height(4.dp))
                        topHeader(Modifier)
                    } else {
                        Spacer(Modifier.height(10.dp))
                    }

                    centerStage(Modifier.weight(1f).fillMaxWidth())

                    Spacer(Modifier.height(if (compactHeight) 6.dp else 12.dp))
                    titleAndActionRow()
                    Spacer(Modifier.height(if (compactHeight) 6.dp else 10.dp))
                    seekAndBadgesSection()
                    Spacer(Modifier.height(if (compactHeight) 8.dp else 12.dp))

                    MetrolistPrimaryControls(
                        playerType = styleConfig.playerType,
                        isPlaying = isPlaying,
                        isShuffle = isShuffle,
                        repeatMode = repeatMode,
                        isFav = isFav,
                        useRoundedRectPlayButton = styleConfig.useRoundedRectPlayButton,
                        palette = palette,
                        strings = strings,
                        onPrev = onPrev,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onRepeat = onRepeat,
                        onToggleFav = onToggleFav,
                        compactHeight = compactHeight,
                        modifier = Modifier.chromeEntrance(4),
                    )

                    Spacer(Modifier.height(if (compactHeight) 4.dp else 10.dp))

                    MetrolistBottomControls(
                        playerType = styleConfig.playerType,
                        isShuffle = isShuffle,
                        repeatMode = repeatMode,
                        isLyricsVisible = inlineLyricsVisible,
                        sleepTimerLabel = sleepBadgeLabel,
                        isSleepTimerActive = sleepActive,
                        showCollapseButton = styleConfig.showCollapseButton,
                        actionsAtBottom = styleConfig.actionsAtBottom,
                        palette = palette,
                        strings = strings,
                        onCollapse = closePlayer,
                        onOpenQueue = { showQueueSheet = true },
                        onSleepTimer = { onOpenSleepTimer?.invoke() ?: run { showToolsSheet = true } },
                        onShuffle = onShuffle,
                        onToggleLyrics = { inlineLyricsVisible = !inlineLyricsVisible },
                        onRepeat = onRepeat,
                        onMore = { showToolsSheet = true },
                        modifier = Modifier.chromeEntrance(5),
                    )
                }
            }
        }

        // Hero morph katmanı (mini oynatıcıdan kapak büyürken).
        HeroMorphOverlay(
            progress = { morph.value },
            source = validSource,
            target = artBounds,
            audio = a,
        )

        // Tam ekran söz deneyimi (karaoke, vurarak eşitleme, .lrc dışa aktarma, kart oluşturma).
        AnimatedVisibility(
            visible = showFullscreenLyrics,
            enter = slideInVertically(animationSpec = tween(350, easing = FastOutSlowInEasing)) { it } +
                fadeIn(animationSpec = tween(280)),
            exit = slideOutVertically(animationSpec = tween(250, easing = FastOutLinearInEasing)) { it } +
                fadeOut(animationSpec = tween(200)),
            modifier = Modifier.fillMaxSize(),
        ) {
            LyricsScreen(
                audio = a,
                currentPositionMs = pos.toLong(),
                isPlaying = isPlaying,
                viewModel = lyricsViewModel,
                strings = strings,
                onSeekTo = { ms ->
                    pos = ms.toFloat()
                    player.seekTo(ms.toInt())
                },
                onDismiss = { showFullscreenLyrics = false },
                durationMs = a.duration,
                initialFullScreen = lyricsStartFullscreen,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrev = onPrev,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                onShuffle = onShuffle,
                onRepeat = onRepeat,
                visualizerState = visualizerState,
                onOpenQueue = { showQueueSheet = true },
                onOpenSleepTimer = onOpenSleepTimer,
            )
        }

        // Canlı oynatıcı stili ayar alt ekranı (doğrudan oynatıcı içinden düzenleme).
        AnimatedVisibility(
            visible = showPlayerStyleSettings,
            enter = slideInHorizontally(tween(300, easing = BeatBoxMotion.ExpressiveEasing)) { it / 2 } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(220, easing = BeatBoxMotion.StandardEasing)) { it / 2 } + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            var tempoVizEnabled by remember {
                mutableStateOf(player.prefs.getBoolean("tempo_visualization", true))
            }
            PlayerStyleSettingsScreen(
                strings = strings,
                prefs = player.prefs,
                ctx = context,
                tempoViz = tempoVizEnabled,
                onTempoVizChange = { enabled ->
                    tempoVizEnabled = enabled
                    player.prefs.edit().putBoolean("tempo_visualization", enabled).apply()
                },
                micLauncher = null,
                librarySongs = currentPlaylist,
                onBack = { showPlayerStyleSettings = false },
            )
        }

        if (showLyricsOptionsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showLyricsOptionsSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                dragHandle = {
                    BottomSheetDefaults.DragHandle(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                    )
                },
            ) {
                val scheme = MaterialTheme.colorScheme
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.get("lyrics_options"),
                        color = scheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surfaceContainer,
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Column {
                            ToolActionRow(
                                icon = Icons.Rounded.Fullscreen,
                                title = strings.get("lyrics_fullscreen"),
                                iconTint = com.blackstack.beatbox.ui.settings.SettingsAccents.violet(),
                                onClick = {
                                    showLyricsOptionsSheet = false
                                    lyricsStartFullscreen = false
                                    showFullscreenLyrics = true
                                },
                            )
                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                            ToolActionRow(
                                icon = Icons.Rounded.Refresh,
                                title = strings.get("lyrics_reload"),
                                iconTint = com.blackstack.beatbox.ui.settings.SettingsAccents.cyan(),
                                onClick = {
                                    lyricsViewModel.refresh(a)
                                    showLyricsOptionsSheet = false
                                },
                            )
                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                            ToolActionRow(
                                icon = Icons.Rounded.Image,
                                title = strings.get("share_card_title"),
                                iconTint = com.blackstack.beatbox.ui.settings.SettingsAccents.magenta(),
                                onClick = {
                                    showLyricsOptionsSheet = false
                                    showShareCard = true
                                },
                            )
                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                            ToolActionRow(
                                icon = Icons.Rounded.Translate,
                                title = strings.get("lyrics_translate"),
                                iconTint = com.blackstack.beatbox.ui.settings.SettingsAccents.emerald(),
                                onClick = {
                                    showLyricsOptionsSheet = false
                                    lyricsViewModel.translateCurrentLyrics(a, strings.lang) { ok ->
                                        if (ok) {
                                            lyricsUserPrefs = lyricsUserPrefs.copy(showTranslation = true)
                                            LyricsPreferences.saveShowTranslation(lyricsPrefsStore, true)
                                            android.widget.Toast.makeText(
                                                context,
                                                strings.get("lyrics_translated_saved"),
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                strings.get("lyrics_translate_failed"),
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                },
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surfaceContainer,
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.get("lyrics_anim_style"),
                                color = scheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LyricsAnimationStyle.entries.forEach { style ->
                                    val label = when (style) {
                                        LyricsAnimationStyle.APPLE -> strings.get("lyrics_anim_apple")
                                        LyricsAnimationStyle.BRACCATO -> strings.get("lyrics_anim_braccato")
                                        LyricsAnimationStyle.EXPRESSIVE -> strings.get("lyrics_anim_expressive")
                                        LyricsAnimationStyle.SIMPLE -> strings.get("lyrics_anim_simple")
                                        LyricsAnimationStyle.NONE -> strings.get("lyrics_anim_none")
                                    }
                                    FilterChip(
                                        selected = lyricsUserPrefs.animationStyle == style,
                                        onClick = {
                                            LyricsPreferences.saveAnimationStyle(lyricsPrefsStore, style)
                                            lyricsUserPrefs = lyricsUserPrefs.copy(animationStyle = style)
                                        },
                                        label = { Text(label, fontSize = 12.sp) },
                                    )
                                }
                            }
                            Text(
                                text = strings.get("lyrics_alignment"),
                                color = scheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LyricsTextAlignment.entries.forEach { align ->
                                    val label = when (align) {
                                        LyricsTextAlignment.LEFT -> strings.get("lyrics_align_left")
                                        LyricsTextAlignment.CENTER -> strings.get("lyrics_align_center")
                                        LyricsTextAlignment.RIGHT -> strings.get("lyrics_align_right")
                                    }
                                    FilterChip(
                                        selected = lyricsUserPrefs.textAlignment == align,
                                        onClick = {
                                            LyricsPreferences.saveTextAlignment(lyricsPrefsStore, align)
                                            lyricsUserPrefs = lyricsUserPrefs.copy(textAlignment = align)
                                        },
                                        label = { Text(label, fontSize = 12.sp) },
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surfaceContainer,
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Column {
                            val transTint = com.blackstack.beatbox.ui.settings.SettingsAccents.emerald()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(transTint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Translate, null, tint = transTint, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = strings.get("lyrics_show_translation"),
                                    color = scheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = lyricsUserPrefs.showTranslation,
                                    onCheckedChange = { enabled ->
                                        lyricsUserPrefs = lyricsUserPrefs.copy(showTranslation = enabled)
                                        LyricsPreferences.saveShowTranslation(lyricsPrefsStore, enabled)
                                    },
                                )
                            }
                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                            val romanTint = com.blackstack.beatbox.ui.settings.SettingsAccents.amber()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(romanTint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Subtitles, null, tint = romanTint, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = strings.get("lyrics_show_romanization"),
                                    color = scheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = lyricsUserPrefs.showRomanization,
                                    onCheckedChange = { enabled ->
                                        lyricsUserPrefs = lyricsUserPrefs.copy(showRomanization = enabled)
                                        LyricsPreferences.saveShowRomanization(lyricsPrefsStore, enabled)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showShareCard) {
            val syncOffset = remember(a.id) { LyricsPreferences.loadSyncOffset(lyricsPrefsStore, a.id) }
            val cardSourceLyrics = (lyricsState as? LyricsState.Success)?.lyrics?.let { shiftLyrics(it, syncOffset) }
            val cardLines = cardSourceLyrics?.lines?.map { ShareCardLine(text = it.text, startMs = it.timestampMs) }.orEmpty()
            val cardIdx = cardSourceLyrics?.lines?.takeIf { it.isNotEmpty() }?.let { findLyricsLineIndex(it, pos.toLong()) } ?: 0
            LyricsShareCardSheet(
                audio = a,
                lines = cardLines,
                initialLineIndex = cardIdx,
                strings = strings,
                onDismiss = { showShareCard = false },
            )
        }

        if (showSongCard) {
            SongShareCardSheet(
                audio = a,
                strings = strings,
                onDismiss = { showSongCard = false },
            )
        }

        if (showTrimmerSheet) {
            AudioTrimmerSheet(
                audio = a,
                strings = strings,
                onPreviewFrom = { startMs ->
                    player.seekTo(startMs.toInt())
                    player.resumeAudio(a)
                },
                onDismiss = { showTrimmerSheet = false },
            )
        }

        if (showToolsSheet) {
            val styleSummary = "${playerTypeLabel(strings, styleConfig.playerType)} · ${playerBackgroundLabel(strings, styleConfig.backgroundStyle)}"
            PlayerToolsSheet(
                audio = a,
                player = player,
                strings = strings,
                visualizerState = visualizerState,
                currentVolume = currentVolume,
                maxVolume = maxVolume,
                currentSpeed = currentSpeed,
                playerStyleSummary = styleSummary,
                onVolumeChange = { volume ->
                    currentVolume = volume
                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                },
                onOpenEQ = onOpenEQ,
                onOpenSleepTimer = onOpenSleepTimer,
                onOpenPlayerStyle = { showPlayerStyleSettings = true },
                hasLocalCanvas = hasLocalCanvasClip,
                hasAnyCanvas = activeCanvas != null || isCanvasVideoVisible,
                isCanvasHidden = canvasHidden,
                canvasSourceLabel = when (activeCanvas?.source) {
                    CanvasSourceKind.LOCAL_FILE -> strings.get("canvas_custom_active")
                    CanvasSourceKind.SPOTIFY_CANVAS -> "Spotify Canvas"
                    CanvasSourceKind.APPLE_MUSIC_MOTION -> "Apple Music"
                    null -> null
                },
                canSearchCanvasOnline = !hasLocalCanvasClip && styleConfig.canvasEnabled && styleConfig.canvasOnlineEnabled,
                onSearchCanvasOnline = {
                    scope.launch {
                        SongCanvasRepository.setHidden(context, a, false)
                        Toast.makeText(context, strings.get("canvas_searching_online"), Toast.LENGTH_SHORT).show()
                        val found = SongCanvasRepository.resolveForTrack(
                            context = context,
                            audio = a,
                            allowOnline = true,
                            disableOnMobileData = styleConfig.canvasDisableOnMobileData,
                            forceRefresh = true,
                        )
                        if (found != null) {
                            fetchedCanvas = found
                            val msgKey = when (found.source) {
                                CanvasSourceKind.SPOTIFY_CANVAS -> "canvas_found_spotify"
                                CanvasSourceKind.APPLE_MUSIC_MOTION -> "canvas_found_apple"
                                CanvasSourceKind.LOCAL_FILE -> "canvas_clip_saved"
                            }
                            Toast.makeText(context, strings.get(msgKey), Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, strings.get("canvas_not_found_online"), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onPickCanvasClip = {
                    pickCanvasVideoLauncher.launch(arrayOf("video/*"))
                },
                onRemoveCanvasClip = {
                    scope.launch {
                        SongCanvasRepository.removeLocalClip(context, a)
                        Toast.makeText(context, strings.get("canvas_clip_removed"), Toast.LENGTH_SHORT).show()
                    }
                },
                onToggleCanvasHidden = {
                    SongCanvasRepository.setHidden(context, a, !canvasHidden)
                },
                onShareCard = { showShareCard = true },
                onSongCard = { showSongCard = true },
                onOpenTrimmer = { showTrimmerSheet = true },
                onAdd = onAdd,
                onShare = shareSong,
                onSongInfo = { showSongInfoDialog = true },
                onSpeed = { showSpeedDialog = true },
                onCarMode = { showCarMode = true },
                onOpenListenTogether = onOpenListenTogether,
                abLoopLabel = when {
                    loopStartMs == null -> strings.get("ab_loop_set_a")
                    loopEndMs == null -> strings.get("ab_loop_set_b")
                    else -> strings.get("ab_loop_clear")
                },
                abLoopDetail = loopStartMs?.let { sMs ->
                    "A ${formatTime(sMs)} → B ${loopEndMs?.let(::formatTime) ?: "…"}"
                },
                onAbLoopAction = {
                    val currentMs = pos.toLong().coerceAtLeast(0L)
                    when {
                        loopStartMs == null -> loopStartMs = currentMs
                        loopEndMs == null -> {
                            val startMs = loopStartMs ?: 0L
                            if (currentMs > startMs + 500L) loopEndMs = currentMs else loopStartMs = currentMs
                        }
                        else -> {
                            loopStartMs = null
                            loopEndMs = null
                        }
                    }
                },
                onDismiss = { showToolsSheet = false },
            )
        }

        if (showQueueSheet) {
            val displayQueue = if (currentPlaylist.isNotEmpty()) currentPlaylist else listOf(a)
            val queueListState = rememberLazyListState()
            LaunchedEffect(showQueueSheet, a.id) {
                val activeIdx = displayQueue.indexOfFirst { it.id == a.id }
                if (activeIdx >= 0) queueListState.scrollToItem((activeIdx - 2).coerceAtLeast(0))
            }
            var queueDragIndex by remember { mutableStateOf<Int?>(null) }
            var queueDragOffset by remember { mutableFloatStateOf(0f) }
            var queueDragTarget by remember { mutableIntStateOf(-1) }
            var queueDragStep by remember { mutableFloatStateOf(0f) }
            val queueHaptic = rememberNavigationHaptic()

            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                dragHandle = {
                    BottomSheetDefaults.DragHandle(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                    )
                },
            ) {
                val scheme = MaterialTheme.colorScheme
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                ) {
                    Text(
                        text = "${strings.get("play_order")} (${displayQueue.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    LazyColumn(
                        state = queueListState,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.heightIn(max = 420.dp),
                    ) {
                        itemsIndexed(displayQueue, key = { index, song -> "$index-${song.id}" }) { index, song ->
                            val isCurrent = song.id == a.id
                            val dragging = queueDragIndex == index
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (dragging) 1f else 0f)
                                    .graphicsLayer {
                                        val dragIndex = queueDragIndex
                                        val target = queueDragTarget
                                        translationY = when {
                                            dragIndex == null -> 0f
                                            dragIndex == index -> queueDragOffset
                                            dragIndex < target && index in (dragIndex + 1)..target -> -queueDragStep
                                            dragIndex > target && index in target until dragIndex -> queueDragStep
                                            else -> 0f
                                        }
                                        val s = if (dragging) 1.02f else 1f
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            dragging -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                                            else -> Color.Transparent
                                        },
                                    )
                                    .clickable {
                                        onSelectFromQueue?.invoke(song)
                                        showQueueSheet = false
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (onQueueChange != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .pointerInput(song.id, index, currentPlaylist.size) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        queueDragIndex = index
                                                        queueDragOffset = 0f
                                                        queueDragTarget = index
                                                        queueDragStep = 0f
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        queueDragOffset += amount.y
                                                        val info = queueListState.layoutInfo
                                                        val draggedItem = info.visibleItemsInfo
                                                            .firstOrNull { it.index == queueDragIndex }
                                                            ?: return@detectDragGestures
                                                        if (queueDragStep <= 0f) queueDragStep = draggedItem.size.toFloat()
                                                        val centerY = draggedItem.offset + draggedItem.size / 2f + queueDragOffset
                                                        val targetItem = info.visibleItemsInfo.firstOrNull {
                                                            centerY.toInt() in it.offset until (it.offset + it.size)
                                                        }
                                                        if (targetItem != null && targetItem.index != queueDragTarget) {
                                                            queueDragTarget = targetItem.index
                                                            queueHaptic()
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val from = queueDragIndex
                                                        val to = queueDragTarget
                                                        queueDragIndex = null
                                                        queueDragOffset = 0f
                                                        queueDragTarget = -1
                                                        queueDragStep = 0f
                                                        if (from != null && to >= 0 && from != to &&
                                                            from in currentPlaylist.indices &&
                                                            to in currentPlaylist.indices
                                                        ) {
                                                            val list = currentPlaylist.toMutableList()
                                                            val item = list.removeAt(from)
                                                            list.add(to, item)
                                                            onQueueChange(list)
                                                            queueHaptic()
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        queueDragIndex = null
                                                        queueDragOffset = 0f
                                                        queueDragTarget = -1
                                                        queueDragStep = 0f
                                                    },
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = strings.get("queue_drag_handle"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = song.artist,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (onQueueChange != null && !isCurrent) {
                                    IconButton(
                                        onClick = { onQueueChange(currentPlaylist.filterNot { it.id == song.id }) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.get("queue_remove"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSongInfoDialog) {
            var rating by remember(a.id) { mutableIntStateOf(player.getSongRating(a.id)) }
            AlertDialog(
                onDismissRequest = { showSongInfoDialog = false },
                title = { Text(text = a.title, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${strings.get("artist")}: ${a.artist}")
                        if (!a.albumName.isNullOrBlank()) {
                            Text("${strings.get("tag_album")}: ${a.albumName}")
                        }
                        Text("${strings.get("duration")}: ${formatTime(a.duration)}")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.get("rate_title"))
                            Spacer(Modifier.width(8.dp))
                            for (i in 1..5) {
                                Icon(
                                    imageVector = if (i <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$i",
                                    tint = if (i <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val newRating = if (rating == i) 0 else i
                                            rating = newRating
                                            player.setSongRating(a.id, newRating)
                                        }
                                        .padding(2.dp),
                                )
                            }
                        }
                        TextButton(onClick = {
                            showSongInfoDialog = false
                            showTagEditDialog = true
                        }) {
                            Text(strings.get("tag_edit"))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSongInfoDialog = false }) {
                        Text(strings.get("ok"))
                    }
                },
            )
        }

        if (showTagEditDialog) {
            var tagTitle by remember(a.id) { mutableStateOf(a.title) }
            var tagArtist by remember(a.id) {
                mutableStateOf(a.artist.takeIf { it.isNotBlank() && it != "<unknown>" }.orEmpty())
            }
            var tagAlbum by remember(a.id) { mutableStateOf(a.albumName.orEmpty()) }
            AlertDialog(
                onDismissRequest = { showTagEditDialog = false },
                title = { Text(text = strings.get("tag_edit"), fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = tagTitle, onValueChange = { tagTitle = it }, label = { Text(strings.get("tag_title")) }, singleLine = true)
                        OutlinedTextField(value = tagArtist, onValueChange = { tagArtist = it }, label = { Text(strings.get("tag_artist")) }, singleLine = true)
                        OutlinedTextField(value = tagAlbum, onValueChange = { tagAlbum = it }, label = { Text(strings.get("tag_album")) }, singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = tagTitle.isNotBlank(),
                        onClick = {
                            showTagEditDialog = false
                            player.updateSongTags(a, tagTitle, tagArtist, tagAlbum) { ok ->
                                Toast.makeText(context, strings.get(if (ok) "tag_saved" else "tag_failed"), Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) {
                        Text(strings.get("ok"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTagEditDialog = false }) {
                        Text(strings.get("cancel"))
                    }
                },
            )
        }

        if (showCarMode) {
            CarModeOverlay(
                audio = a,
                nextAudio = nextNeighbor,
                isPlaying = isPlaying,
                isFav = isFav,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                strings = strings,
                positionProvider = { player.getCurrentPosition() },
                durationMs = a.duration,
                onSeekTo = { targetMs ->
                    pos = targetMs.toFloat()
                    player.seekTo(targetMs.toInt())
                },
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrev = onPrev,
                onToggleFav = onToggleFav,
                onShuffle = onShuffle,
                onRepeat = onRepeat,
                onDismiss = { showCarMode = false },
            )
        }

        if (showSpeedDialog) {
            AlertDialog(
                onDismissRequest = { showSpeedDialog = false },
                title = { Text(strings.get("speed"), fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PLAYBACK_SPEEDS.forEach { speed ->
                            val selected = speed == currentSpeed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        currentSpeed = speed
                                        player.setPlaybackSpeed(speed)
                                        showSpeedDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${speed}x",
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSpeedDialog = false }) {
                        Text(strings.get("close"))
                    }
                },
            )
        }
    }
}

@Composable
private fun InlineLyricsEmpty(
    message: String,
    strings: Strings,
    textColor: Color,
    onRetry: () -> Unit,
    onOpenFullscreen: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = message,
            color = textColor.copy(alpha = 0.82f),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onRetry, shape = RoundedCornerShape(18.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.get("retry"))
            }
            OutlinedButton(
                onClick = onOpenFullscreen,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor),
            ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.get("lyrics_fullscreen"))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerToolsSheet(
    audio: AudioFile,
    player: MainActivity,
    strings: Strings,
    visualizerState: VisualizerState,
    currentVolume: Int,
    maxVolume: Int,
    currentSpeed: Float,
    playerStyleSummary: String,
    onVolumeChange: (Int) -> Unit,
    onOpenEQ: (() -> Unit)?,
    onOpenSleepTimer: (() -> Unit)?,
    onOpenPlayerStyle: () -> Unit,
    hasLocalCanvas: Boolean,
    hasAnyCanvas: Boolean,
    isCanvasHidden: Boolean,
    canvasSourceLabel: String?,
    canSearchCanvasOnline: Boolean,
    onSearchCanvasOnline: () -> Unit,
    onPickCanvasClip: () -> Unit,
    onRemoveCanvasClip: () -> Unit,
    onToggleCanvasHidden: () -> Unit,
    onShareCard: () -> Unit,
    onSongCard: () -> Unit,
    onOpenTrimmer: () -> Unit = {},
    onAdd: () -> Unit,
    onShare: () -> Unit,
    onSongInfo: () -> Unit,
    onSpeed: () -> Unit,
    onCarMode: () -> Unit,
    onOpenListenTogether: (() -> Unit)? = null,
    abLoopLabel: String,
    abLoopDetail: String?,
    onAbLoopAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val violet = com.blackstack.beatbox.ui.settings.SettingsAccents.violet()
    val cyan = com.blackstack.beatbox.ui.settings.SettingsAccents.cyan()
    val emerald = com.blackstack.beatbox.ui.settings.SettingsAccents.emerald()
    val amber = com.blackstack.beatbox.ui.settings.SettingsAccents.amber()
    val magenta = com.blackstack.beatbox.ui.settings.SettingsAccents.magenta()
    val cobalt = com.blackstack.beatbox.ui.settings.SettingsAccents.cobalt()
    val coral = com.blackstack.beatbox.ui.settings.SettingsAccents.coral()
    val teal = com.blackstack.beatbox.ui.settings.SettingsAccents.teal()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = scheme.onSurfaceVariant.copy(alpha = 0.42f))
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Modern Song Header Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtImage(
                        a = audio,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = audio.title,
                            color = scheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = audio.artist.takeIf { it.isNotBlank() && it != "<unknown>" }
                                ?: strings.get("unknown_artist"),
                            color = scheme.onSurfaceVariant,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = scheme.primary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = strings.get("tools_title"),
                            color = scheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EqToolCard(
                    strings = strings,
                    visualizerState = visualizerState,
                    presetLabel = strings.getEQPresetLabel(player.getCurrentEQPreset()),
                    enabled = onOpenEQ != null,
                    onClick = {
                        if (onOpenEQ != null) {
                            onDismiss()
                            onOpenEQ()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                SleepToolCard(
                    strings = strings,
                    isRunning = player.isSleepTimerRunning,
                    sleepAfterSong = player.sleepAfterCurrentSong,
                    minutes = player.sleepTimerMinutes,
                    seconds = player.sleepTimerSeconds,
                    totalSeconds = player.sleepTimerTotalSeconds,
                    onStart = { minutes -> player.startSleepTimerMinutes(minutes) },
                    onStartAfterSong = { player.startSleepAfterCurrentSong() },
                    onStop = { player.cancelSleepTimer() },
                    onCustom = onOpenSleepTimer?.let {
                        {
                            onDismiss()
                            it()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            PlayerVolumePanel(
                volume = currentVolume,
                maxVolume = maxVolume,
                strings = strings,
                onVolumeChange = onVolumeChange,
            )

            // Group 1: Appearance & Canvas Clips
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Column {
                    ToolActionRow(
                        icon = Icons.Rounded.Tune,
                        title = strings.get("appearance_player_style"),
                        iconTint = violet,
                        trailing = playerStyleSummary,
                        onClick = {
                            onDismiss()
                            onOpenPlayerStyle()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.Rounded.Movie,
                        title = strings.get("canvas_pick_clip"),
                        iconTint = magenta,
                        trailing = if (hasLocalCanvas) strings.get("canvas_custom_active") else canvasSourceLabel,
                        onClick = {
                            onDismiss()
                            onPickCanvasClip()
                        },
                    )
                    if (canSearchCanvasOnline) {
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                        ToolActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = strings.get("canvas_search_online"),
                            iconTint = cyan,
                            trailing = canvasSourceLabel,
                            onClick = {
                                onDismiss()
                                onSearchCanvasOnline()
                            },
                        )
                    }
                    if (hasLocalCanvas) {
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                        ToolActionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = strings.get("canvas_remove_clip"),
                            iconTint = coral,
                            onClick = {
                                onDismiss()
                                onRemoveCanvasClip()
                            },
                        )
                    } else if (hasAnyCanvas || isCanvasHidden) {
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                        ToolActionRow(
                            icon = if (isCanvasHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            title = strings.get(if (isCanvasHidden) "canvas_show_for_song" else "canvas_hide_for_song"),
                            iconTint = cobalt,
                            onClick = {
                                onDismiss()
                                onToggleCanvasHidden()
                            },
                        )
                    }
                }
            }

            // Group 2: Share & Cards & Song Actions
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Column {
                    ToolActionRow(
                        icon = Icons.Rounded.Album,
                        title = strings.get("share_song_card_title"),
                        iconTint = magenta,
                        onClick = {
                            onDismiss()
                            onSongCard()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.Rounded.ContentCut,
                        title = strings.get("audio_trimmer"),
                        iconTint = amber,
                        onClick = {
                            onDismiss()
                            onOpenTrimmer()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.Rounded.Image,
                        title = strings.get("share_card_title"),
                        iconTint = violet,
                        onClick = {
                            onDismiss()
                            onShareCard()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.Rounded.Share,
                        title = strings.get("share"),
                        iconTint = emerald,
                        onClick = {
                            onDismiss()
                            onShare()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        title = strings.get("add_to_playlist"),
                        iconTint = cobalt,
                        onClick = {
                            onDismiss()
                            onAdd()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.Rounded.Info,
                        title = strings.get("song_info"),
                        iconTint = teal,
                        onClick = {
                            onDismiss()
                            onSongInfo()
                        },
                    )
                }
            }

            // Group 3: Playback Controls & Modes
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Column {
                    ToolActionRow(
                        icon = Icons.Rounded.Speed,
                        title = strings.get("speed"),
                        iconTint = amber,
                        trailing = "${currentSpeed}x",
                        onClick = {
                            onDismiss()
                            onSpeed()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.Rounded.Repeat,
                        title = abLoopLabel,
                        iconTint = cyan,
                        trailing = abLoopDetail ?: strings.get("ab_loop"),
                        onClick = {
                            onAbLoopAction()
                            onDismiss()
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                    ToolActionRow(
                        icon = Icons.Rounded.DirectionsCar,
                        title = strings.get("car_mode"),
                        iconTint = coral,
                        onClick = {
                            onDismiss()
                            onCarMode()
                        },
                    )
                    if (onOpenListenTogether != null) {
                        val ltActive = ListenTogetherManager.uiState.collectAsState().value.isActive
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.25f), modifier = Modifier.padding(start = 60.dp))
                        ToolActionRow(
                            icon = Icons.Rounded.Podcasts,
                            title = strings.get("listen_together_title"),
                            iconTint = emerald,
                            trailing = if (ltActive) strings.get("listen_together_live") else null,
                            onClick = {
                                onDismiss()
                                onOpenListenTogether()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressSpring(interaction, 0.97f) else Modifier)
            .clip(shape)
            .background(scheme.surfaceContainerHigh)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null) {
                        tapHaptic()
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .padding(12.dp),
        content = content,
    )
}

@Composable
private fun EqToolCard(
    strings: Strings,
    visualizerState: VisualizerState,
    presetLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val eqTint = com.blackstack.beatbox.ui.settings.SettingsAccents.violet()
    ToolCard(
        modifier = modifier,
        onClick = if (enabled) onClick else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(eqTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = eqTint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.get("equalizer"),
                color = scheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        val waveform = visualizerState.waveform
        val secondary = scheme.secondary
        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
            val barCount = 16
            val gap = 2.dp.toPx()
            val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(1f)
            for (i in 0 until barCount) {
                val value = if (waveform.isNotEmpty()) {
                    val idx = (i * waveform.size / barCount).coerceIn(0, waveform.size - 1)
                    waveform[idx].coerceIn(0.12f, 1f)
                } else {
                    0.22f
                }
                val barHeight = (size.height * value).coerceAtLeast(barWidth)
                val left = i * (barWidth + gap)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(primary, secondary.copy(alpha = 0.75f)),
                        startY = size.height - barHeight,
                        endY = size.height,
                    ),
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = presetLabel,
            color = scheme.onSurfaceVariant,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SleepToolCard(
    strings: Strings,
    isRunning: Boolean,
    sleepAfterSong: Boolean,
    minutes: Int,
    seconds: Int,
    totalSeconds: Int,
    onStart: (Int) -> Unit,
    onStartAfterSong: () -> Unit,
    onStop: () -> Unit,
    onCustom: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val sleepTint = com.blackstack.beatbox.ui.settings.SettingsAccents.amber()
    ToolCard(modifier = modifier, onClick = onCustom) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(sleepTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Nightlight, contentDescription = null, tint = sleepTint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.get("sleep_timer"),
                color = scheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        if (isRunning) {
            val remaining = minutes * 60 + seconds
            val total = totalSeconds.coerceAtLeast(remaining).coerceAtLeast(1)
            val fraction = (remaining.toFloat() / total).coerceIn(0f, 1f)
            val secondary = scheme.secondary
            Box(modifier = Modifier.align(Alignment.CenterHorizontally).size(88.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = scheme.onSurface.copy(alpha = 0.12f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.sweepGradient(colors = listOf(primary, secondary, primary)),
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.ROOT, "%02d:%02d", minutes, seconds),
                        color = scheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = strings.get("sleep_timer"),
                        color = scheme.onSurfaceVariant,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.get("tools_sleep_stop"),
                color = scheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.surfaceContainerHighest)
                    .clickable(onClick = onStop)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        } else if (sleepAfterSong) {
            Text(
                text = strings.get("sleep_after_song_active"),
                color = primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.get("tools_sleep_stop"),
                color = scheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.surfaceContainerHighest)
                    .clickable(onClick = onStop)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 30, 60).forEach { m ->
                    Text(
                        text = "$m",
                        color = scheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(sleepTint.copy(alpha = 0.18f))
                            .clickable { onStart(m) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.get("sleep_after_song_short"),
                color = sleepTint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(sleepTint.copy(alpha = 0.14f))
                    .clickable(onClick = onStartAfterSong)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.get("tools_sleep_custom"),
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun ToolActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    trailing: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressSpring(interaction, 0.98f)
            .clickable(interactionSource = interaction, indication = null) {
                tapHaptic()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = scheme.onSurface,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = iconTint.copy(alpha = 0.14f),
                modifier = Modifier.padding(end = 4.dp),
            ) {
                Text(
                    text = trailing,
                    color = iconTint,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = scheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun trackDurationOf(durationMs: Long): Float =
    durationMs.toFloat().takeIf { it > 0f } ?: 1f

@Composable
private fun Modifier.chromeEntrance(index: Int, distance: Dp = 14.dp): Modifier {
    if (LocalReducedMotion.current) return this
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(50L + index * 32L)
        started = true
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = BeatBoxMotion.Standard, easing = BeatBoxMotion.ExpressiveEasing),
        label = "player_chrome_$index",
    )
    return graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * distance.toPx()
    }
}

@Composable
private fun HeroMorphOverlay(
    progress: () -> Float,
    source: Rect?,
    target: Rect?,
    audio: AudioFile,
) {
    val fraction = progress()
    if (source == null || target == null || fraction >= 0.999f) return
    val density = LocalDensity.current
    val left = source.left + (target.left - source.left) * fraction
    val top = source.top + (target.top - source.top) * fraction
    val widthPx = source.width + (target.width - source.width) * fraction
    val heightPx = source.height + (target.height - source.height) * fraction
    val radius = (15f + (18f - 15f) * fraction).dp
    val morphShape = RoundedCornerShape(radius)
    Box(
        modifier = Modifier
            .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
            .size(
                with(density) { widthPx.toDp() },
                with(density) { heightPx.toDp() },
            )
            .shadow(22.dp, morphShape, spotColor = Color.Black)
            .clip(morphShape),
    ) {
        AlbumArtImage(audio, Modifier.fillMaxSize(), true)
        Box(
            Modifier
                .fillMaxSize()
                .border(1.dp, Color.White.copy(alpha = 0.12f), morphShape),
        )
    }
}

@Composable
private fun LiveBpmBadge(
    visualizerState: VisualizerState,
    isPlaying: Boolean,
    color: Color,
) {
    val bpm = visualizerState.estimatedBpm
    if (isPlaying && bpm in 50..220) {
        Text(
            text = "$bpm BPM",
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            maxLines = 1,
        )
    }
}

private val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

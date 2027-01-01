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
import com.blackstack.beatbox.*
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import com.blackstack.beatbox.ui.components.AlbumArtImage
import com.blackstack.beatbox.ui.components.PREF_AMBIENT_EDGE_AURA
import com.blackstack.beatbox.ui.components.PREF_VINYL_MODE
import com.blackstack.beatbox.lyrics.LyricsDatabase
import com.blackstack.beatbox.lyrics.LyricsPreferences
import com.blackstack.beatbox.lyrics.LyricsProvider
import com.blackstack.beatbox.lyrics.LyricsState
import com.blackstack.beatbox.ui.lyrics.LyricsScreen
import com.blackstack.beatbox.ui.lyrics.LyricsShareCardSheet
import com.blackstack.beatbox.ui.lyrics.ShareCardLine
import com.blackstack.beatbox.ui.lyrics.findLyricsLineIndex
import com.blackstack.beatbox.ui.lyrics.shiftLyrics
import com.blackstack.beatbox.lyrics.LyricsViewModel
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.components.formatTime
import com.blackstack.beatbox.ui.components.pressSpring
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode

/**
 * Metrolist düzenindeki tam ekran oynatıcı.
 *
 * Görsel yapı Metrolist'in modern telefon oynatıcısından uyarlanmıştır:
 * bulanık kapak arka planı, büyük yuvarlak kapak, başlık/sanatçı satırı,
 * ilerleme çubuğu, geniş hap biçimli taşıma kontrolleri ve bağlı eylem
 * çubuğu. BeatBox'a özgü visualizer, hız seçimi, ses düzeyi, ekolayzer,
 * uyku zamanlayıcısı ve sıra çekmecesi korunmuştur.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    /** Sıra düzenleme (taşıma, çıkarma) üst katmana bildirilir. */
    onQueueChange: ((List<AudioFile>) -> Unit)? = null,
    onOpenEQ: (() -> Unit)? = null,
    onOpenSleepTimer: (() -> Unit)? = null,
    visualizerState: VisualizerState,
    /** Mini oynatıcı kapağının açılış anındaki konumu; hero morph başlangıcı. */
    heroSourceBounds: Rect? = null
) {
    val context = LocalContext.current
    var pos by remember { mutableFloatStateOf(0f) }
    var drag by remember { mutableStateOf(false) }
    var currentSpeed by remember { mutableFloatStateOf(player.prefs.getFloat("playback_speed", 1.0f)) }
    var showLyrics by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showSongInfoDialog by remember { mutableStateOf(false) }
    var showShareCard by remember { mutableStateOf(false) }
    var showSongCard by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTagEditDialog by remember { mutableStateOf(false) }
    var showCarMode by remember { mutableStateOf(false) }
    var vinylMode by remember {
        mutableStateOf(player.prefs.getBoolean(PREF_VINYL_MODE, false))
    }
    var edgeAuraEnabled by remember {
        mutableStateOf(player.prefs.getBoolean(PREF_AMBIENT_EDGE_AURA, true))
    }
    DisposableEffect(player.prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == PREF_AMBIENT_EDGE_AURA) {
                edgeAuraEnabled = sp.getBoolean(PREF_AMBIENT_EDGE_AURA, true)
            } else if (key == PREF_VINYL_MODE) {
                vinylMode = sp.getBoolean(PREF_VINYL_MODE, false)
            }
        }
        player.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { player.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    // A–B döngüsü: şarkı değiştiğinde sıfırlanır.
    var loopStartMs by remember(a.id) { mutableStateOf<Long?>(null) }
    var loopEndMs by remember(a.id) { mutableStateOf<Long?>(null) }
    // Büyüt düğmesi söz sayfasını doğrudan tam ekran açar.
    var lyricsStartFullscreen by remember { mutableStateOf(false) }

    // Oynatıcı içindeki menü ve ekran geçişlerinde kısa titreşim.
    val navHaptic = rememberNavigationHaptic()
    LaunchedEffect(
        showLyrics,
        showQueueSheet,
        showToolsSheet,
        showSongInfoDialog,
        showShareCard,
        showSongCard,
        showSpeedDialog
    ) {
        val anyOpen = showLyrics || showQueueSheet || showToolsSheet ||
            showSongInfoDialog || showShareCard || showSongCard || showSpeedDialog
        if (anyOpen) navHaptic()
    }

    // ── Hero morph ────────────────────────────────────────────────────────
    // Kapak, mini oynatıcıdaki küçük boyutundan tam ekran boyutuna büyür.
    // Gerçek kapak, morph tamamlanana kadar görünmez kalır; geçiş katmanı
    // aradaki kareyi çizer.
    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val scope = rememberCoroutineScope()
    // Ölçüsü alınamamış veya sıfır kalmış bir kaynak kullanılmaz; aksi halde
    // kapak ekranın sol üst köşesinden büyüyerek gelirdi.
    val validSource = heroSourceBounds?.takeIf { it.width > 1f && it.height > 1f }
    val morph = remember { Animatable(if (validSource == null) 1f else 0f) }
    var artBounds by remember { mutableStateOf<Rect?>(null) }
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
                        durationMillis = if (performanceMode) 260 else BeatBoxMotion.Cinematic,
                        easing = BeatBoxMotion.ExpressiveEasing
                    )
                )
            }
        }
    }

    // Kapatma tek seferliktir: üst çubuk, geri tuşu ve aşağı sürükleme aynı
    // yoldan geçer; yarım kalan morph ikinci kez tetiklenmez. Kapak önce mini
    // oynatıcıdaki yerine küçülür, sonra ekran kapanır.
    val closePlayer: () -> Unit = {
        if (!closeStarted) {
            closeStarted = true
            if (validSource != null && !reducedMotion && morph.value > 0.98f) {
                scope.launch {
                    // Animasyon yarıda kesilse de (ör. uygulama arka plana
                    // alınınca coroutine iptal edilir) ekran kapanmalı; aksi
                    // halde bayrak takılı kalır ve oynatıcı bir daha kapanmaz.
                    try {
                        morph.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = if (performanceMode) 200 else 300,
                                easing = FastOutLinearInEasing
                            )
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

    // Geri tuşu da ekranın kendi kapanış animasyonunu kullanır.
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
    // Fiziksel ses tuşlarıyla değişen ses düzeyini araç paneline canlı yansıt.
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
                context.contentResolver.registerContentObserver(
                    Settings.System.CONTENT_URI,
                    true,
                    observer
                )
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
                    val lyricsProvider = LyricsProvider(
                        context = ctx,
                        lyricsCache = database.lyricsCacheDao(),
                        strings = strings
                    )
                    LyricsViewModel(lyricsProvider, strings)
                } catch (e: Exception) {
                    android.util.Log.e("FullScreenPlayer", "Error creating LyricsViewModel", e)
                    LyricsViewModel(null, strings)
                }) as T
            }
        }
    )

    // Konum yalnızca oynatma sırasında ve kullanıcı çubuğu sürüklemiyorken
    // okunur; sürükleme sırasında değer parmakla birlikte ilerler.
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
            }
            delay(if (performanceMode) 300 else 120)
        }
    }

    LaunchedEffect(a.id) {
        pos = player.getCurrentPosition().toFloat()
        currentVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVolume
    }

    LaunchedEffect(showLyrics) {
        if (showLyrics) {
            player.musicService?.setLyricsPositionCallback { position ->
                lyricsViewModel.updatePlaybackPosition(position)
            }
        } else {
            player.musicService?.removeLyricsPositionCallback()
        }
    }

    DisposableEffect(Unit) {
        onDispose { player.musicService?.removeLyricsPositionCallback() }
    }

    // Oynatıcı üst alanda canlı sözleri gösterir; sözler her şarkıda yüklenir.
    val lyricsState by lyricsViewModel.lyricsState.collectAsState()
    val hasLyrics = (lyricsState as? LyricsState.Success)
        ?.lyrics?.lines?.isNotEmpty() == true
    LaunchedEffect(a.id) { lyricsViewModel.loadLyrics(a) }
    LaunchedEffect(showShareCard) {
        if (showShareCard) lyricsViewModel.loadLyrics(a)
    }

    val shareSong: () -> Unit = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${a.title} - ${a.artist}")
            putExtra(
                Intent.EXTRA_TEXT,
                "${strings.get("share_message")}\n\"${a.title}\" - ${a.artist}\n\n#BeatBox #Music"
            )
        }
        context.startActivity(Intent.createChooser(shareIntent, strings.get("share_song")))
    }

    // Tam ekran katmanı alttaki ekrana dokunuşları geçirmemeli.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { }
    ) {
        PlayerBackdrop(
            audio = a,
            beatPulseProvider = { visualizerState.beatPulse },
            edgeAuraEnabled = edgeAuraEnabled,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            // 1. Üst bar: kapat, "şimdi çalıyor" rozeti ve araç sayfası düğmesi.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .chromeEntrance(1)
            ) {
                PlayerScaleIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = strings.get("collapse"),
                    onClick = closePlayer,
                    iconSize = 26.dp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.get("now_playing_badge"),
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        maxLines = 1,
                    )
                    val bpm = visualizerState.estimatedBpm
                    if (isPlaying && bpm in 50..220) {
                        Text(
                            text = "$bpm BPM",
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                        )
                    }
                }
                PlayerScaleIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = strings.get("tools_title"),
                    onClick = { showToolsSheet = true },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            // Üst alan: Metrolist oynatıcısındaki gibi büyük kapak.
            // Aşağı sürüklemek oynatıcıyı kapatır.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val artSize = minOf(maxWidth * 0.80f, maxHeight * 0.92f)
                    AnimatedContent(
                        targetState = a,
                        transitionSpec = {
                            val duration = 360
                            val enter = if (animDir > 0) {
                                slideInHorizontally(animationSpec = tween(duration)) { it } +
                                    fadeIn(animationSpec = tween(duration / 2)) +
                                    scaleIn(initialScale = 0.92f, animationSpec = tween(duration))
                            } else {
                                slideInHorizontally(animationSpec = tween(duration)) { -it } +
                                    fadeIn(animationSpec = tween(duration / 2)) +
                                    scaleIn(initialScale = 1.08f, animationSpec = tween(duration))
                            }
                            val exit = if (animDir > 0) {
                                slideOutHorizontally(animationSpec = tween(duration)) { -it } +
                                    fadeOut(animationSpec = tween(duration / 2)) +
                                    scaleOut(targetScale = 1.04f, animationSpec = tween(duration))
                            } else {
                                slideOutHorizontally(animationSpec = tween(duration)) { it } +
                                    fadeOut(animationSpec = tween(duration / 2)) +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(duration))
                            }
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        },
                        label = "song_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { song ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            PlayerArtwork(
                                audio = song,
                                size = artSize,
                                alphaProvider = { morph.value },
                                isPlaying = isPlaying && song.id == a.id,
                                vinylMode = vinylMode,
                                beatPulseProvider = { visualizerState.beatPulse },
                                onToggleVinylMode = {
                                    val next = !vinylMode
                                    vinylMode = next
                                    player.prefs.edit().putBoolean(PREF_VINYL_MODE, next).apply()
                                },
                                onBoundsChange = { rect -> artBounds = rect },
                                onNext = onNext,
                                onPrev = onPrev,
                                onCollapse = closePlayer
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))

            // 2. Kapak altında şarkı adı ve sanatçı, ortada.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .chromeEntrance(2),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = a.title,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = a.artist.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: strings.get("unknown_artist"),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(6.dp))

            // Dalga formu biçiminde ilerleme çubuğu ve süreler.
            // Sürüklerken konumun zamanı balon içinde gösterilir.
            PlayerSeekSection(
                modifier = Modifier.chromeEntrance(3),
                positionProvider = { pos },
                durationMs = a.duration,
                audioKey = a.id,
                audioUri = a.uri,
                isPlaying = isPlaying,
                visualizerState = visualizerState,
                contentDescription = strings.get("seek_position"),
                loopStartFraction = loopStartMs?.let { (it / trackDurationOf(a.duration)).coerceIn(0f, 1f) },
                loopEndFraction = loopEndMs?.let { (it / trackDurationOf(a.duration)).coerceIn(0f, 1f) },
                onScrubStart = { drag = true },
                onScrub = { fraction -> pos = fraction * trackDurationOf(a.duration) },
                onScrubFinished = { fraction ->
                    val target = (fraction * trackDurationOf(a.duration)).toInt()
                    pos = target.toFloat()
                    player.seekTo(target)
                    drag = false
                }
            )

            val showSleepBadge = player.isSleepTimerRunning || player.sleepAfterCurrentSong
            if (loopStartMs != null || showSleepBadge) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (loopStartMs != null) {
                        val startText = formatTime(loopStartMs ?: 0L)
                        val endText = loopEndMs?.let(::formatTime) ?: "…"
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                .clickable {
                                    loopStartMs = null
                                    loopEndMs = null
                                }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "A $startText → B $endText",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = strings.get("ab_loop_clear"),
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    if (showSleepBadge) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { onOpenSleepTimer?.invoke() }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Nightlight,
                                contentDescription = strings.get("sleep_timer"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (player.isSleepTimerRunning) {
                                    String.format(
                                        Locale.ROOT,
                                        "%02d:%02d",
                                        player.sleepTimerMinutes,
                                        player.sleepTimerSeconds
                                    )
                                } else {
                                    strings.get("sleep_after_song_short")
                                },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Yüzen kontrol dock'u: karıştır, önceki, oynat, sonraki, tekrar.
            PlayerControlsDock(
                modifier = Modifier.chromeEntrance(4),
                isPlaying = isPlaying,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                strings = strings,
                onShuffle = onShuffle,
                onPrev = onPrev,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onRepeat = onRepeat
            )

            Spacer(Modifier.height(10.dp))

            // İkincil aksiyonlar: favori, sözler, kuyruk ve araç sayfası.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .chromeEntrance(5),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerSquareButton(
                    icon = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = strings.get("favorite"),
                    onClick = onToggleFav,
                    active = isFav,
                    activeContainer = Color(0xFFFF4D8D).copy(alpha = 0.20f),
                    activeTint = Color(0xFFFF4D8D)
                )
                PlayerSquareButton(
                    icon = Icons.Rounded.Subtitles,
                    contentDescription = strings.get("lyrics"),
                    onClick = {
                        lyricsStartFullscreen = false
                        showLyrics = true
                    },
                    active = hasLyrics
                )
                PlayerSquareButton(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = strings.get("queue"),
                    onClick = { showQueueSheet = true }
                )
                PlayerSquareButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = strings.get("more_options"),
                    onClick = { showToolsSheet = true }
                )
            }

            Spacer(Modifier.height(10.dp))
        }

        // Hero morph geçiş katmanı: mini oynatıcıdaki kapak büyüyerek
        // tam ekran kapağıın yerine oturur. Kaynak ve hedef ölçüler kök
        // penceredeki koordinatlardır.
        // Geçiş katmanı ayrı bir bileşen: morph her karede ilerlerken yalnızca
        // bu katman yeniden compose olur, oynatıcının geri kalanı değil.
        HeroMorphOverlay(
            progress = { morph.value },
            source = validSource,
            target = artBounds,
            audio = a
        )

        AnimatedVisibility(
            visible = showLyrics,
            enter = slideInVertically(animationSpec = tween(350, easing = FastOutSlowInEasing)) { it } +
                fadeIn(animationSpec = tween(300)),
            exit = slideOutVertically(animationSpec = tween(250, easing = FastOutLinearInEasing)) { it } +
                fadeOut(animationSpec = tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            LyricsScreen(
                audio = a,
                currentPositionMs = pos.toLong(),
                isPlaying = isPlaying,
                viewModel = lyricsViewModel,
                strings = strings,
                onSeekTo = { ms -> player.seekTo(ms.toInt()) },
                onDismiss = { showLyrics = false },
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
                // Sıra düğmesi oynatıcının sıra listesini açar.
                onOpenQueue = { showQueueSheet = true },
                onOpenSleepTimer = onOpenSleepTimer
            )
        }

        if (showShareCard) {
            val lyricsPrefs = remember(context) {
                context.getSharedPreferences(LyricsPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            }
            val syncOffset = remember(a.id) { LyricsPreferences.loadSyncOffset(lyricsPrefs, a.id) }
            val shiftedLyrics = (lyricsState as? LyricsState.Success)
                ?.lyrics
                ?.let { shiftLyrics(it, syncOffset) }
            val cardLines = shiftedLyrics
                ?.lines
                ?.map { ShareCardLine(text = it.text, startMs = it.timestampMs) }
                .orEmpty()
            val activeLineIdx = shiftedLyrics?.lines
                ?.takeIf { it.isNotEmpty() }
                ?.let { findLyricsLineIndex(it, pos.toLong()) }
                ?: 0
            LyricsShareCardSheet(
                audio = a,
                lines = cardLines,
                initialLineIndex = activeLineIdx,
                strings = strings,
                onDismiss = { showShareCard = false }
            )
        }

        if (showSongCard) {
            SongShareCardSheet(
                audio = a,
                strings = strings,
                onDismiss = { showSongCard = false },
            )
        }

        if (showToolsSheet) {
            PlayerToolsSheet(
                player = player,
                strings = strings,
                visualizerState = visualizerState,
                currentVolume = currentVolume,
                maxVolume = maxVolume,
                currentSpeed = currentSpeed,
                onVolumeChange = { volume ->
                    currentVolume = volume
                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                },
                onOpenEQ = onOpenEQ,
                onOpenSleepTimer = onOpenSleepTimer,
                onShareCard = { showShareCard = true },
                onSongCard = { showSongCard = true },
                onAdd = onAdd,
                onShare = shareSong,
                onSongInfo = { showSongInfoDialog = true },
                onSpeed = { showSpeedDialog = true },
                onCarMode = { showCarMode = true },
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
                            if (currentMs > startMs + 500L) {
                                loopEndMs = currentMs
                            } else {
                                loopStartMs = currentMs
                            }
                        }
                        else -> {
                            loopStartMs = null
                            loopEndMs = null
                        }
                    }
                },
                onDismiss = { showToolsSheet = false }
            )
        }

        if (showQueueSheet) {
            // Sıra listesi: tutamaçtan sürüklerken diğer satırlar boşluk açar,
            // bırakınca şarkı hedef konuma taşınır.
            val displayQueue = if (currentPlaylist.isNotEmpty()) currentPlaylist else listOf(a)
            val queueListState = rememberLazyListState()
            LaunchedEffect(showQueueSheet, a.id) {
                val activeIdx = displayQueue.indexOfFirst { it.id == a.id }
                if (activeIdx >= 0) {
                    queueListState.scrollToItem((activeIdx - 2).coerceAtLeast(0))
                }
            }
            var queueDragIndex by remember { mutableStateOf<Int?>(null) }
            var queueDragOffset by remember { mutableFloatStateOf(0f) }
            var queueDragTarget by remember { mutableIntStateOf(-1) }
            // Sürüklenen satırın yüksekliği; diğer satırları kaydırma miktarı.
            var queueDragStep by remember { mutableFloatStateOf(0f) }
            val queueHaptic = rememberNavigationHaptic()
            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF141622),
                dragHandle = {
                    BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.30f))
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp)
                ) {
                    Text(
                        text = "${strings.get("play_order")} (${displayQueue.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    LazyColumn(
                        state = queueListState,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.heightIn(max = 420.dp)
                    ) {
                        itemsIndexed(displayQueue, key = { index, song -> "$index-${song.id}" }) { index, song ->
                            val isCurrent = song.id == a.id
                            val dragging = queueDragIndex == index
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (dragging) 1f else 0f)
                                    .graphicsLayer {
                                        // Canlı sıralama önizlemesi: sürüklenen satır parmağı
                                        // izler, aradaki satırlar hedefe doğru bir satır
                                        // kayar. Liste ancak bırakınca gerçekten değişir.
                                        val dragIndex = queueDragIndex
                                        val target = queueDragTarget
                                        translationY = when {
                                            dragIndex == null -> 0f
                                            dragIndex == index -> queueDragOffset
                                            dragIndex < target && index in (dragIndex + 1)..target ->
                                                -queueDragStep
                                            dragIndex > target && index in target until dragIndex ->
                                                queueDragStep
                                            else -> 0f
                                        }
                                        val dragScale = if (dragging) 1.02f else 1f
                                        scaleX = dragScale
                                        scaleY = dragScale
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            dragging -> Color.White.copy(alpha = 0.14f)
                                            isCurrent -> Color.White.copy(alpha = 0.08f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable {
                                        onSelectFromQueue?.invoke(song)
                                        showQueueSheet = false
                                    }
                                    .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (onQueueChange != null) {
                                    // Sürükleme tutamacı: basılı tutmadan, doğrudan sürüklenir.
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
                                                        val dragged = info.visibleItemsInfo
                                                            .firstOrNull { it.index == queueDragIndex }
                                                            ?: return@detectDragGestures
                                                        if (queueDragStep <= 0f) {
                                                            queueDragStep = dragged.size.toFloat()
                                                        }
                                                        // Sürüklenen satırın görsel merkezine
                                                        // denk gelen satır hedef konumdur.
                                                        val centerY = dragged.offset + dragged.size / 2f +
                                                            queueDragOffset
                                                        val target = info.visibleItemsInfo.firstOrNull {
                                                            centerY.toInt() in it.offset until (it.offset + it.size)
                                                        }
                                                        if (target != null && target.index != queueDragTarget) {
                                                            queueDragTarget = target.index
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
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = strings.get("queue_drag_handle"),
                                            tint = Color.White.copy(alpha = 0.55f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = song.artist,
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (onQueueChange != null && !isCurrent) {
                                    // Çalan şarkı sıradan çıkarılmaz; diğerleri çıkarılabilir.
                                    IconButton(
                                        onClick = {
                                            onQueueChange(currentPlaylist.filterNot { it.id == song.id })
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.get("queue_remove"),
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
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
                                        .padding(2.dp)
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
                }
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
                        OutlinedTextField(
                            value = tagTitle,
                            onValueChange = { tagTitle = it },
                            label = { Text(strings.get("tag_title")) },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = tagArtist,
                            onValueChange = { tagArtist = it },
                            label = { Text(strings.get("tag_artist")) },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = tagAlbum,
                            onValueChange = { tagAlbum = it },
                            label = { Text(strings.get("tag_album")) },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = tagTitle.isNotBlank(),
                        onClick = {
                            showTagEditDialog = false
                            // MediaStore güncellemesi; Android 11+ onay isteyebilir.
                            player.updateSongTags(a, tagTitle, tagArtist, tagAlbum) { ok ->
                                Toast.makeText(
                                    context,
                                    strings.get(if (ok) "tag_saved" else "tag_failed"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Text(strings.get("ok"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTagEditDialog = false }) {
                        Text(strings.get("cancel"))
                    }
                }
            )
        }

        if (showCarMode) {
            CarModeOverlay(
                audio = a,
                isPlaying = isPlaying,
                strings = strings,
                positionProvider = { player.getCurrentPosition() },
                durationMs = a.duration,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrev = onPrev,
                onDismiss = { showCarMode = false }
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
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${speed}x",
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (selected) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSpeedDialog = false }) {
                        Text(strings.get("close"))
                    }
                }
            )
        }
    }
}

/**
 * Araç sayfası: "⋯" düğmesiyle açılır.
 *
 * Kompakt EQ ve uyku zamanlayıcı kartlarının yanında ses düzeyi ve diğer
 * araçlar (hız, paylaşım kartı, paylaş, listeye ekle, şarkı bilgisi, araç modu)
 * tek sayfada toplanır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerToolsSheet(
    player: MainActivity,
    strings: Strings,
    visualizerState: VisualizerState,
    currentVolume: Int,
    maxVolume: Int,
    currentSpeed: Float,
    onVolumeChange: (Int) -> Unit,
    onOpenEQ: (() -> Unit)?,
    onOpenSleepTimer: (() -> Unit)?,
    onShareCard: () -> Unit,
    onSongCard: () -> Unit,
    onAdd: () -> Unit,
    onShare: () -> Unit,
    onSongInfo: () -> Unit,
    onSpeed: () -> Unit,
    onCarMode: () -> Unit,
    abLoopLabel: String,
    abLoopDetail: String?,
    onAbLoopAction: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF141622),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.30f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = strings.get("tools_title"),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Kompakt araç kartları: EQ ve uyku zamanlayıcı yan yana.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    modifier = Modifier.weight(1f)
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
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Ses düzeyi.
            PlayerVolumePanel(
                volume = currentVolume,
                maxVolume = maxVolume,
                strings = strings,
                onVolumeChange = onVolumeChange
            )

            Spacer(Modifier.height(8.dp))

            ToolActionRow(
                icon = Icons.Rounded.Speed,
                title = strings.get("speed"),
                trailing = "${currentSpeed}x",
                onClick = {
                    onDismiss()
                    onSpeed()
                }
            )
            ToolActionRow(
                icon = Icons.Rounded.Image,
                title = strings.get("share_card_title"),
                onClick = {
                    onDismiss()
                    onShareCard()
                }
            )
            ToolActionRow(
                icon = Icons.Rounded.Album,
                title = strings.get("share_song_card_title"),
                onClick = {
                    onDismiss()
                    onSongCard()
                }
            )
            ToolActionRow(
                icon = Icons.Rounded.Share,
                title = strings.get("share"),
                onClick = {
                    onDismiss()
                    onShare()
                }
            )
            ToolActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                title = strings.get("add_to_playlist"),
                onClick = {
                    onDismiss()
                    onAdd()
                }
            )
            ToolActionRow(
                icon = Icons.Rounded.Info,
                title = strings.get("song_info"),
                onClick = {
                    onDismiss()
                    onSongInfo()
                }
            )
            ToolActionRow(
                icon = Icons.Rounded.Repeat,
                title = abLoopLabel,
                trailing = abLoopDetail ?: strings.get("ab_loop"),
                onClick = {
                    onAbLoopAction()
                    onDismiss()
                }
            )
            ToolActionRow(
                icon = Icons.Rounded.DirectionsCar,
                title = strings.get("car_mode"),
                onClick = {
                    onDismiss()
                    onCarMode()
                }
            )
        }
    }
}

/** Araç sayfasındaki yuvarlatılmış cam kart. */
@Composable
private fun ToolCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressSpring(interaction, 0.97f) else Modifier)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null) {
                        tapHaptic()
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .padding(12.dp),
        content = content
    )
}

/** EQ aracı: geçerli ön ayar ve canlı mini spektrum çubukları. */
@Composable
private fun EqToolCard(
    strings: Strings,
    visualizerState: VisualizerState,
    presetLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    ToolCard(
        modifier = modifier,
        onClick = if (enabled) onClick else null
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Equalizer,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = strings.get("equalizer"),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        // Canlı spektrum: visualizer verisinden yuvarlatılmış 16 çubuk.
        val waveform = visualizerState.waveform
        val secondary = MaterialTheme.colorScheme.secondary
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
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
                        endY = size.height
                    ),
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = presetLabel,
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Uyku zamanlayıcı aracı: kalan süre veya hızlı dakika seçimi. */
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
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    ToolCard(modifier = modifier, onClick = onCustom) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Nightlight,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = strings.get("sleep_timer"),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        if (isRunning) {
            val remaining = minutes * 60 + seconds
            val total = totalSeconds.coerceAtLeast(remaining).coerceAtLeast(1)
            val fraction = (remaining.toFloat() / total).coerceIn(0f, 1f)
            val secondary = MaterialTheme.colorScheme.secondary
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(88.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(primary, secondary, primary)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.ROOT, "%02d:%02d", minutes, seconds),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.get("sleep_timer"),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.get("tools_sleep_stop"),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onStop)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        } else if (sleepAfterSong) {
            Text(
                text = strings.get("sleep_after_song_active"),
                color = primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.get("tools_sleep_stop"),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onStop)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 30, 60).forEach { m ->
                    Text(
                        text = "$m",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.18f))
                            .clickable { onStart(m) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.get("sleep_after_song_short"),
                color = primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(primary.copy(alpha = 0.14f))
                    .clickable(onClick = onStartAfterSong)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.get("tools_sleep_custom"),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 11.sp
            )
        }
    }
}

/** Araç sayfasındaki tek satırlık eylem. */
@Composable
private fun ToolActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    trailing: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressSpring(interaction, 0.98f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null) {
                tapHaptic()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun trackDurationOf(durationMs: Long): Float =
    durationMs.toFloat().takeIf { it > 0f } ?: 1f

/**
 * Oynatıcı açılırken çevre birimlerin sırayla belirmesi için kademeli giriş.
 *
 * [index] her grubun gecikmesini belirler: üst çubuk önce iner, ardından
 * görselleştirici, şarkı bilgisi, ilerleme ve kontroller alttan yükselir.
 * Kapak kendi hero morph animasyonunu kullandığı için burada animasyonlanmaz.
 * Sistemde hareket kapalıysa öğe doğrudan görünür.
 */
@Composable
private fun Modifier.chromeEntrance(index: Int, distance: Dp = 16.dp): Modifier {
    if (LocalReducedMotion.current) return this
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(60L + index * 38L)
        started = true
    }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            durationMillis = BeatBoxMotion.Standard,
            easing = BeatBoxMotion.ExpressiveEasing
        ),
        label = "player_chrome_$index"
    )
    return graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * distance.toPx()
    }
}

/**
 * Kapak morph geçiş katmanı.
 *
 * İlerleme yalnızca burada okunduğu için animasyon sürerken oynatıcının
 * tamamı değil, sadece bu katman her karede yeniden compose edilir.
 */
@Composable
private fun HeroMorphOverlay(
    progress: () -> Float,
    source: Rect?,
    target: Rect?,
    audio: AudioFile
) {
    val fraction = progress()
    if (source == null || target == null || fraction >= 0.999f) return
    val density = LocalDensity.current
    val left = source.left + (target.left - source.left) * fraction
    val top = source.top + (target.top - source.top) * fraction
    val widthPx = source.width + (target.width - source.width) * fraction
    val heightPx = source.height + (target.height - source.height) * fraction
    val radius = (15f + (26f - 15f) * fraction).dp
    val morphShape = RoundedCornerShape(radius)
    Box(
        modifier = Modifier
            .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
            .size(
                with(density) { widthPx.toDp() },
                with(density) { heightPx.toDp() }
            )
            .shadow(26.dp, morphShape, spotColor = Color.Black)
            .clip(morphShape)
    ) {
        AlbumArtImage(audio, Modifier.fillMaxSize(), true)
        Box(
            Modifier
                .fillMaxSize()
                .border(1.dp, Color.White.copy(alpha = 0.12f), morphShape)
        )
    }
}

/**
 * Büyük yuvarlak albüm kapağı; yatay sürükleme şarkı değiştirir,
 * aşağı sürükleme oynatıcıyı kapatır.
 */
@Composable
private fun PlayerArtwork(
    audio: AudioFile,
    size: Dp,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    /** Hero morph ilerlemesi; 1 iken kapak tam görünür. */
    alphaProvider: () -> Float = { 1f },
    isPlaying: Boolean = false,
    vinylMode: Boolean = false,
    beatPulseProvider: () -> Float = { 0f },
    onToggleVinylMode: () -> Unit = {},
    onBoundsChange: (Rect) -> Unit = {}
) {
    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    // Aşağı sürükleme: kapak lastik bant gibi direnir, hafifçe küçülür ve
    // soluklaşır; bırakınca geri yaylanır.
    var dismissDrag by remember { mutableFloatStateOf(0f) }
    var thresholdCrossed by remember { mutableStateOf(false) }
    // Titreşim ayarlardaki tercihe uyar; kapalıysa cihaz titreşmez.
    val haptic = rememberNavigationHaptic()
    val scope = rememberCoroutineScope()
    val dismissThreshold = with(LocalDensity.current) { size.toPx() } * 0.22f
    val cancelDismiss: () -> Unit = {
        scope.launch {
            animate(dismissDrag, 0f) { value, _ -> dismissDrag = value }
        }
    }

    // ── Kapak parallax'ı ──────────────────────────────────────────────────
    // Cihaz eğildikçe kapak az miktarda döner; kapağa derinlik hissi verir.
    // Değerler yalnızca çizim aşamasında okunur, recomposition olmaz.
    // Hareket azaltma veya performans modu açıkken kapak sabit kalır.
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
            // Yumuşatılmış eğim: ani sıçramalar kapakta titremeye yol açmasın.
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
                        // Küçük değişimleri yok say: cihaz sabitken çizim durur.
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
                animationSpec = tween(durationMillis = 8_000, easing = LinearEasing)
            )
            vinylAngle.snapTo(vinylAngle.value % 360f)
        }
    }
    val tonearmAngle by animateFloatAsState(
        targetValue = if (vinylMode && isPlaying) 24f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "tonearm_angle"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val shape = if (vinylMode) CircleShape else RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .size(size)
            .onGloballyPositioned { onBoundsChange(it.boundsInRoot()) }
            .graphicsLayer {
                // Durum katman aşamasında okunur; sürükleme recomposition tetiklemez.
                val progress = (dismissDrag / dismissThreshold).coerceIn(0f, 1f)
                val pulse = if (!reducedMotion && !performanceMode) beatPulseProvider().coerceIn(0f, 1f) else 0f
                alpha = alphaProvider() * (1f - 0.18f * progress)
                translationY = dismissDrag
                val dragScale = (1f - 0.06f * progress) * (1f + pulse * 0.032f)
                scaleX = dragScale
                scaleY = dragScale
                // Parallax: en fazla 5-6 derece dönüş, hafif kayma.
                rotationX = -coverTiltX * 5f
                rotationY = coverTiltY * 6f
                translationX = coverTiltY * 6.dp.toPx()
                cameraDistance = 16f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptic()
                    onToggleVinylMode()
                }
            )
            .pointerInput(audio.id) {
                detectDragGestures(
                    onDragStart = {
                        totalDragX = 0f
                        totalDragY = 0f
                        dismissDrag = 0f
                        thresholdCrossed = false
                    },
                    onDragEnd = {
                        val horizontal = abs(totalDragX) > abs(totalDragY)
                        if (horizontal && abs(totalDragX) > 90f) {
                            if (totalDragX < 0) onNext() else onPrev()
                        } else if (!horizontal && totalDragY > dismissThreshold) {
                            // Eşik geçildi: kısa haptik, kapak yerine döner ve
                            // oynatıcı morph ile kapanır.
                            if (!thresholdCrossed) haptic()
                            dismissDrag = 0f
                            onCollapse()
                        } else {
                            cancelDismiss()
                        }
                        thresholdCrossed = false
                    },
                    onDragCancel = {
                        thresholdCrossed = false
                        cancelDismiss()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDragX += dragAmount.x
                        totalDragY += dragAmount.y
                        val horizontal = abs(totalDragX) >= abs(totalDragY)
                        dismissDrag = if (!horizontal && totalDragY > 0f) {
                            rubberBand(totalDragY, dismissThreshold)
                        } else {
                            0f
                        }
                        // Parmak eşiği ilk geçtiğinde bir kez titreşim verilir.
                        val crossed = !horizontal && totalDragY > dismissThreshold
                        if (crossed && !thresholdCrossed) {
                            thresholdCrossed = true
                            haptic()
                        } else if (!crossed) {
                            thresholdCrossed = false
                        }
                    }
                )
            }
            .shadow(24.dp, shape, spotColor = Color.Black)
            .clip(shape)
    ) {
        if (vinylMode) {
            // Plak / CD modu: oluklu vinil disk, dönen merkez kapak ve pikap kolu.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = vinylAngle.value }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = this.size.minDimension / 2f
                        val c = Offset(this.size.width / 2f, this.size.height / 2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF1A1B22), Color(0xFF0A0A0E), Color(0xFF16171E))
                            ),
                            radius = r,
                            center = c,
                        )
                        // İnce ışık yansıması.
                        drawArc(
                            color = Color.White.copy(alpha = 0.08f),
                            startAngle = -35f,
                            sweepAngle = 55f,
                            useCenter = true,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f),
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.06f),
                            startAngle = 145f,
                            sweepAngle = 55f,
                            useCenter = true,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f),
                        )
                        // Vinil oluk çizgileri.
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
                    // Dönen merkez albüm kapağı etiketi.
                    AlbumArtImage(
                        audio,
                        Modifier
                            .size(size * 0.44f)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        true,
                    )
                    // Plak merkez mili.
                    Box(
                        Modifier
                            .size(14.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0A0E))
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                }
                // Pikap kolu (çalınca plağın üzerine iner, duraklatınca kalkar).
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.86f, 0.14f)
                            rotationZ = tonearmAngle
                        }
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
                    drawCircle(
                        color = Color(0xFF232530),
                        radius = 10.dp.toPx(),
                        center = pivot,
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 4.dp.toPx(),
                        center = pivot,
                    )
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
                    .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            )
        }
        // Beat-reactive dış hale: bas vuruşunda kapak/plak çevresinde parlar.
        if (!reducedMotion && !performanceMode) {
            Canvas(Modifier.fillMaxSize()) {
                val pulse = beatPulseProvider().coerceIn(0f, 1f)
                if (pulse > 0.02f) {
                    val strokeW = (2.dp.toPx() + pulse * 4.5.dp.toPx())
                    if (vinylMode) {
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                            radius = size.toPx() / 2f - strokeW / 2f,
                            style = Stroke(width = strokeW),
                            alpha = pulse * 0.62f,
                        )
                    } else {
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
                            cornerRadius = CornerRadius(26.dp.toPx()),
                            style = Stroke(width = strokeW),
                            alpha = pulse * 0.55f,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Aşağı sürüklemede lastik bant direnci.
 *
 * Eşiğe kadar kapak parmağı izler. Eşikten sonra direnç artar; kapak en fazla
 * eşiğin [MAX_RUBBER_FACTOR] katı kadar aşağı iner. Böylece kullanıcı kapatma
 * eşiğini geçtiğini hisseder ve kapak ekrandan kopmaz.
 */
private fun rubberBand(distance: Float, threshold: Float): Float {
    if (distance <= 0f) return 0f
    if (distance <= threshold) return distance
    val limit = threshold * 1.6f
    return threshold + (limit - threshold) * (1f - kotlin.math.exp(-(distance - threshold) / threshold))
}

private val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

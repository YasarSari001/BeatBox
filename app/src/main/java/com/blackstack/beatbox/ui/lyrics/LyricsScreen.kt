package com.blackstack.beatbox.ui.lyrics
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.Toast
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.ui.theme.AuroraBlack
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.auth.findActivity
import com.blackstack.beatbox.lyrics.IntroSilenceEstimator
import com.blackstack.beatbox.lyrics.LrcSerializer
import com.blackstack.beatbox.lyrics.LyricsPreferences
import com.blackstack.beatbox.lyrics.LyricsState
import com.blackstack.beatbox.lyrics.LyricsViewModel
import com.blackstack.beatbox.lyrics.SyncedLyricsLine
import com.blackstack.beatbox.playback.WaveformExtractor
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.player.PlayerBackdrop
import com.blackstack.beatbox.ui.player.PlayerBottomBar
import com.blackstack.beatbox.ui.player.MetrolistLyrics
import com.blackstack.beatbox.ui.player.PlayerPrimaryControls
import com.blackstack.beatbox.ui.player.PlayerSeekSection
import com.blackstack.beatbox.ui.player.PlayerSquareButton
import com.blackstack.beatbox.ui.player.PlayerTrackRow
import com.blackstack.beatbox.ui.components.VisualizerState

/**
 * Aurora Glass şarkı sözleri ekranı.
 *
 * Albüm kapağından türeyen bulanık bir tuval, cam üst çubuk ve alt taşıma
 * çubuğu kullanır. Aktif satır karaoke olarak renklenir; listeye dokunmak
 * otomatik kaydırmayı geçici olarak durdurur. Üst çubuktan aşağı sürüklemek
 * ekranı kapatır.
 *
 * @param durationMs Alt taşıma çubuğundaki ilerleme aralığı.
 * @param onPlayPause Verilirse alt çubukta oynat/duraklat düğmesi görünür.
 * @param onNext Verilirse alt çubukta sonraki düğmesi görünür.
 * @param onPrev Verilirse alt çubukta önceki düğmesi görünür.
 */
@Composable
fun LyricsScreen(
    audio: AudioFile,
    currentPositionMs: Long,
    isPlaying: Boolean,
    viewModel: LyricsViewModel,
    strings: Strings,
    onSeekTo: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit,
    durationMs: Long = audio.duration,
    /** Oynatıcıdaki büyüt düğmesi söz sayfasını doğrudan tam ekran açar. */
    initialFullScreen: Boolean = false,
    onPlayPause: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onPrev: (() -> Unit)? = null,
    isShuffle: Boolean = false,
    repeatMode: Int = 0,
    onShuffle: (() -> Unit)? = null,
    onRepeat: (() -> Unit)? = null,
    /** Dalga formu çubuğunu canlı genlikle besler; verilmezse boş veri kullanılır. */
    visualizerState: VisualizerState? = null,
    /** Sıra düğmesi: verilirse sıra listesini açar. */
    onOpenQueue: (() -> Unit)? = null,
    /** Uyku zamanlayıcısı: verilirse alt çubukta görünür. */
    onOpenSleepTimer: (() -> Unit)? = null
) {
    val fallbackVisualizer = remember { VisualizerState() }
    val vizState = visualizerState ?: fallbackVisualizer
    val lyricsState by viewModel.lyricsState.collectAsState()
    val currentLineIndex by viewModel.currentLineIndex.collectAsState()
    // Konum yalnızca aktif satırda okunur; 100 ms'lik güncellemeler tüm
    // listeyi yeniden çizmez.
    val positionState = rememberUpdatedState(currentPositionMs)

    var showManualSearchDialog by remember { mutableStateOf(false) }
    var searchTrackQuery by remember(audio.id) { mutableStateOf(audio.title) }
    var searchArtistQuery by remember(audio.id) {
        mutableStateOf(
            audio.artist.takeIf { it.isNotBlank() && it != "<unknown>" }.orEmpty()
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val ctx = LocalContext.current
    val prefs = remember(ctx) {
        ctx.getSharedPreferences(LyricsPreferences.PREFS_NAME, Context.MODE_PRIVATE)
    }
    var lyricsPrefs by remember { mutableStateOf(LyricsPreferences.load(prefs)) }
    var showOptions by remember { mutableStateOf(false) }
    var showShareCard by remember { mutableStateOf(false) }
    var showLineSearch by remember { mutableStateOf(false) }
    var showVersionPicker by remember { mutableStateOf(false) }
    var showTapToSync by remember { mutableStateOf(false) }
    var silenceHintDismissed by remember(audio.id) { mutableStateOf(false) }
    var suggestedIntroOffsetMs by remember(audio.id) { mutableStateOf(0L) }
    var fullScreen by remember { mutableStateOf(initialFullScreen || lyricsPrefs.fullScreen) }
    var syncOffsetMs by remember(audio.id) {
        mutableStateOf(LyricsPreferences.loadSyncOffset(prefs, audio.id))
    }
    // Uzun basılan satır için işlem sayfası (indeks ve satır birlikte tutulur;
    // aynı zaman damgalı satırlarda doğru paylaşım kartı satırı açılır).
    var lineAction by remember { mutableStateOf<Pair<Int, SyncedLyricsLine>?>(null) }
    // Paylaşım kartının açılacağı satır; null ise aktif satır kullanılır.
    var shareCardLineIndex by remember { mutableStateOf<Int?>(null) }

    // Şarkıya özel senkron kayması uygulanmış sözler.
    val baseLyrics = (lyricsState as? LyricsState.Success)?.lyrics
    val displayLyrics = remember(baseLyrics, syncOffsetMs) {
        baseLyrics?.let { shiftLyrics(it, syncOffsetMs) }
    }
    val isSyncedLyrics = remember(displayLyrics) {
        displayLyrics?.lines?.let { lines ->
            lines.size <= 1 || lines.any { it.timestampMs > 0L }
        } ?: true
    }
    LaunchedEffect(audio.id, audio.uri, durationMs) {
        val env = WaveformExtractor.load(ctx, audio.id, audio.uri, durationMs)
        suggestedIntroOffsetMs = if (env != null) {
            IntroSilenceEstimator.estimateLeadingSilenceMs(env, durationMs)
        } else 0L
    }
    val lrcExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val base = (lyricsState as? LyricsState.Success)?.lyrics
            val lrc = base?.let {
                LrcSerializer.serialize(
                    lines = it.lines.map { line -> line.timestampMs to line.text },
                    offsetMs = syncOffsetMs,
                    title = audio.title,
                    artist = audio.artist,
                    album = audio.albumName,
                )
            }.orEmpty()
            val ok = lrc.isNotBlank() && runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(lrc.toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            Toast.makeText(
                ctx,
                strings.get(if (ok) "lyrics_export_saved" else "lyrics_export_failed"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    // Kaydırılmış listeye göre aktif satır indeksi.
    val displayLineIndex = remember(displayLyrics, currentPositionMs, currentLineIndex) {
        displayLyrics?.lines?.let { findLyricsLineIndex(it, currentPositionMs) }
            ?: currentLineIndex
    }

    // Tam ekran söz modunda ekran sönmesin ve sistem çubukları gizlensin.
    val view = LocalView.current
    val activity = ctx.findActivity()
    DisposableEffect(fullScreen) {
        view.keepScreenOn = fullScreen
        val controller = activity?.let { WindowCompat.getInsetsController(it.window, view) }
        if (fullScreen) {
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            view.keepScreenOn = false
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    BackHandler {
        if (fullScreen) {
            fullScreen = false
            LyricsPreferences.saveFullscreen(prefs, false)
        } else {
            onDismiss()
        }
    }

    // Şarkı değişince sözleri getir; konum değişince aktif satırı güncelle.
    LaunchedEffect(audio.id) { viewModel.loadLyrics(audio) }
    LaunchedEffect(currentPositionMs) { viewModel.updatePlaybackPosition(currentPositionMs) }

    val latestOnSeekTo = rememberUpdatedState(onSeekTo)
    val seekTo: (Long) -> Unit = remember(viewModel) {
        { ms: Long ->
            latestOnSeekTo.value?.invoke(ms)
            viewModel.updatePlaybackPosition(ms)
        }
    }

    // Tam ekran oynatıcıyla aynı düzen: bulanık kapak, canlı sözler, şarkı
    // satırı, ilerleme çubuğu, oynatma düğmeleri ve alt kare düğmeler.
    var scrubMs by remember { mutableStateOf<Long?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(AuroraBlack)) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Metrolist söz zemini: bulanık kapak ve okunurluk için karartma.
            PlayerBackdrop(audio)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 18.dp)
            ) {
                val isLandscapeSplit = maxWidth > maxHeight && maxWidth >= 500.dp && !fullScreen

                val lyricsBody: @Composable (Modifier) -> Unit = { bodyMod ->
                    Box(
                        modifier = bodyMod,
                        contentAlignment = Alignment.Center
                    ) {
                        when (val state = lyricsState) {
                            is LyricsState.Success -> {
                                if (displayLyrics?.lines.isNullOrEmpty()) {
                                    LyricsErrorState(
                                        message = strings.get("no_lyrics_found"),
                                        strings = strings,
                                        primaryColor = primaryColor,
                                        onRetry = { viewModel.retry(audio) },
                                        onManualSearch = { showManualSearchDialog = true }
                                    )
                                } else {
                                    MetrolistLyrics(
                                        lines = displayLyrics?.lines.orEmpty(),
                                        activeIndex = displayLineIndex,
                                        positionProvider = { positionState.value },
                                        strings = strings,
                                        onSeek = { ms -> seekTo(ms) },
                                        onLongPress = { idx, line -> lineAction = idx to line },
                                        modifier = Modifier.fillMaxSize(),
                                        textSizeSp = lyricsPrefs.textSizeSp,
                                        lineSpacing = lyricsPrefs.lineSpacing,
                                        progressiveBlur = lyricsPrefs.progressiveBlur,
                                        showTranslation = lyricsPrefs.showTranslation,
                                        showRomanization = lyricsPrefs.showRomanization,
                                        glowEnabled = lyricsPrefs.glowEnabled,
                                        clickToSeek = lyricsPrefs.clickToSeek,
                                        scrollSpeed = lyricsPrefs.scrollSpeed,
                                        synced = isSyncedLyrics
                                    )
                                }
                            }

                            is LyricsState.Error -> LyricsErrorState(
                                message = state.message,
                                strings = strings,
                                primaryColor = primaryColor,
                                onRetry = { viewModel.retry(audio) },
                                onManualSearch = { showManualSearchDialog = true }
                            )

                            LyricsState.Loading, LyricsState.Idle -> LyricsLoadingState(strings)
                        }
                    }
                }

                val lyricsControls: @Composable () -> Unit = {
                    PlayerTrackRow(
                        audio = audio,
                        strings = strings,
                        onExpand = {
                            fullScreen = true
                            LyricsPreferences.saveFullscreen(prefs, true)
                        },
                        onMenu = { showOptions = true }
                    )

                    Spacer(Modifier.height(8.dp))

                    PlayerSeekSection(
                        positionProvider = { (scrubMs ?: currentPositionMs).toFloat() },
                        durationMs = durationMs,
                        audioKey = audio.id,
                        audioUri = audio.uri,
                        isPlaying = isPlaying,
                        visualizerState = vizState,
                        contentDescription = strings.get("seek_position"),
                        onScrubStart = {},
                        onScrub = { fraction ->
                            scrubMs = (fraction * durationMs).toLong()
                        },
                        onScrubFinished = { fraction ->
                            val target = (fraction * durationMs).toLong()
                            scrubMs = null
                            seekTo(target)
                        }
                    )

                    Spacer(Modifier.height(10.dp))

                    if (onPlayPause != null || onNext != null || onPrev != null) {
                        PlayerPrimaryControls(
                            isPlaying = isPlaying,
                            strings = strings,
                            onPrev = { onPrev?.invoke() },
                            onPlayPause = { onPlayPause?.invoke() },
                            onNext = { onNext?.invoke() }
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    PlayerBottomBar(
                        isShuffle = isShuffle,
                        repeatMode = repeatMode,
                        isLyricsActive = true,
                        isSleepTimerAvailable = onOpenSleepTimer != null,
                        strings = strings,
                        onQueue = {
                            if (onOpenQueue != null) onOpenQueue() else showOptions = true
                        },
                        onSleepTimer = { onOpenSleepTimer?.invoke() },
                        onShuffle = { onShuffle?.invoke() },
                        onLyrics = {
                            fullScreen = true
                            LyricsPreferences.saveFullscreen(prefs, true)
                        },
                        onRepeat = { onRepeat?.invoke() },
                        onMore = { showOptions = true }
                    )
                }

                if (isLandscapeSplit) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(top = 48.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            lyricsControls()
                        }
                        lyricsBody(Modifier.weight(0.58f).fillMaxHeight())
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        lyricsBody(Modifier.weight(1f).fillMaxWidth())

                        if (!fullScreen) {
                            Spacer(Modifier.height(4.dp))
                            lyricsControls()
                            Spacer(Modifier.height(10.dp))
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (onPlayPause != null) {
                                    PlayerSquareButton(
                                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) strings.get("pause") else strings.get("play"),
                                        onClick = { onPlayPause.invoke() }
                                    )
                                }
                                PlayerSquareButton(
                                    icon = Icons.Rounded.FullscreenExit,
                                    contentDescription = strings.get("lyrics_fullscreen_exit"),
                                    onClick = {
                                        fullScreen = false
                                        LyricsPreferences.saveFullscreen(prefs, false)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Normal modda üst çubuk: solda kaynak/senkron rozeti, sağda arama ve kapat.
            // Column'dan sonra çizilir; böylece söz listesi dokunuşu engellemez.
            if (!fullScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp, start = 18.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sourceLabel = displayLyrics?.metadata?.source?.takeIf { it.isNotBlank() }
                    if (sourceLabel != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.38f))
                                .clickable { showOptions = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = sourceLabel,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (syncOffsetMs != 0L && isSyncedLyrics) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(primaryColor.copy(alpha = 0.25f))
                                .clickable { showOptions = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%+.2fs", syncOffsetMs / 1000f),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    } else if (!silenceHintDismissed && isSyncedLyrics && suggestedIntroOffsetMs >= 800L &&
                        (baseLyrics?.lines?.firstOrNull()?.timestampMs ?: Long.MAX_VALUE) < 500L
                    ) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(primaryColor.copy(alpha = 0.28f))
                                .clickable {
                                    syncOffsetMs = suggestedIntroOffsetMs
                                    LyricsPreferences.saveSyncOffset(prefs, audio.id, suggestedIntroOffsetMs)
                                    silenceHintDismissed = true
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = strings.get("lyrics_intro_hint")
                                    .replace("%s", String.format(Locale.US, "%.1f", suggestedIntroOffsetMs / 1000f)),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!displayLyrics?.lines.isNullOrEmpty()) {
                        PlayerSquareButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = strings.get("lyrics_search_in"),
                            onClick = { showLineSearch = true },
                            size = 40.dp,
                            iconSize = 20.dp,
                            radius = 14.dp,
                            containerColor = Color.Black.copy(alpha = 0.35f)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    PlayerSquareButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = strings.get("close"),
                        onClick = onDismiss,
                        size = 40.dp,
                        iconSize = 20.dp,
                        radius = 14.dp,
                        containerColor = Color.Black.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }

    if (showShareCard) {
        val lyricLines = displayLyrics
            ?.lines
            ?.map { ShareCardLine(text = it.text, startMs = it.timestampMs) }
            .orEmpty()
        LyricsShareCardSheet(
            audio = audio,
            lines = lyricLines,
            initialLineIndex = (shareCardLineIndex ?: displayLineIndex).coerceAtLeast(0),
            strings = strings,
            onDismiss = {
                showShareCard = false
                shareCardLineIndex = null
            }
        )
    }

    if (showOptions) {
        LyricsOptionsSheet(
            strings = strings,
            prefs = prefs,
            current = lyricsPrefs,
            onPrefsChange = { lyricsPrefs = it },
            onReload = {
                showOptions = false
                viewModel.refresh(audio)
            },
            onCopy = {
                val lyrics = (lyricsState as? LyricsState.Success)?.lyrics
                val text = lyrics?.lines?.joinToString("\n") { it.text }
                if (!text.isNullOrBlank()) {
                    val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText(audio.title, text))
                    Toast.makeText(ctx, strings.get("lyrics_copied"), Toast.LENGTH_SHORT).show()
                }
                showOptions = false
            },
            onShareCard = {
                showOptions = false
                showShareCard = true
            },
            onSearchLines = {
                showOptions = false
                showLineSearch = true
            },
            onPickVersion = {
                showOptions = false
                showVersionPicker = true
            },
            onTapToSync = {
                showOptions = false
                showTapToSync = true
            },
            onExportLrc = {
                showOptions = false
                val safeName = audio.title.replace(Regex("""[\\/:*?"<>|]"""), "_").ifBlank { "lyrics" }
                lrcExportLauncher.launch("$safeName.lrc")
            },
            syncOffsetMs = syncOffsetMs,
            onSyncOffsetChange = { value ->
                syncOffsetMs = value
                LyricsPreferences.saveSyncOffset(prefs, audio.id, value)
            },
            fullScreen = fullScreen,
            onToggleFullScreen = { enabled ->
                fullScreen = enabled
                LyricsPreferences.saveFullscreen(prefs, enabled)
            },
            onDismiss = { showOptions = false }
        )
    }

    // Uzun basılan satıra dokununca çıkan işlem sayfası.
    lineAction?.let { (lineIdx, line) ->
        val artistLabel = audio.artist.takeIf { it.isNotBlank() && it != "<unknown>" }
            ?: strings.get("unknown_artist")
        LyricsLineActionSheet(
            lineText = line.text,
            strings = strings,
            onCopy = {
                val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText(audio.title, line.text))
                Toast.makeText(ctx, strings.get("lyrics_line_copied"), Toast.LENGTH_SHORT).show()
                lineAction = null
            },
            onShareText = {
                val shareBody = "\"${line.text}\"\n${audio.title} — $artistLabel\nNeuro"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareBody)
                }
                runCatching {
                    ctx.startActivity(Intent.createChooser(intent, strings.get("lyrics_share_text")))
                }
                lineAction = null
            },
            onShareCard = {
                shareCardLineIndex = lineIdx
                lineAction = null
                showShareCard = true
            },
            onDismiss = { lineAction = null }
        )
    }

    if (showVersionPicker) {
        LyricsCandidatesDialog(
            audio = audio,
            viewModel = viewModel,
            strings = strings,
            onSelect = { candidate ->
                showVersionPicker = false
                viewModel.applyCandidate(audio, candidate)
            },
            onDismiss = { showVersionPicker = false }
        )
    }

    if (showTapToSync) {
        TapToSyncDialog(
            initialLines = baseLyrics?.lines.orEmpty(),
            positionProvider = { positionState.value },
            strings = strings,
            onSave = { stamped ->
                viewModel.saveManualSyncedLyrics(audio, stamped, source = "manual")
                syncOffsetMs = 0L
                LyricsPreferences.saveSyncOffset(prefs, audio.id, 0L)
                Toast.makeText(ctx, strings.get("lyrics_tap_sync_saved"), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showTapToSync = false }
        )
    }

    if (showLineSearch) {
        val allLines = displayLyrics?.lines.orEmpty()
        LyricsLineSearchDialog(
            lines = allLines,
            strings = strings,
            accent = primaryColor,
            onSeek = { ms -> seekTo(ms) },
            onDismiss = { showLineSearch = false }
        )
    }

    if (showManualSearchDialog) {
        ManualLyricsSearchDialog(
            trackQuery = searchTrackQuery,
            artistQuery = searchArtistQuery,
            strings = strings,
            primaryColor = primaryColor,
            onTrackQueryChange = { searchTrackQuery = it },
            onArtistQueryChange = { searchArtistQuery = it },
            onDismiss = { showManualSearchDialog = false },
            onConfirm = {
                showManualSearchDialog = false
                viewModel.searchLyricsManually(searchTrackQuery, searchArtistQuery, audio.id)
            }
        )
    }
}

private const val SYNC_OFFSET_STEP_MS = 250L

/** Uzun basılan söz satırı için işlem sayfası. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsLineActionSheet(
    lineText: String,
    strings: Strings,
    onCopy: () -> Unit,
    onShareText: () -> Unit,
    onShareCard: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AuroraBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = lineText,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onCopy)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = strings.get("lyrics_copy_line"),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onShareText)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = strings.get("lyrics_share_text"),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onShareCard)
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = strings.get("lyrics_share_card_line"),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ManualLyricsSearchDialog(
    trackQuery: String,
    artistQuery: String,
    strings: Strings,
    primaryColor: Color,
    onTrackQueryChange: (String) -> Unit,
    onArtistQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.get("search"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = strings.get("cancel"),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                )
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = strings.get("manual_search"),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = trackQuery,
                    onValueChange = onTrackQueryChange,
                    label = { Text(strings.get("track_name")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryColor,
                        focusedLabelColor = primaryColor
                    )
                )
                OutlinedTextField(
                    value = artistQuery,
                    onValueChange = onArtistQueryChange,
                    label = { Text(strings.get("artist")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryColor,
                        focusedLabelColor = primaryColor
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsOptionsSheet(
    strings: Strings,
    prefs: SharedPreferences,
    current: LyricsPreferences,
    onPrefsChange: (LyricsPreferences) -> Unit,
    onReload: () -> Unit,
    onCopy: () -> Unit,
    onShareCard: () -> Unit,
    onSearchLines: () -> Unit,
    onPickVersion: () -> Unit,
    onTapToSync: () -> Unit,
    onExportLrc: () -> Unit,
    syncOffsetMs: Long,
    onSyncOffsetChange: (Long) -> Unit,
    fullScreen: Boolean,
    onToggleFullScreen: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AuroraBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = strings.get("lyrics_options"),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.get("lyrics_providers"),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            LyricsPreferences.PROVIDERS.forEach { provider ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = provider,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = provider in current.enabledProviders,
                        onCheckedChange = { checked ->
                            val updated = if (checked) {
                                current.enabledProviders + provider
                            } else {
                                current.enabledProviders - provider
                            }
                            // En az bir kaynak açık kalmalı.
                            if (updated.isNotEmpty()) {
                                LyricsPreferences.saveProviders(prefs, updated)
                                onPrefsChange(current.copy(enabledProviders = updated))
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.get("lyrics_size_hint")
                    .replace("%s", current.textSizeSp.toInt().toString()),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp
            )
            Slider(
                value = current.textSizeSp,
                onValueChange = { size ->
                    // Sürükleme sırasında hem ekran hem tercih güncellenir;
                    // "finished" anında eski composition değeri yakalanmaz.
                    LyricsPreferences.saveTextSize(prefs, size)
                    onPrefsChange(current.copy(textSizeSp = size))
                },
                valueRange = LyricsPreferences.MIN_TEXT_SIZE..LyricsPreferences.MAX_TEXT_SIZE,
                steps = 8,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            Text(
                text = strings.get("lyrics_line_spacing")
                    .replace("%s", String.format(Locale.ROOT, "%.2f", current.lineSpacing)),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp
            )
            Slider(
                value = current.lineSpacing,
                onValueChange = { value ->
                    LyricsPreferences.saveLineSpacing(prefs, value)
                    onPrefsChange(current.copy(lineSpacing = value))
                },
                valueRange = LyricsPreferences.MIN_LINE_SPACING..LyricsPreferences.MAX_LINE_SPACING,
                steps = 9,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.get("lyrics_progressive_blur"),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = current.progressiveBlur,
                    onCheckedChange = { checked ->
                        LyricsPreferences.saveProgressiveBlur(prefs, checked)
                        onPrefsChange(current.copy(progressiveBlur = checked))
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.get("lyrics_show_translation"),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = current.showTranslation,
                    onCheckedChange = { checked ->
                        LyricsPreferences.saveShowTranslation(prefs, checked)
                        onPrefsChange(current.copy(showTranslation = checked))
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.get("lyrics_show_romanization"),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = current.showRomanization,
                    onCheckedChange = { checked ->
                        LyricsPreferences.saveShowRomanization(prefs, checked)
                        onPrefsChange(current.copy(showRomanization = checked))
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.get("lyrics_glow"),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = current.glowEnabled,
                    onCheckedChange = { checked ->
                        LyricsPreferences.saveGlow(prefs, checked)
                        onPrefsChange(current.copy(glowEnabled = checked))
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.get("lyrics_click_seek"),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = current.clickToSeek,
                    onCheckedChange = { checked ->
                        LyricsPreferences.saveClickToSeek(prefs, checked)
                        onPrefsChange(current.copy(clickToSeek = checked))
                    }
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.get("lyrics_scroll_speed")
                    .replace("%s", String.format(Locale.ROOT, "%.1f", current.scrollSpeed)),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp
            )
            Slider(
                value = current.scrollSpeed,
                onValueChange = { speed ->
                    LyricsPreferences.saveScrollSpeed(prefs, speed)
                    onPrefsChange(current.copy(scrollSpeed = speed))
                },
                valueRange = LyricsPreferences.MIN_SCROLL_SPEED..LyricsPreferences.MAX_SCROLL_SPEED,
                steps = 2,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            Spacer(Modifier.height(8.dp))
            // Söz senkronu: şarkıya özel kayma, cihazda saklanır.
            Text(
                text = strings.get("lyrics_sync_title"),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = strings.get("lyrics_sync_hint"),
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onSyncOffsetChange(syncOffsetMs - SYNC_OFFSET_STEP_MS) },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("-0,25", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSyncOffsetChange(syncOffsetMs - 100L) },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("-0,10", fontSize = 11.sp, maxLines = 1)
                }
                Text(
                    text = strings.get("lyrics_sync_value")
                        .replace("%s", String.format(java.util.Locale.US, "%+.2f", syncOffsetMs / 1000f)),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedButton(
                    onClick = { onSyncOffsetChange(syncOffsetMs + 100L) },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+0,10", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSyncOffsetChange(syncOffsetMs + SYNC_OFFSET_STEP_MS) },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+0,25", fontSize = 11.sp, maxLines = 1)
                }
            }
            if (syncOffsetMs != 0L) {
                TextButton(
                    onClick = { onSyncOffsetChange(0L) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(strings.get("lyrics_sync_reset"), fontSize = 12.sp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.get("lyrics_fullscreen"),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = fullScreen,
                    onCheckedChange = onToggleFullScreen
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReload,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("lyrics_reload"), fontSize = 12.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("lyrics_copy"), fontSize = 12.sp, maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onShareCard,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("share_card_title"), fontSize = 12.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSearchLines,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("lyrics_search_in"), fontSize = 12.sp, maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickVersion,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("lyrics_pick_version"), fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onTapToSync,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("lyrics_tap_sync"), fontSize = 11.sp, maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onExportLrc,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.SaveAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(strings.get("lyrics_export_lrc"), fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

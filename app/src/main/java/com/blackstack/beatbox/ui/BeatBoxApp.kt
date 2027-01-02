package com.blackstack.beatbox.ui
import android.Manifest
import android.app.Activity
import android.content.Context
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.core.content.edit
import com.blackstack.beatbox.ui.components.AuroraBackground
import com.blackstack.beatbox.ui.components.BeatBoxOverlayState
import com.blackstack.beatbox.ui.components.BeatBoxOverlays
import com.blackstack.beatbox.ui.components.BeatBoxScaffold
import com.blackstack.beatbox.ui.components.BeatBoxSkeleton
import com.blackstack.beatbox.ui.components.BeatBoxTabContent
import com.blackstack.beatbox.ui.components.MicroToastHost
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.components.SplashScreen
import com.blackstack.beatbox.ui.components.nextSongInQueue
import com.blackstack.beatbox.ui.components.previousSongInQueue
import com.blackstack.beatbox.ui.components.weightedShuffleNext
import com.blackstack.beatbox.ui.theme.ThemeConfig
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.MainActivity
import com.blackstack.beatbox.ui.components.OnboardingScreen
import com.blackstack.beatbox.ui.components.PermissionScreen
import com.blackstack.beatbox.library.RequestLegacyWritePermission
import com.blackstack.beatbox.SortOption
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.library.hasAudioPermission
import com.blackstack.beatbox.library.rememberLibraryState
import com.blackstack.beatbox.library.requiredAudioPermissions
import com.blackstack.beatbox.listentogether.ListenTogetherManager
import com.blackstack.beatbox.listentogether.ListenTogetherRole
import com.blackstack.beatbox.playback.restoreSession
import com.blackstack.beatbox.ui.components.updateSongStats
import com.blackstack.beatbox.performance.DevicePerformance
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BeatBoxApp(
    player: MainActivity,
    themeConfig: ThemeConfig,
    strings: Strings,
    currentLang: AppLanguage,
    visualizerState: VisualizerState,
    onThemeConfigChange: (ThemeConfig) -> Unit,
    onLangChange: (AppLanguage) -> Unit
) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE) }
    val overlays = remember { BeatBoxOverlayState() }
    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember { mutableStateOf(prefs.getBoolean("first_launch", true)) }

    if (showSplash) { SplashScreen(strings) { showSplash = false }; return }
    var hasPermission by remember { mutableStateOf(hasAudioPermission(ctx)) }
    RequestLegacyWritePermission(hasPermission)
    // Tempo görselleştirme anahtarı; mikrofon geri çağrısı da bunu açar.
    // Cihaz sınıfından gelen otomatik performans modu da dikkate alınır.
    var tempoViz by remember {
        mutableStateOf(
            prefs.getBoolean("tempo_visualization", true) &&
            !DevicePerformance.isEnabled(ctx)
        )
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "tempo_visualization" || key == "performance_mode") {
                tempoViz = sp.getBoolean("tempo_visualization", true) && !DevicePerformance.isEnabled(ctx)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        // Only the audio library permission gates the app. Denying the
        // notification permission must not lock the user out of their music.
        val audioGranted = perms.entries.any { (permission, granted) ->
            granted && (permission == Manifest.permission.READ_MEDIA_AUDIO ||
                permission == Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (audioGranted) hasPermission = true
    }

    // The microphone is only used by the waveform visualiser, so it is
    // requested on demand instead of being bundled into the startup request.
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            prefs.edit { putBoolean("tempo_visualization", true) }
            tempoViz = true
        }
    }

    if (showOnboarding) {
        OnboardingScreen(
            strings = strings,
            currentLang = currentLang,
            onLangChange = onLangChange,
            themeConfig = themeConfig,
            onThemeConfigChange = onThemeConfigChange,
            prefs = prefs,
            tempoViz = tempoViz,
            onTempoVizChange = { tempoViz = it },
        ) {
            showOnboarding = false
            prefs.edit { putBoolean("first_launch", false) }
            if (!hasPermission) {
                permLauncher.launch(requiredAudioPermissions())
            }
        }
        return
    }

    // Kütüphane açılışta önbellekten anında gelir; MediaStore yalnızca
    // kullanıcı yenilediğinde veya filtre ayarları değiştiğinde taranır.
    val library = rememberLibraryState(ctx)
    val allAudioList = library.songs
    val availableFolders = library.folders
    val isLoading = library.isLoading
    val isRefreshing = library.isRefreshing

    var selectedFolders by remember { mutableStateOf(player.loadSelectedFolders()) }
    var minDurationSeconds by remember { mutableIntStateOf(player.loadMinDurationSetting()) }

    LaunchedEffect(hasPermission, selectedFolders, minDurationSeconds) {
        library.initialize(hasPermission, selectedFolders, minDurationSeconds)
    }

    // Etiket düzenlendikten sonra kitaplık yeniden taranır.
    LaunchedEffect(player.libraryRefreshTick) {
        if (player.libraryRefreshTick > 0) library.refresh(selectedFolders, minDurationSeconds)
    }

    var playlists by remember { mutableStateOf(player.loadPlaylists()) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Home, 1=Playlists, 2=Library
    // Mini oynatıcı kapağının görünürken ölçülen konumu. Oynatıcı açılırken
    // bu değer dondurulur; böylece morph her zaman doğru noktadan başlar.
    var miniArtBounds by remember { mutableStateOf<Rect?>(null) }
    var heroSourceBounds by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(overlays.showPlayer) {
        if (!overlays.showPlayer) heroSourceBounds = null
    }
    var currentPlaylist by remember { mutableStateOf<List<AudioFile>>(emptyList()) }
    var currentAudio by player.currentAudio
    var isPlaying by player.isPlaying

    // Kitaplık veya çevrim içi bilgiler güncellendiğinde çalan şarkıyı ve
    // kuyruğu aynı zenginleştirilmiş meta verilerle tazele. Etiket geçişi
    // kitaplığı 25'lik parçalarla yenilediği için her parçada O(n) harita
    // kurmak yerine değişiklikler kısa bir gecikmeyle birleştirilir; ayrıca
    // değer gerçekten değişmedikçe durum atanmaz.
    LaunchedEffect(allAudioList) {
        delay(150)
        val audio = currentAudio
        val playlist = currentPlaylist
        if (audio == null && playlist.isEmpty()) return@LaunchedEffect
        val byId = allAudioList.associateBy { it.id }
        audio?.let { byId[it.id] }?.let { fresh ->
            if (fresh != audio) currentAudio = fresh
        }
        if (playlist.isNotEmpty()) {
            val refreshed = playlist.map { byId[it.id] ?: it }
            if (refreshed != playlist) currentPlaylist = refreshed
        }
    }

    var isShuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var isHomeSearchActive by remember { mutableStateOf(false) }
    val ltState by ListenTogetherManager.uiState.collectAsState()
    var currentEQPreset by remember { mutableStateOf(player.getCurrentEQPreset()) }
    var animationDirection by remember { mutableIntStateOf(1) }
    var sortOption by remember { mutableStateOf(SortOption.DATE) }
    var favoriteIds by remember { mutableStateOf(player.getFavorites()) }
    // Şarkı puanları; FullScreenPlayer'da puan değişince yeniden okunur.
    val ratings = remember(player.ratingsVersion) {
        com.blackstack.beatbox.library.SongRatings.load(prefs)
    }
    var userProfile by remember(strings.lang) { mutableStateOf(restoreSession(prefs, ctx, strings)) }

    val avatarIcons = listOf(
        Icons.Rounded.Person,
        Icons.Rounded.Face,
        Icons.Rounded.Psychology,
        Icons.Rounded.Mood,
        Icons.Rounded.Star,
        Icons.Rounded.MusicNote
    )

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                searchQuery = spokenText
            }
        }
    }

    // Tercih dosyasındaki çalma sayaçları (ağırlıklı karışık çalma için).
    val loadPlayCounts: () -> Map<Long, Int> = {
        prefs.all.entries
            .filter { it.key.startsWith("stats_count_") }
            .mapNotNull { e ->
                val id = e.key.removePrefix("stats_count_").toLongOrNull() ?: return@mapNotNull null
                id to ((e.value as? Number)?.toInt() ?: 0)
            }
            .toMap()
    }

    val playNext: () -> Unit = {
        val listToUse = when {
            currentPlaylist.size > 1 -> currentPlaylist
            allAudioList.isNotEmpty() -> allAudioList
            else -> currentPlaylist
        }
        // Tercih her seferinde okunur; ayar değişince eski değer kalmaz.
        val next = if (isShuffle && prefs.getBoolean("shuffle_least_played", false)) {
            weightedShuffleNext(listToUse, currentAudio?.id, loadPlayCounts())
        } else {
            nextSongInQueue(listToUse, currentAudio?.id, isShuffle)
        }
        next?.let { next ->
            animationDirection = 1
            currentAudio = next
            player.playAudio(next, restartIfSame = true)
        }
    }

    val playPrev: () -> Unit = {
        val listToUse = when {
            currentPlaylist.size > 1 -> currentPlaylist
            allAudioList.isNotEmpty() -> allAudioList
            else -> currentPlaylist
        }
        val prev = if (isShuffle && prefs.getBoolean("shuffle_least_played", false)) {
            weightedShuffleNext(listToUse, currentAudio?.id, loadPlayCounts())
        } else {
            previousSongInQueue(listToUse, currentAudio?.id, isShuffle)
        }
        prev?.let { prev ->
            animationDirection = -1
            currentAudio = prev
            player.playAudio(prev, restartIfSame = true)
        }
    }

    val togglePlayPause: () -> Unit = { currentAudio?.let { if (isPlaying) player.pauseAudio(it) else player.resumeAudio(it) } }

    player.onSongComplete = {
        animationDirection = 1
        if (repeatMode == 2) {
            // Repeat One: replay current track from start
            currentAudio?.let { player.playAudio(it, restartIfSame = true) }
        } else {
            playNext()
        }
    }
    player.onNaturalSongEnd = {
        if (player.sleepAfterCurrentSong) {
            player.cancelSleepTimer()
            player.pauseAudio(currentAudio)
            player.seekTo(0)
            Toast.makeText(ctx, strings.get("sleep_after_song_done"), Toast.LENGTH_SHORT).show()
        } else {
            player.onSongComplete?.invoke()
        }
    }
    player.uiActionPlayNext = playNext; player.uiActionPlayPrev = playPrev; player.uiActionPlayPause = togglePlayPause

    // Aktivite arka plandan silinse bile servisin sonraki/önceki parçayı seçebilmesi için kuyruğu eşitle.
    LaunchedEffect(currentPlaylist, allAudioList, isShuffle, repeatMode) {
        val listToUse = if (currentPlaylist.isNotEmpty()) currentPlaylist else allAudioList
        player.syncPlaybackQueue(listToUse, isShuffle, repeatMode)
    }

    // Birlikte Dinle: yayıncı cihaz değişiklikleri, anlık ileri/geri sarmaları (~1 sn) ve 4 sn kalp atışını tüm dünyaya aktarır.
    LaunchedEffect(ltState.role, ltState.roomCode, currentAudio?.id, isPlaying) {
        if (ltState.role != ListenTogetherRole.HOST || currentAudio == null) return@LaunchedEffect
        var lastPublishedPosMs = player.getCurrentPosition().toLong()
        var lastPublishedAtMs = System.currentTimeMillis()
        ListenTogetherManager.publishHostPlayback(
            context = ctx,
            audio = currentAudio,
            isPlaying = isPlaying,
            positionMs = lastPublishedPosMs,
            forceTrackMeta = false,
        )
        while (true) {
            delay(1_000L)
            val audioNow = currentAudio ?: break
            val nowMs = System.currentTimeMillis()
            val posNowMs = player.getCurrentPosition().toLong()
            val elapsedMs = (nowMs - lastPublishedAtMs).coerceAtLeast(0L)
            val expectedPosMs = if (isPlaying) lastPublishedPosMs + elapsedMs else lastPublishedPosMs
            val jumped = kotlin.math.abs(posNowMs - expectedPosMs) > 1_500L
            if (jumped || elapsedMs >= 4_000L) {
                lastPublishedPosMs = posNowMs
                lastPublishedAtMs = nowMs
                ListenTogetherManager.publishHostPlayback(
                    context = ctx,
                    audio = audioNow,
                    isPlaying = isPlaying,
                    positionMs = posNowMs,
                    forceTrackMeta = false,
                )
            }
        }
    }

    BackHandler(isHomeSearchActive && selectedTab == 0 && !overlays.hasFullScreenOverlay) {
        isHomeSearchActive = false
        searchQuery = ""
    }
    BackHandler(overlays.hasFullScreenOverlay) { overlays.closeTopmost() }

    // Menü ve ekran geçişlerinde kısa titreşim. Tek noktadan dinlenir:
    // hangi katman açılırsa açılsın (oynatıcı, sözler, ayarlar, diyaloglar)
    // kullanıcı aynı geri bildirimi alır.
    val navHaptic = rememberNavigationHaptic()
    LaunchedEffect(overlays) {
        snapshotFlow { overlays.navigationKey() }
            .distinctUntilChanged()
            .collect { key -> if (key.isNotEmpty()) navHaptic() }
    }

    var compactTopBarVisible by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        AuroraBackground(Modifier.fillMaxSize()) {
            // Tam ekran katman açıkken alttaki scaffold TalkBack tarafından
            // odaklanmaz; aksi halde görünmeyen üst çubuk okunabilir.
            Box(
                modifier = if (
                    overlays.playlistDetail != null ||
                    overlays.showPlayer ||
                    overlays.showSettings
                ) {
                    Modifier.clearAndSetSemantics { }
                } else {
                    Modifier
                }
            ) {
                BeatBoxScaffold(
                    player = player,
                    strings = strings,
                    ctx = ctx,
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        if (tab != selectedTab) {
                            navHaptic()
                            isHomeSearchActive = false
                            selectedTab = tab
                        }
                    },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    sortOption = sortOption,
                    onSortOptionChange = { sortOption = it },
                    speechLauncher = speechLauncher,
                    tempoViz = tempoViz,
                    isPlaying = isPlaying,
                    visualizerState = visualizerState,
                    userProfile = userProfile,
                    avatarIcons = avatarIcons,
                    currentAudio = currentAudio,
                    showPlayer = overlays.showPlayer,
                    showFab = selectedTab == 1 && !overlays.showPlayer && overlays.playlistDetail == null,
                    onPlayPause = togglePlayPause,
                    onNext = playNext,
                    onPrev = playPrev,
                    onOpenPlayer = {
                        heroSourceBounds = miniArtBounds
                        overlays.showPlayer = true
                    },
                    onCreatePlaylist = { overlays.showCreatePlaylist = true },
                    onOpenEQ = { overlays.showEQ = true },
                    onOpenSleepTimer = { overlays.showSleepTimer = true },
                    onProfileClick = { if (userProfile.isLoggedIn) overlays.showProfile = true else overlays.showAuth = true },
                    onOpenSettings = { overlays.showSettings = true },
                    isHomeSearchActive = isHomeSearchActive,
                    onToggleHomeSearch = {
                        if (isHomeSearchActive) {
                            isHomeSearchActive = false
                            searchQuery = ""
                        } else {
                            isHomeSearchActive = true
                        }
                    },
                    onOpenListenTogether = { overlays.showListenTogether = true },
                    listenTogetherActive = ltState.isActive,
                    listenTogetherCount = ltState.participants.size,
                    transparentTopBar = selectedTab == 0,
                    showCompactTopBar = selectedTab == 0 && compactTopBarVisible,
                    onCompactProfileClick = { if (userProfile.isLoggedIn) overlays.showProfile = true else overlays.showAuth = true },
                    onCompactSettingsClick = { overlays.showSettings = true },
                    onMiniArtBoundsChange = { miniArtBounds = it }
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        if (!hasPermission) {
                            PermissionScreen(strings) {
                                permLauncher.launch(requiredAudioPermissions())
                            }
                        } else if (isLoading && allAudioList.isEmpty()) {
                            BeatBoxSkeleton(Modifier.fillMaxSize())
                        } else {
                            BeatBoxTabContent(
                                selectedTab = selectedTab,
                                allAudioList = allAudioList,
                                favoriteIds = favoriteIds,
                                ratings = ratings,
                                playlists = playlists,
                                currentAudio = currentAudio,
                                currentPlaylist = currentPlaylist,
                                isPlaying = isPlaying,
                                searchQuery = searchQuery,
                                sortOption = sortOption,
                                visualizerState = visualizerState,
                                strings = strings,
                                ctx = ctx,
                                prefs = prefs,
                                player = player,
                                overlays = overlays,
                                onCurrentPlaylistChange = { currentPlaylist = it },
                                onCurrentAudioChange = { currentAudio = it },
                                onFavoriteIdsChange = { favoriteIds = it },
                                onPlaylistsChange = { list ->
                                    playlists = list
                                    player.savePlaylists(list)
                                },
                                onHomeCompactBarVisibleChange = { compactTopBarVisible = it },
                                isHomeSearchActive = isHomeSearchActive,
                                onRefresh = { library.refresh() },
                                isRefreshing = isRefreshing
                            )
                        }
                    }
                }
            }

        BeatBoxOverlays(
            overlays = overlays,
            player = player,
            strings = strings,
            ctx = ctx,
            prefs = prefs,
            allAudioList = allAudioList,
            playlists = playlists,
            selectedFolders = selectedFolders,
            availableFolders = availableFolders,
            themeConfig = themeConfig,
            currentLang = currentLang,
            onThemeConfigChange = onThemeConfigChange,
            onLangChange = onLangChange,
            tempoViz = tempoViz,
            onTempoVizChange = { tempoViz = it },
            micLauncher = micLauncher,
            userProfile = userProfile,
            onUserProfileChange = { userProfile = it },
            avatarIcons = avatarIcons,
            currentAudio = currentAudio,
            currentPlaylist = currentPlaylist,
            isPlaying = isPlaying,
            isShuffle = isShuffle,
            repeatMode = repeatMode,
            animationDirection = animationDirection,
            favoriteIds = favoriteIds,
            currentEQPreset = currentEQPreset,
            onEQPresetChange = { preset ->
                currentEQPreset = preset
                overlays.showToast(strings.getEQPresetLabel(preset), Icons.Rounded.Equalizer)
            },
            visualizerState = visualizerState,
            heroSourceBounds = heroSourceBounds,
            onPlayPause = togglePlayPause,
            onNext = playNext,
            onPrev = playPrev,
            onShuffleToggle = {
                isShuffle = !isShuffle
                val msg = if (isShuffle) strings.get("shuffle_on") else strings.get("shuffle_off")
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
            },
            onRepeatCycle = {
                repeatMode = (repeatMode + 1) % 3
                val msg = when (repeatMode) {
                    1 -> strings.get("repeat_all")
                    2 -> strings.get("repeat_one")
                    else -> strings.get("repeat_off")
                }
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
            },
            onCurrentPlaylistChange = { currentPlaylist = it },
            onSelectFromQueue = { song ->
                currentAudio = song
                player.playAudio(song)
                updateSongStats(prefs, song)
            },
            onToggleFavorite = { a ->
                player.toggleFavorite(a.id)
                val favorites = player.getFavorites()
                favoriteIds = favorites
                val nowFavorite = favorites.contains(a.id.toString())
                overlays.showToast(
                    strings.get(if (nowFavorite) "add_to_favorites" else "remove_from_favorites"),
                    if (nowFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
                )
            },
            onPlaylistsChange = { list -> playlists = list; player.savePlaylists(list) },
            onAddToPlaylist = { playlist, song ->
                playlist.songIds.add(song.id)
                player.savePlaylists(playlists)
                overlays.showToast(strings.get("added_to_playlist"), Icons.AutoMirrored.Rounded.PlaylistAdd)
            },
            onSelectedFoldersChange = { folders ->
                selectedFolders = folders
                player.saveSelectedFolders(folders)
            },
            onReloadLibrary = {
                // Ayarlar değişmiş olabilir; filtreleri yeniden okuyup tara.
                val minDuration = player.loadMinDurationSetting()
                if (minDuration != minDurationSeconds) {
                    // LaunchedEffect yeni süreyle taramayı başlatır.
                    minDurationSeconds = minDuration
                } else {
                    library.refresh(selectedFolders, minDuration)
                }
            },
            onDeleteSong = { song ->
                if (player.deleteSong(song)) {
                    library.removeSong(song.id)
                    favoriteIds = player.getFavorites()
                }
            },
            onPlaySong = { song, list ->
                if (currentPlaylist != list) currentPlaylist = list
                currentAudio = song
                player.playAudio(song)
            },
            onPlayPlaylist = { songs ->
                currentPlaylist = songs
                currentAudio = songs.first()
                player.playAudio(songs.first())
                updateSongStats(prefs, songs.first())
            },
            onAddToQueue = { songs ->
                // Mevcut sıranın sonuna eklenir; aynı şarkı iki kez girmez.
                currentPlaylist = (currentPlaylist + songs).distinctBy { it.id }
                Toast.makeText(ctx, strings.get("stats_add_queue"), Toast.LENGTH_SHORT).show()
            },
            onUpdateSongStats = { updateSongStats(prefs, it) }
        )

        // Mikro bildirim tüm katmanların üstünde görünür.
        MicroToastHost(
            state = overlays,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 118.dp)
        )
    }
}
}


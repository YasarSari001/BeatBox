package com.blackstack.beatbox.ui.components

import com.blackstack.beatbox.*
import com.blackstack.beatbox.auth.signOutFirebase
import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import com.blackstack.beatbox.ui.dialogs.AddToPlaylistDialog
import com.blackstack.beatbox.ui.dialogs.CreatePlaylistDialog
import com.blackstack.beatbox.ui.dialogs.DeleteSongDialog
import com.blackstack.beatbox.ui.dialogs.EQDialog
import com.blackstack.beatbox.ui.dialogs.EditPlaylistDialog
import com.blackstack.beatbox.ui.dialogs.FolderDialog
import com.blackstack.beatbox.ui.dialogs.HistoryDialog
import com.blackstack.beatbox.ui.dialogs.SleepTimerDialog
import com.blackstack.beatbox.ui.dialogs.WrappedDialog
import com.blackstack.beatbox.ui.player.FullScreenPlayer
import com.blackstack.beatbox.ui.player.PlaylistDetailScreen
import com.blackstack.beatbox.ui.settings.SettingsScreen
import com.blackstack.beatbox.ui.theme.ThemeConfig
import com.blackstack.beatbox.auth.AuthDialog
import com.blackstack.beatbox.auth.ProfileDialog
import com.blackstack.beatbox.listentogether.ListenTogetherSheet
import com.blackstack.beatbox.playback.mergeSessionProfile

/**
 * Scaffold'un üzerine açılan tüm ekran ve diyaloglar.
 *
 * Görünürlük [overlays] içinde tutulur; veri ve eylemler uygulama kabuğundan
 * parametre olarak gelir. Böylece `BeatBoxApp` yalnızca durum makinesi olarak
 * kalır ve bu dosya bağımsız olarak geliştirilebilir.
 */
@Composable
fun BeatBoxOverlays(
    overlays: BeatBoxOverlayState,
    player: MainActivity,
    strings: Strings,
    ctx: Context,
    prefs: SharedPreferences,
    allAudioList: List<AudioFile>,
    playlists: List<Playlist>,
    selectedFolders: Set<String>,
    availableFolders: List<String>,
    themeConfig: ThemeConfig,
    currentLang: AppLanguage,
    onThemeConfigChange: (ThemeConfig) -> Unit,
    onLangChange: (AppLanguage) -> Unit,
    tempoViz: Boolean,
    onTempoVizChange: (Boolean) -> Unit,
    micLauncher: ActivityResultLauncher<String>,
    userProfile: UserProfile,
    onUserProfileChange: (UserProfile) -> Unit,
    avatarIcons: List<ImageVector>,
    currentAudio: AudioFile?,
    currentPlaylist: List<AudioFile>,
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    animationDirection: Int,
    favoriteIds: Set<String>,
    currentEQPreset: EQPreset,
    onEQPresetChange: (EQPreset) -> Unit,
    visualizerState: VisualizerState,
    heroSourceBounds: Rect?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatCycle: () -> Unit,
    onSelectFromQueue: (AudioFile) -> Unit,
    onCurrentPlaylistChange: (List<AudioFile>) -> Unit = {},
    onToggleFavorite: (AudioFile) -> Unit,
    onPlaylistsChange: (List<Playlist>) -> Unit,
    onAddToPlaylist: (Playlist, AudioFile) -> Unit,
    onSelectedFoldersChange: (Set<String>) -> Unit,
    onReloadLibrary: () -> Unit,
    onDeleteSong: (AudioFile) -> Unit,
    onPlaySong: (AudioFile, List<AudioFile>) -> Unit,
    onPlayPlaylist: (List<AudioFile>) -> Unit,
    onAddToQueue: (List<AudioFile>) -> Unit,
    onUpdateSongStats: (AudioFile) -> Unit,
) {
        // Settings Screen
        AnimatedVisibility(
            overlays.showSettings,
            enter = slideInHorizontally(tween(320, easing = BeatBoxMotion.ExpressiveEasing)) { it / 2 } +
                scaleIn(initialScale = 0.96f, animationSpec = tween(320, easing = BeatBoxMotion.ExpressiveEasing)) +
                fadeIn(tween(240)),
            exit = slideOutHorizontally(tween(240, easing = BeatBoxMotion.StandardEasing)) { it / 2 } +
                scaleOut(targetScale = 0.97f, animationSpec = tween(240)) +
                fadeOut(tween(180))
        ) {
            SettingsScreen(
                strings = strings,
                userProfile = userProfile,
                avatarIcons = avatarIcons,
                themeConfig = themeConfig,
                currentLang = currentLang,
                onThemeConfigChange = onThemeConfigChange,
                onLangChange = onLangChange,
                tempoViz = tempoViz,
                onTempoVizChange = onTempoVizChange,
                prefs = prefs,
                ctx = ctx,
                player = player,
                micLauncher = micLauncher,
                onProfileClick = { if (userProfile.isLoggedIn) overlays.showProfile = true else overlays.showAuth = true },
                onOpenFolderDialog = { overlays.showFolder = true },
                onOpenWrappedDialog = { overlays.showWrapped = true },
                onOpenHistoryDialog = { overlays.showHistory = true },
                onOpenListenTogether = { overlays.showListenTogether = true },
                onOpenEQ = { overlays.showEQ = true },
                onOpenSetupWizard = { overlays.showSetupWizard = true },
                onClose = { overlays.showSettings = false },
                allSongs = allAudioList
            )
        }

        // EQ Menu Dialog - 10-Band Audio Studio + AutoEQ
        if (overlays.showEQ) {
            val savedGains = remember { player.loadCustomEQGains() }
            val initialDsp = remember { player.loadDspConfig() }
            val activeDevice = remember(strings) { player.getActiveOutputDevice(strings) }
            val hasProfile = remember(activeDevice.key) { player.hasDeviceEqProfile(activeDevice.key) }
            var autoEqEnabled by remember { mutableStateOf(player.isAutoEqEnabled()) }
            EQDialog(
                strings = strings,
                currentEQPreset = currentEQPreset,
                visualizerState = visualizerState,
                customLowDb = savedGains.first,
                customMidDb = savedGains.second,
                customHighDb = savedGains.third,
                dspConfig = initialDsp,
                onDspConfigChange = { cfg ->
                    player.applyDspConfig(cfg)
                    onEQPresetChange(cfg.preset)
                },
                activeDevice = activeDevice,
                deviceHasSavedProfile = hasProfile,
                autoEqEnabled = autoEqEnabled,
                onAutoEqToggle = { enabled ->
                    autoEqEnabled = enabled
                    player.setAutoEqEnabled(enabled)
                },
                onSaveForDevice = { cfg ->
                    player.saveDeviceEqProfile(activeDevice.key, cfg)
                },
                spatialConfig = player.loadSpatialConfig(),
                onSpatialConfigChange = { cfg ->
                    player.applySpatialConfig(cfg)
                },
                onCustomGainsChange = { low, mid, high ->
                    player.setCustomEQGains(low, mid, high)
                    onEQPresetChange(EQPreset.CUSTOM)
                },
                onPresetSelected = { preset ->
                    player.setEQPreset(preset)
                    onEQPresetChange(preset)
                },
                onDismiss = { overlays.showEQ = false }
            )
        }

        // Playlist View (kapanış animasyonunda son içerik korunur)
        var lastPlaylistDetail by remember { mutableStateOf<Playlist?>(null) }
        if (overlays.playlistDetail != null) lastPlaylistDetail = overlays.playlistDetail
        AnimatedVisibility(
            visible = overlays.playlistDetail != null,
            enter = slideInHorizontally(tween(320, easing = BeatBoxMotion.ExpressiveEasing)) { it / 3 } +
                scaleIn(initialScale = 0.96f, animationSpec = tween(320, easing = BeatBoxMotion.ExpressiveEasing)) +
                fadeIn(tween(240)),
            exit = slideOutHorizontally(tween(220, easing = BeatBoxMotion.StandardEasing)) { it / 3 } +
                scaleOut(targetScale = 0.97f, animationSpec = tween(220)) +
                fadeOut(tween(180))
        ) {
            lastPlaylistDetail?.let { pl ->
                PlaylistDetailScreen(
                    playlist = pl,
                    allAudioList = allAudioList,
                    strings = strings,
                    currentAudioId = currentAudio?.id,
                    isPlaying = isPlaying,
                    favoriteIds = favoriteIds,
                    onBack = { overlays.playlistDetail = null },
                    onPlayAll = { songs ->
                        onPlayPlaylist(songs)
                        overlays.showPlayer = true
                    },
                    onFavClick = { a -> onToggleFavorite(a) },
                    onDelete = { overlays.songToDelete = it; overlays.showDelete = true },
                    onSongClick = { a, songs -> onPlaySong(a, songs) }
                )
            }
        }

        // Full Screen Player
        AnimatedVisibility(
            overlays.showPlayer,
            enter = slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(animationSpec = tween(300)),
            exit = slideOutVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { it } + fadeOut(animationSpec = tween(200))
        ) {
            currentAudio?.let { a ->
                FullScreenPlayer(
                    player = player,
                    a = a,
                    isPlaying = isPlaying,
                    isShuffle = isShuffle,
                    repeatMode = repeatMode,
                    animDir = animationDirection,
                    strings = strings,
                    isFav = favoriteIds.contains(a.id.toString()),
                    onToggleFav = { onToggleFavorite(a) },
                    onCollapse = { overlays.showPlayer = false },
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrev = onPrev,
                    onShuffle = onShuffleToggle,
                    onRepeat = onRepeatCycle,
                    onAdd = { overlays.showAddToPlaylist = true },
                    currentPlaylist = currentPlaylist,
                    onSelectFromQueue = onSelectFromQueue,
                    onQueueChange = onCurrentPlaylistChange,
                    onOpenEQ = { overlays.showEQ = true },
                    onOpenSleepTimer = { overlays.showSleepTimer = true },
                    onOpenListenTogether = { overlays.showListenTogether = true },
                    visualizerState = visualizerState,
                    heroSourceBounds = heroSourceBounds
                )
            }
        }

        // Worldwide Listen Together Sheet
        if (overlays.showListenTogether) {
            ListenTogetherSheet(
                strings = strings,
                currentAudio = currentAudio,
                isPlaying = isPlaying,
                positionMs = player.getCurrentPosition().toLong(),
                defaultDisplayName = userProfile.displayName.ifBlank { "Neuro" },
                allAudioList = allAudioList,
                onPlayLocal = { song, posMs, playNow ->
                    onPlaySong(song, allAudioList)
                    if (posMs > 0L) player.seekTo(posMs.toInt())
                    if (!playNow) player.pauseAudio(song)
                },
                onPauseLocal = { player.pauseAudio(currentAudio) },
                onControlLocal = { playNow, targetMs, forceSeek ->
                    if (forceSeek) player.seekTo(targetMs.toInt())
                    if (playNow && !isPlaying) {
                        player.resumeAudio(currentAudio)
                    } else if (!playNow && isPlaying) {
                        player.pauseAudio(currentAudio)
                    }
                },
                getLocalPositionMs = { player.getCurrentPosition().toLong() },
                onDismiss = { overlays.showListenTogether = false },
            )
        }

        // Re-openable Personalization Wizard from Settings
        if (overlays.showSetupWizard) {
            OnboardingScreen(
                strings = strings,
                currentLang = currentLang,
                onLangChange = onLangChange,
                themeConfig = themeConfig,
                onThemeConfigChange = onThemeConfigChange,
                prefs = prefs,
                tempoViz = tempoViz,
                onTempoVizChange = onTempoVizChange,
                onFinish = { overlays.showSetupWizard = false },
            )
        }

        // Create Playlist Dialog - Modern & Sweet Design
        if (overlays.showCreatePlaylist) {
            CreatePlaylistDialog(
                strings = strings,
                onCreate = { name -> onPlaylistsChange(playlists + Playlist(name = name)) },
                onDismiss = { overlays.showCreatePlaylist = false }
            )
        }

        // Edit Playlist Dialog
        overlays.editPlaylist?.let { playlist ->
            EditPlaylistDialog(
                strings = strings,
                playlist = playlist,
                onRename = { name ->
                    onPlaylistsChange(
                        playlists.map { p -> if (p.id == playlist.id) p.copy(name = name) else p }
                    )
                },
                onDismiss = { overlays.editPlaylist = null }
            )
        }

        // Add to Playlist Dialog
        if (overlays.showAddToPlaylist && currentAudio != null) {
            AddToPlaylistDialog(
                strings = strings,
                playlists = playlists,
                song = currentAudio!!,
                onAdd = { playlist, song -> onAddToPlaylist(playlist, song) },
                onDismiss = { overlays.showAddToPlaylist = false }
            )
        }

        // Folder Dialog - Modern & Sweet Design
        if (overlays.showFolder) {
            FolderDialog(
                strings = strings,
                selectedFolders = selectedFolders,
                availableFolders = availableFolders,
                onToggleFolder = onSelectedFoldersChange,
                onConfirm = {
                    overlays.showFolder = false
                    onReloadLibrary()
                },
                onDismiss = { overlays.showFolder = false }
            )
        }

        // Sleep Timer Dialog - Redesigned with blur effect
        if (overlays.showSleepTimer) {
            SleepTimerDialog(
                strings = strings,
                onStart = { minutes -> player.startSleepTimerMinutes(minutes) },
                onStartAfterSong = { player.startSleepAfterCurrentSong() },
                onDismiss = { overlays.showSleepTimer = false }
            )
        }

        // Delete Song / Move to Trash Dialog
        if (overlays.showDelete && overlays.songToDelete != null) {
            DeleteSongDialog(
                strings = strings,
                song = overlays.songToDelete!!,
                onMoveToTrash = {
                    overlays.songToDelete?.let { song ->
                        com.blackstack.beatbox.library.TrashManager.moveToTrash(ctx, song)
                        player.libraryRefreshTick++
                        Toast.makeText(ctx, strings.get("trash_moved"), Toast.LENGTH_SHORT).show()
                    }
                    overlays.showDelete = false
                    overlays.songToDelete = null
                },
                onConfirm = {
                    overlays.songToDelete?.let(onDeleteSong)
                    overlays.showDelete = false
                    overlays.songToDelete = null
                },
                onDismiss = { overlays.showDelete = false; overlays.songToDelete = null }
            )
        }

        // Dinleme özeti (Wrapped) tam ekranı
        if (overlays.showWrapped) {
            WrappedDialog(
                strings = strings,
                ctx = ctx,
                prefs = prefs,
                allAudioList = allAudioList,
                currentLang = currentLang,
                onPlaySong = { song, list -> onPlaySong(song, list) },
                onPlayPlaylist = onPlayPlaylist,
                onAddToQueue = onAddToQueue,
                onDismiss = { overlays.showWrapped = false }
            )
        }

        // Listening History Dialog
        if (overlays.showHistory) {
            HistoryDialog(
                strings = strings,
                prefs = prefs,
                allAudioList = allAudioList,
                onSongClick = { song, list ->
                    onPlaySong(song, list)
                    onUpdateSongStats(song)
                },
                onDismiss = { overlays.showHistory = false }
            )
        }

        // User Auth Dialog
        if (overlays.showAuth) {
            AuthDialog(
                strings = strings,
                onDismiss = { overlays.showAuth = false },
                onLoginSuccess = { newUser ->
                    // Aynı e-posta ile daha önce yerel profil düzenlendiyse
                    // bio ve avatar kaybolmasın; yeni oturumun kimliği korunur.
                    val merged = mergeSessionProfile(userProfile, newUser)
                    onUserProfileChange(merged)
                    saveUserProfile(prefs, merged)
                    overlays.showAuth = false
                    Toast.makeText(ctx, "${strings.get("welcome_back")}, ${merged.displayName}!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // User Profile Dialog
        if (overlays.showProfile) {
            ProfileDialog(
                strings = strings,
                user = userProfile,
                avatarIcons = avatarIcons,
                onDismiss = { overlays.showProfile = false },
                onSaveProfile = { updatedUser ->
                    onUserProfileChange(updatedUser)
                    saveUserProfile(prefs, updatedUser)
                    Toast.makeText(ctx, strings.get("profile_updated"), Toast.LENGTH_SHORT).show()
                },
                onLogout = {
                    signOutFirebase(ctx)
                    val loggedOut = UserProfile(isLoggedIn = false)
                    onUserProfileChange(loggedOut)
                    saveUserProfile(prefs, loggedOut)
                    Toast.makeText(ctx, strings.get("logged_out"), Toast.LENGTH_SHORT).show()
                }
            )
        }
}

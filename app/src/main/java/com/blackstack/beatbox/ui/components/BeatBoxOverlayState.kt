package com.blackstack.beatbox.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Playlist

/**
 * Uygulama kabuğunun üstünde açılan ekran ve diyalogların görünürlük durumu.
 *
 * Tüm alanlar tek bir yerde tutulur; böylece `BeatBoxApp` yalnızca veri ve
 * eylemleri yönetir, görünürlük ayrıntılarıyla boğuşmaz.
 */
@Stable
class BeatBoxOverlayState {
    var showSettings by mutableStateOf(false)
    var showEQ by mutableStateOf(false)
    var showSleepTimer by mutableStateOf(false)
    var showPlayer by mutableStateOf(false)
    var playlistDetail by mutableStateOf<Playlist?>(null)
    var showCreatePlaylist by mutableStateOf(false)
    var editPlaylist by mutableStateOf<Playlist?>(null)
    var showAddToPlaylist by mutableStateOf(false)
    var showFolder by mutableStateOf(false)
    var showDelete by mutableStateOf(false)
    var songToDelete by mutableStateOf<AudioFile?>(null)
    var showWrapped by mutableStateOf(false)
    var showHistory by mutableStateOf(false)
    var showAuth by mutableStateOf(false)
    var showProfile by mutableStateOf(false)
    var showListenTogether by mutableStateOf(false)
    var showSetupWizard by mutableStateOf(false)

    /** Alt tarafta kısa süre görünen mikro bildirim. */
    var toastMessage by mutableStateOf<String?>(null)
    var toastIcon by mutableStateOf<ImageVector?>(null)
    var toastId by mutableIntStateOf(0)

    /** Küçük bir işlem sonrası mikro bildirim gösterir. */
    fun showToast(message: String, icon: ImageVector? = null) {
        toastMessage = message
        toastIcon = icon
        toastId++
    }

    /**
     * Açık katmanları tek bir metinde toplar.
     *
     * Titreşim ve geçiş takibi bu anahtar üzerinden yapılır; böylece her
     * katman için ayrı dinleyici gerekmez.
     */
    fun navigationKey(): String = buildString {
        if (showPlayer) append("player;")
        if (showSettings) append("settings;")
        playlistDetail?.let { append("playlist:${it.id};") }
        if (showEQ) append("eq;")
        if (showSleepTimer) append("sleep;")
        if (showCreatePlaylist) append("create;")
        editPlaylist?.let { append("edit:${it.id};") }
        if (showAddToPlaylist) append("add;")
        if (showFolder) append("folder;")
        if (showDelete) append("delete;")
        if (showWrapped) append("wrapped;")
        if (showHistory) append("history;")
        if (showAuth) append("auth;")
        if (showProfile) append("profile;")
        if (showListenTogether) append("listen_together;")
        if (showSetupWizard) append("setup_wizard;")
    }

    /** Tam ekran katmanlardan biri açık mı? Geri tuşu ve erişilebilirlik için. */
    val hasFullScreenOverlay: Boolean
        get() = showPlayer || playlistDetail != null || showSettings || showSetupWizard

    /** Açık bir katman varsa geri tuşu önce onu kapatır. */
    fun closeTopmost(): Boolean = when {
        showSetupWizard -> { showSetupWizard = false; true }
        showPlayer -> { showPlayer = false; true }
        playlistDetail != null -> { playlistDetail = null; true }
        showSettings -> { showSettings = false; true }
        else -> false
    }
}

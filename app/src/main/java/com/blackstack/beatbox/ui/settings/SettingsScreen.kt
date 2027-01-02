/*
 * BeatBox Project (C) 2026
 *
 * Ayarlar ekranı; Metrolist'in gruplanmış ayar düzeninden (GPL-3.0)
 * uyarlanmıştır. Kaynak: androidApp/src/main/kotlin/com/metrolist/android/
 * ui/screens/SettingsScreen.kt
 */

package com.blackstack.beatbox.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import com.blackstack.beatbox.connect.ConnectSheet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.blackstack.beatbox.ui.components.AlbumArtCache
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.BuildConfig
import com.blackstack.beatbox.audio.CrossfadeCurve
import com.blackstack.beatbox.audio.SilenceTrimmer
import com.blackstack.beatbox.audio.VisualizerStyle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import com.blackstack.beatbox.ui.components.PREF_VISUALIZER_STYLE
import com.blackstack.beatbox.ui.components.loadVisualizerStyle
import com.blackstack.beatbox.metadata.ArtistImageProvider
import com.blackstack.beatbox.metadata.SongMetadataRepository
import com.blackstack.beatbox.MainActivity
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.UserAgreementDialog
import com.blackstack.beatbox.UserProfile
import com.blackstack.beatbox.ui.components.buttonShadow
import com.blackstack.beatbox.ui.components.cardShadow
import com.blackstack.beatbox.library.hasManageExternalStoragePermission
import com.blackstack.beatbox.library.BackupManager
import com.blackstack.beatbox.lyrics.LyricsDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.blackstack.beatbox.ui.components.iconButtonShadow
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import com.blackstack.beatbox.ui.theme.DeviceProfile
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.ThemeConfig
import com.blackstack.beatbox.ui.player.KeepScreenOnMode
import com.blackstack.beatbox.ui.player.PlayerStylePreferences
import com.blackstack.beatbox.ui.player.rememberPlayerStyleConfig

private enum class SettingsPage {
    MAIN,
    APPEARANCE,
    PLAYER_STYLE,
    INTEGRATIONS,
}

private enum class SettingsCategory(val labelKey: String, val icon: ImageVector) {
    ALL("all", Icons.Rounded.GridView),
    APPEARANCE("appearance", Icons.Rounded.Palette),
    PLAYBACK("playback", Icons.Rounded.PlayCircle),
    LIBRARY("library", Icons.Rounded.LibraryMusic),
    PERSONALIZATION("personalization", Icons.Rounded.Analytics),
    INTEGRATIONS("integrations", Icons.Rounded.Hub),
    ABOUT("about", Icons.Rounded.Info),
}

private fun keepScreenOnModeLabel(strings: Strings, mode: KeepScreenOnMode): String = when (mode) {
    KeepScreenOnMode.NEVER -> strings.get("keep_screen_never")
    KeepScreenOnMode.PLAYER -> strings.get("appearance_player")
    KeepScreenOnMode.LYRICS -> strings.get("lyrics")
    KeepScreenOnMode.PLAYER_AND_LYRICS -> strings.get("keep_screen_both")
}

private fun crossfadeCurveLabel(strings: Strings, curve: CrossfadeCurve): String = when (curve) {
    CrossfadeCurve.CONSTANT_POWER -> strings.get("crossfade_curve_power")
    CrossfadeCurve.S_CURVE -> strings.get("crossfade_curve_scurve")
    CrossfadeCurve.DJ_SMOOTH -> strings.get("crossfade_curve_dj")
    CrossfadeCurve.LINEAR -> strings.get("crossfade_curve_linear")
}

private fun visualizerStyleLabel(strings: Strings, style: VisualizerStyle): String = when (style) {
    VisualizerStyle.BARS -> strings.get("viz_style_bars")
    VisualizerStyle.AURORA_WAVE -> strings.get("viz_style_wave")
    VisualizerStyle.RADIAL_RING -> strings.get("viz_style_radial")
    VisualizerStyle.MINIMAL_LINE -> strings.get("viz_style_line")
}

/**
 * Ayarlar ekranı.
 *
 * Ana sayfa Metrolist'teki gibi gruplara ayrılmıştır. Görünüm grubuna
 * dokunulduğunda tema ayarlarının bulunduğu alt ekran açılır.
 */
@Composable
fun SettingsScreen(
    strings: Strings,
    userProfile: UserProfile,
    avatarIcons: List<ImageVector>,
    themeConfig: ThemeConfig,
    currentLang: AppLanguage,
    onThemeConfigChange: (ThemeConfig) -> Unit,
    onLangChange: (AppLanguage) -> Unit,
    tempoViz: Boolean,
    onTempoVizChange: (Boolean) -> Unit,
    prefs: SharedPreferences,
    ctx: Context,
    player: MainActivity,
    micLauncher: ActivityResultLauncher<String>,
    onProfileClick: () -> Unit,
    onOpenFolderDialog: () -> Unit,
    onOpenWrappedDialog: () -> Unit,
    onOpenHistoryDialog: () -> Unit,
    onOpenListenTogether: () -> Unit = {},
    onOpenEQ: () -> Unit = {},
    onOpenSetupWizard: () -> Unit = {},
    onClose: () -> Unit,
    allSongs: List<AudioFile> = emptyList(),
) {
    var page by remember { mutableStateOf(SettingsPage.MAIN) }
    var playerStyleReturnPage by remember { mutableStateOf(SettingsPage.MAIN) }
    val styleConfig = rememberPlayerStyleConfig(prefs)
    val playerStyleSummary = "${playerTypeLabel(strings, styleConfig.playerType)} · ${playerBackgroundLabel(strings, styleConfig.backgroundStyle)}"
    val navHaptic = rememberNavigationHaptic()

    // Ayar alt ekranlarına girerken ve çıkarken kısa titreşim.
    BackHandler(enabled = page != SettingsPage.MAIN) {
        navHaptic()
        page = if (page == SettingsPage.PLAYER_STYLE) playerStyleReturnPage else SettingsPage.MAIN
    }

    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(BeatBoxMotion.Instant)) togetherWith fadeOut(tween(BeatBoxMotion.Instant))
            } else {
                val forward = targetState != SettingsPage.MAIN
                val enterOffset: (Int) -> Int = { if (forward) it / 4 else -it / 4 }
                val exitOffset: (Int) -> Int = { if (forward) -it / 4 else it / 4 }
                (slideInHorizontally(tween(BeatBoxMotion.Standard, easing = BeatBoxMotion.ExpressiveEasing), enterOffset) +
                    fadeIn(tween(BeatBoxMotion.Standard))) togetherWith
                    (slideOutHorizontally(tween(BeatBoxMotion.Quick, easing = BeatBoxMotion.StandardEasing), exitOffset) +
                        fadeOut(tween(BeatBoxMotion.Quick)))
            }
        },
        label = "settings_subpage"
    ) { activePage ->
        when (activePage) {
            SettingsPage.APPEARANCE -> AppearanceSettingsScreen(
                strings = strings,
                themeConfig = themeConfig,
                onThemeConfigChange = onThemeConfigChange,
                onOpenPlayerStyle = {
                    navHaptic()
                    playerStyleReturnPage = SettingsPage.APPEARANCE
                    page = SettingsPage.PLAYER_STYLE
                },
                playerStyleSummary = playerStyleSummary,
                onBack = { page = SettingsPage.MAIN },
            )

            SettingsPage.PLAYER_STYLE -> PlayerStyleSettingsScreen(
                strings = strings,
                prefs = prefs,
                ctx = ctx,
                tempoViz = tempoViz,
                onTempoVizChange = onTempoVizChange,
                micLauncher = micLauncher,
                librarySongs = allSongs,
                onBack = { page = playerStyleReturnPage },
            )

            SettingsPage.INTEGRATIONS -> IntegrationsScreen(
                strings = strings,
                prefs = prefs,
                onBack = { page = SettingsPage.MAIN },
            )

            SettingsPage.MAIN -> MainSettingsPage(
                strings = strings,
                userProfile = userProfile,
                avatarIcons = avatarIcons,
                themeConfig = themeConfig,
                currentLang = currentLang,
                onLangChange = onLangChange,
                tempoViz = tempoViz,
                onTempoVizChange = onTempoVizChange,
                prefs = prefs,
                ctx = ctx,
                player = player,
                micLauncher = micLauncher,
                onProfileClick = onProfileClick,
                onOpenFolderDialog = onOpenFolderDialog,
                onOpenWrappedDialog = onOpenWrappedDialog,
                onOpenHistoryDialog = onOpenHistoryDialog,
                onOpenAppearance = { navHaptic(); page = SettingsPage.APPEARANCE },
                onOpenPlayerStyle = {
                    navHaptic()
                    playerStyleReturnPage = SettingsPage.MAIN
                    page = SettingsPage.PLAYER_STYLE
                },
                playerStyleSummary = playerStyleSummary,
                onOpenIntegrations = { navHaptic(); page = SettingsPage.INTEGRATIONS },
                onOpenListenTogether = onOpenListenTogether,
                onOpenEQ = onOpenEQ,
                onOpenSetupWizard = onOpenSetupWizard,
                onClose = onClose,
                allSongs = allSongs,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainSettingsPage(
    strings: Strings,
    userProfile: UserProfile,
    avatarIcons: List<ImageVector>,
    themeConfig: ThemeConfig,
    currentLang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    tempoViz: Boolean,
    onTempoVizChange: (Boolean) -> Unit,
    prefs: SharedPreferences,
    ctx: Context,
    player: MainActivity,
    micLauncher: ActivityResultLauncher<String>,
    onProfileClick: () -> Unit,
    onOpenFolderDialog: () -> Unit,
    onOpenWrappedDialog: () -> Unit,
    onOpenHistoryDialog: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPlayerStyle: () -> Unit,
    playerStyleSummary: String,
    onOpenIntegrations: () -> Unit,
    onOpenListenTogether: () -> Unit,
    onOpenEQ: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onClose: () -> Unit,
    allSongs: List<AudioFile> = emptyList(),
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var showConnectSheet by remember { mutableStateOf(false) }
    var showBulkMetadataDialog by remember { mutableStateOf(false) }
    var showTrashDialog by remember { mutableStateOf(false) }
    var smartWatcher by remember { mutableStateOf(prefs.getBoolean("smart_folder_watcher", true)) }
    var floatingLyricsOn by remember { mutableStateOf(com.blackstack.beatbox.lyrics.FloatingLyricsService.isRunning) }
    var showVisualizerStyleDialog by remember { mutableStateOf(false) }
    var showKeepScreenOnDialog by remember { mutableStateOf(false) }
    var visualizerStyle by remember { mutableStateOf(loadVisualizerStyle(prefs)) }
    val playerStyleConfig = rememberPlayerStyleConfig(prefs)
    var dailyGoal by remember { mutableStateOf(prefs.getInt("daily_goal_plays", 10)) }
    var storageAccessGranted by remember { mutableStateOf(hasManageExternalStoragePermission(ctx)) }
    var autoMetadata by remember { mutableStateOf(prefs.getBoolean("auto_song_metadata", true)) }
    var shakeToShuffle by remember { mutableStateOf(prefs.getBoolean("shake_to_shuffle", true)) }
    var leastPlayed by remember { mutableStateOf(prefs.getBoolean("shuffle_least_played", false)) }
    var crossfade by remember { mutableStateOf(prefs.getBoolean("crossfade_enabled", true)) }
    var crossfadeDurationSec by remember {
        mutableStateOf(
            prefs.getInt("crossfade_duration_sec", SilenceTrimmer.DEFAULT_CROSSFADE_SEC)
                .coerceIn(SilenceTrimmer.MIN_CROSSFADE_SEC, SilenceTrimmer.MAX_CROSSFADE_SEC)
        )
    }
    var crossfadeCurve by remember {
        mutableStateOf(CrossfadeCurve.fromName(prefs.getString("crossfade_curve", null)))
    }
    var silenceTrimmer by remember { mutableStateOf(prefs.getBoolean("silence_trimmer_enabled", false)) }
    var showCrossfadeDialog by remember { mutableStateOf(false) }
    var replayGain by remember { mutableStateOf(prefs.getBoolean("replay_gain_enabled", false)) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }
    val cacheScope = rememberCoroutineScope()
    val navHaptic = rememberNavigationHaptic()

    // Yedek dosyası: telefondan bilgisayara taşınabilen tek JSON dosyası.
    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(BackupManager.export(prefs).toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            Toast.makeText(ctx, strings.get(if (ok) "backup_saved" else "backup_failed"), Toast.LENGTH_SHORT).show()
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val text = ctx.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                BackupManager.restore(prefs, text)
            }.getOrDefault(false)
            Toast.makeText(ctx, strings.get(if (ok) "backup_restored" else "backup_failed"), Toast.LENGTH_SHORT).show()
        }
    }
    val storageAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        storageAccessGranted = hasManageExternalStoragePermission(ctx)
    }

    val openStorageAccess: () -> Unit = {
        val appSettings = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION
        ).setData(Uri.parse("package:${ctx.packageName}"))
        runCatching { storageAccessLauncher.launch(appSettings) }
            .onFailure {
                runCatching {
                    storageAccessLauncher.launch(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    )
                }
            }
    }
    val toggleTempoViz: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            val needsMic = ContextCompat.checkSelfPermission(
                ctx, Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
            if (needsMic) {
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                onTempoVizChange(true)
                prefs.edit { putBoolean("tempo_visualization", true) }
            }
        } else {
            onTempoVizChange(false)
            prefs.edit { putBoolean("tempo_visualization", false) }
        }
    }
    val clearAllCaches: () -> Unit = {
        ArtistImageProvider.bitmapCache.evictAll()
        AlbumArtCache.bitmapCache.evictAll()
        // Çevrimdışı söz önbelleği de temizlenir.
        cacheScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    LyricsDatabase.getDatabase(ctx).lyricsCacheDao().clearAll()
                }
            }
            Toast.makeText(ctx, strings.get("cache_cleared"), Toast.LENGTH_SHORT).show()
        }
    }
    val violet = SettingsAccents.violet()
    val cyan = SettingsAccents.cyan()
    val emerald = SettingsAccents.emerald()
    val amber = SettingsAccents.amber()
    val magenta = SettingsAccents.magenta()
    val cobalt = SettingsAccents.cobalt()
    val coral = SettingsAccents.coral()
    val teal = SettingsAccents.teal()
    val performanceMode = DeviceProfile.isReduced(ctx)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.statusBarsPadding()) {
            TopAppBar(
                title = { Text(strings.get("settings"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.iconButtonShadow()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.get("back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(Color.Transparent),
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = strings.get("settings_search"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.get("close"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
            if (searchQuery.isBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsCategory.entries.forEach { category ->
                        val selected = selectedCategory == category
                        val chipTint = when (category) {
                            SettingsCategory.ALL -> MaterialTheme.colorScheme.primary
                            SettingsCategory.APPEARANCE -> violet
                            SettingsCategory.PLAYBACK -> cyan
                            SettingsCategory.LIBRARY -> amber
                            SettingsCategory.PERSONALIZATION -> magenta
                            SettingsCategory.INTEGRATIONS -> cobalt
                            SettingsCategory.ABOUT -> teal
                        }
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable {
                                navHaptic()
                                selectedCategory = category
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) chipTint.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (selected) chipTint.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = if (selected) chipTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.get(category.labelKey),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) chipTint else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
            ) {
                if (searchQuery.isNotBlank()) {
                    val needle = searchQuery.trim().lowercase()
                    val hits = buildList<(@Composable () -> Unit)> {
                        fun matches(vararg texts: String): Boolean =
                            texts.any { it.lowercase().contains(needle) }

                        if (matches(strings.get("appearance_title"), strings.get("appearance"), strings.get("theme_mode"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Palette,
                                    title = strings.get("appearance_title"),
                                    value = themeModeLabel(strings, themeConfig.mode),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = onOpenAppearance,
                                )
                            }
                        }
                        if (matches(strings.get("appearance_player_style"), playerStyleSummary, strings.get("appearance_player"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Style,
                                    title = strings.get("appearance_player_style"),
                                    subtitle = playerStyleSummary,
                                    showChevron = true,
                                    iconTint = cyan,
                                    onClick = onOpenPlayerStyle,
                                )
                            }
                        }
                        if (matches(strings.get("wizard_reopen_title"), strings.get("wizard_reopen_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = strings.get("wizard_reopen_title"),
                                    subtitle = strings.get("wizard_reopen_desc"),
                                    showChevron = true,
                                    iconTint = magenta,
                                    onClick = onOpenSetupWizard,
                                )
                            }
                        }
                        if (matches(strings.get("equalizer"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Equalizer,
                                    title = strings.get("equalizer"),
                                    showChevron = true,
                                    iconTint = cyan,
                                    onClick = onOpenEQ,
                                )
                            }
                        }
                        if (matches(strings.get("language"), currentLang.label)) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Translate,
                                    title = strings.get("language"),
                                    value = currentLang.label,
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = { showLanguageDialog = true },
                                )
                            }
                        }
                        if (matches(strings.get("folders"), strings.get("library"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.FolderOpen,
                                    title = strings.get("folders"),
                                    showChevron = true,
                                    iconTint = amber,
                                    onClick = onOpenFolderDialog,
                                )
                            }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && matches(strings.get("storage_access"), strings.get("storage_access_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.SdStorage,
                                    title = strings.get("storage_access"),
                                    subtitle = if (storageAccessGranted) strings.get("storage_access_granted") else strings.get("storage_access_desc"),
                                    showChevron = true,
                                    iconTint = coral,
                                    onClick = openStorageAccess,
                                )
                            }
                        }
                        if (matches(strings.get("auto_song_metadata"), strings.get("library"))) {
                            add {
                                SettingsToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.ManageSearch,
                                    title = strings.get("auto_song_metadata"),
                                    checked = autoMetadata,
                                    iconTint = cyan,
                                    onCheckedChange = { enabled ->
                                        autoMetadata = enabled
                                        prefs.edit { putBoolean("auto_song_metadata", enabled) }
                                        if (enabled) {
                                            SongMetadataRepository.clearMissCache(ctx)
                                            player.libraryRefreshTick++
                                        }
                                    },
                                )
                            }
                        }
                        if (matches(strings.get("metadata_bulk_title"), strings.get("metadata_bulk_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.AutoFixHigh,
                                    title = strings.get("metadata_bulk_title"),
                                    subtitle = strings.get("metadata_bulk_desc"),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = { showBulkMetadataDialog = true },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.History,
                                    title = strings.get("smart_folder_watcher"),
                                    subtitle = strings.get("smart_folder_watcher_desc"),
                                    checked = smartWatcher,
                                    iconTint = emerald,
                                    onCheckedChange = { enabled ->
                                        smartWatcher = enabled
                                        prefs.edit { putBoolean("smart_folder_watcher", enabled) }
                                    },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Restore,
                                    title = strings.get("trash_bin"),
                                    subtitle = strings.get("trash_bin_desc"),
                                    showChevron = true,
                                    iconTint = coral,
                                    onClick = { showTrashDialog = true },
                                )
                            }
                        }
                        if (matches(strings.get("tempo_visualization"), strings.get("playback"))) {
                            add {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Equalizer,
                                    title = strings.get("tempo_visualization"),
                                    checked = tempoViz,
                                    iconTint = cyan,
                                    onCheckedChange = toggleTempoViz,
                                )
                            }
                        }
                        if (matches(strings.get("visualizer_style"), visualizerStyleLabel(strings, visualizerStyle))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = strings.get("visualizer_style"),
                                    value = visualizerStyleLabel(strings, visualizerStyle),
                                    showChevron = true,
                                    iconTint = teal,
                                    onClick = { showVisualizerStyleDialog = true },
                                )
                            }
                        }
                        if (matches(strings.get("performance_mode"))) {
                            add {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Bolt,
                                    title = strings.get("performance_mode"),
                                    checked = performanceMode,
                                    iconTint = amber,
                                    onCheckedChange = { enabled ->
                                        DeviceProfile.setEnabled(ctx, enabled)
                                        if (enabled) {
                                            onTempoVizChange(false)
                                            prefs.edit { putBoolean("tempo_visualization", false) }
                                        }
                                    },
                                )
                            }
                        }
                        if (matches(strings.get("shake_to_shuffle"))) {
                            add {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Shuffle,
                                    title = strings.get("shake_to_shuffle"),
                                    checked = shakeToShuffle,
                                    iconTint = emerald,
                                    onCheckedChange = {
                                        shakeToShuffle = it
                                        prefs.edit { putBoolean("shake_to_shuffle", it) }
                                    },
                                )
                            }
                        }
                        if (matches(strings.get("shuffle_least_played"))) {
                            add {
                                SettingsToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    title = strings.get("shuffle_least_played"),
                                    checked = leastPlayed,
                                    iconTint = emerald,
                                    onCheckedChange = {
                                        leastPlayed = it
                                        prefs.edit { putBoolean("shuffle_least_played", it) }
                                    },
                                )
                            }
                        }
                        if (matches(strings.get("crossfade"))) {
                            add {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.SwapHoriz,
                                    title = strings.get("crossfade"),
                                    checked = crossfade,
                                    iconTint = cobalt,
                                    onCheckedChange = {
                                        crossfade = it
                                        prefs.edit { putBoolean("crossfade_enabled", it) }
                                    },
                                )
                                if (crossfade) {
                                    SettingsDivider()
                                    SettingsActionRow(
                                        icon = Icons.Rounded.GraphicEq,
                                        title = strings.get("crossfade_duration"),
                                        subtitle = "${strings.get("crossfade_seconds_value").format(crossfadeDurationSec)} · ${crossfadeCurveLabel(strings, crossfadeCurve)}",
                                        showChevron = true,
                                        iconTint = cobalt,
                                        onClick = { showCrossfadeDialog = true },
                                    )
                                }
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = strings.get("silence_trimmer"),
                                    subtitle = strings.get("silence_trimmer_desc"),
                                    checked = silenceTrimmer,
                                    iconTint = emerald,
                                    onCheckedChange = {
                                        silenceTrimmer = it
                                        prefs.edit { putBoolean("silence_trimmer_enabled", it) }
                                    },
                                )
                            }
                        }
                        if (matches(strings.get("replay_gain"), strings.get("replay_gain_desc"))) {
                            add {
                                SettingsToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    title = strings.get("replay_gain"),
                                    subtitle = strings.get("replay_gain_desc"),
                                    checked = replayGain,
                                    iconTint = teal,
                                    onCheckedChange = { enabled ->
                                        replayGain = enabled
                                        player.setReplayGainEnabled(enabled)
                                    },
                                )
                            }
                        }
                        if (matches(strings.get("keep_screen_on"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.BrightnessHigh,
                                    title = strings.get("keep_screen_on"),
                                    value = keepScreenOnModeLabel(strings, playerStyleConfig.keepScreenOnMode),
                                    showChevron = true,
                                    iconTint = amber,
                                    onClick = { showKeepScreenOnDialog = true },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = strings.get("floating_lyrics"),
                                    subtitle = strings.get("floating_lyrics_desc"),
                                    checked = floatingLyricsOn,
                                    iconTint = magenta,
                                    onCheckedChange = { enable ->
                                        if (!enable) {
                                            com.blackstack.beatbox.lyrics.FloatingLyricsService.stop(ctx)
                                            floatingLyricsOn = false
                                        } else if (Settings.canDrawOverlays(ctx)) {
                                            floatingLyricsOn = com.blackstack.beatbox.lyrics.FloatingLyricsService.start(ctx)
                                        } else {
                                            Toast.makeText(ctx, strings.get("floating_lyrics_permission"), Toast.LENGTH_LONG).show()
                                            runCatching {
                                                ctx.startActivity(
                                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                                        .setData(Uri.parse("package:${ctx.packageName}"))
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        if (matches(strings.get("daily_goal"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Flag,
                                    title = strings.get("daily_goal"),
                                    value = if (dailyGoal <= 0) strings.get("daily_goal_off") else "$dailyGoal",
                                    showChevron = true,
                                    iconTint = magenta,
                                    onClick = { showDailyGoalDialog = true },
                                )
                            }
                        }
                        if (matches(strings.get("wrapped_title"), strings.get("wrapped_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Analytics,
                                    title = strings.get("wrapped_title"),
                                    subtitle = strings.get("wrapped_desc"),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = onOpenWrappedDialog,
                                )
                            }
                        }
                        if (matches(strings.get("listening_history"), strings.get("history_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.History,
                                    title = strings.get("listening_history"),
                                    subtitle = strings.get("history_desc"),
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = onOpenHistoryDialog,
                                )
                            }
                        }
                        if (matches(strings.get("clear_cache"), strings.get("cache_subtitle"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = strings.get("clear_cache"),
                                    subtitle = strings.get("cache_subtitle"),
                                    iconTint = coral,
                                    onClick = clearAllCaches,
                                )
                            }
                        }
                        if (matches(strings.get("backup_export"), strings.get("backup_export_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.CloudUpload,
                                    title = strings.get("backup_export"),
                                    subtitle = strings.get("backup_export_desc"),
                                    iconTint = teal,
                                    onClick = { backupExportLauncher.launch("neuro-yedek.json") },
                                )
                            }
                        }
                        if (matches(strings.get("backup_import"), strings.get("backup_import_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Restore,
                                    title = strings.get("backup_import"),
                                    subtitle = strings.get("backup_import_desc"),
                                    iconTint = cobalt,
                                    onClick = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
                                )
                            }
                        }
                        if (matches(strings.get("connect_title"), strings.get("connect_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Devices,
                                    title = strings.get("connect_title"),
                                    subtitle = strings.get("connect_desc"),
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = { showConnectSheet = true },
                                )
                            }
                        }
                        if (matches(strings.get("listen_together_title"), strings.get("listen_together_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Podcasts,
                                    title = strings.get("listen_together_title"),
                                    subtitle = strings.get("listen_together_desc"),
                                    showChevron = true,
                                    iconTint = emerald,
                                    onClick = onOpenListenTogether,
                                )
                            }
                        }
                        if (matches(strings.get("integrations"), strings.get("integrations_desc"), strings.get("listenbrainz"), strings.get("lyrics"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Hub,
                                    title = strings.get("integrations"),
                                    subtitle = strings.get("integrations_desc"),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = onOpenIntegrations,
                                )
                            }
                        }
                        if (matches(strings.get("about"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Info,
                                    title = strings.get("about"),
                                    value = "Neuro ${BuildConfig.VERSION_NAME}",
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = { showAboutDialog = true },
                                )
                            }
                        }
                        if (matches(strings.get("update_check"), strings.get("update_check_desc"))) {
                            add {
                                SettingsActionRow(
                                    icon = Icons.Rounded.SystemUpdate,
                                    title = strings.get("update_check"),
                                    subtitle = strings.get("update_check_desc"),
                                    showChevron = true,
                                    iconTint = emerald,
                                    onClick = { player.checkForUpdatesManually() },
                                )
                            }
                        }
                        val subpageEntries = listOf(
                            Triple(
                                strings.get("material_you") to strings.get("theme_studio"),
                                "${strings.get("appearance_title")} › ${strings.get("theme_studio")}",
                                Triple(Icons.Rounded.Palette, violet, onOpenAppearance),
                            ),
                            Triple(
                                strings.get("motion_blur") to strings.get("haptic_feedback"),
                                "${strings.get("appearance_title")} › ${strings.get("motion_haptics_section")}",
                                Triple(Icons.Rounded.AutoFixHigh, cyan, onOpenAppearance),
                            ),
                            Triple(
                                strings.get("palette_style") to strings.get("song_artwork_colors"),
                                "${strings.get("appearance_title")} › ${strings.get("palette_style")}",
                                Triple(Icons.Rounded.Palette, magenta, onOpenAppearance),
                            ),
                            Triple(
                                strings.get("canvas_enabled") to strings.get("canvas_section"),
                                "${strings.get("appearance_player_style")} › ${strings.get("canvas_section")}",
                                Triple(Icons.Rounded.Style, magenta, onOpenPlayerStyle),
                            ),
                            Triple(
                                strings.get("slider_style") to strings.get("vinyl_mode"),
                                "${strings.get("appearance_player_style")} › ${strings.get("progress_bar")}",
                                Triple(Icons.Rounded.Equalizer, emerald, onOpenPlayerStyle),
                            ),
                            Triple(
                                strings.get("player_background_style") to strings.get("song_gestures"),
                                "${strings.get("appearance_player_style")} › ${strings.get("background_section")}",
                                Triple(Icons.Rounded.Style, cyan, onOpenPlayerStyle),
                            ),
                            Triple(
                                strings.get("listenbrainz") to strings.get("lyrics_providers"),
                                "${strings.get("integrations")} › ${strings.get("listenbrainz")}",
                                Triple(Icons.Rounded.Hub, cobalt, onOpenIntegrations),
                            ),
                        )
                        subpageEntries.forEach { (keywords, breadcrumb, meta) ->
                            if (matches(keywords.first, keywords.second, breadcrumb)) {
                                add {
                                    SettingsActionRow(
                                        icon = meta.first,
                                        title = keywords.first,
                                        subtitle = breadcrumb,
                                        showChevron = true,
                                        iconTint = meta.second,
                                        onClick = meta.third,
                                    )
                                }
                            }
                        }
                    }
                    if (hits.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = strings.get("settings_no_results"),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        item {
                            SettingsGroupCard {
                                hits.forEachIndexed { index, row ->
                                    if (index > 0) SettingsDivider()
                                    row()
                                }
                            }
                        }
                    }
                } else {
                    if (selectedCategory == SettingsCategory.ALL) {
                        item { ProfileCard(userProfile, avatarIcons, strings, onProfileClick) }
                    }
                    if (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.APPEARANCE) {
                        item {
                            SettingsGroupCard(
                                title = strings.get("appearance"),
                                headerIcon = Icons.Rounded.Palette,
                                accentColor = violet,
                            ) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Palette,
                                    title = strings.get("appearance_title"),
                                    value = themeModeLabel(strings, themeConfig.mode),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = onOpenAppearance,
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Style,
                                    title = strings.get("appearance_player_style"),
                                    subtitle = playerStyleSummary,
                                    showChevron = true,
                                    iconTint = cyan,
                                    onClick = onOpenPlayerStyle,
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = strings.get("wizard_reopen_title"),
                                    subtitle = strings.get("wizard_reopen_desc"),
                                    showChevron = true,
                                    iconTint = magenta,
                                    onClick = onOpenSetupWizard,
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Translate,
                                    title = strings.get("language"),
                                    value = currentLang.label,
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = { showLanguageDialog = true },
                                )
                            }
                        }
                    }
                    if (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.PLAYBACK) {
                        item {
                            SettingsGroupCard(
                                title = strings.get("playback"),
                                headerIcon = Icons.Rounded.PlayCircle,
                                accentColor = cyan,
                            ) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Equalizer,
                                    title = strings.get("equalizer"),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = onOpenEQ,
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Equalizer,
                                    title = strings.get("tempo_visualization"),
                                    checked = tempoViz,
                                    iconTint = cyan,
                                    onCheckedChange = toggleTempoViz,
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = strings.get("visualizer_style"),
                                    value = visualizerStyleLabel(strings, visualizerStyle),
                                    showChevron = true,
                                    iconTint = teal,
                                    onClick = { showVisualizerStyleDialog = true },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Bolt,
                                    title = strings.get("performance_mode"),
                                    checked = performanceMode,
                                    iconTint = amber,
                                    onCheckedChange = { enabled ->
                                        DeviceProfile.setEnabled(ctx, enabled)
                                        if (enabled) {
                                            onTempoVizChange(false)
                                            prefs.edit { putBoolean("tempo_visualization", false) }
                                        }
                                    },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Shuffle,
                                    title = strings.get("shake_to_shuffle"),
                                    checked = shakeToShuffle,
                                    iconTint = emerald,
                                    onCheckedChange = {
                                        shakeToShuffle = it
                                        prefs.edit { putBoolean("shake_to_shuffle", it) }
                                    },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    title = strings.get("shuffle_least_played"),
                                    checked = leastPlayed,
                                    iconTint = emerald,
                                    onCheckedChange = {
                                        leastPlayed = it
                                        prefs.edit { putBoolean("shuffle_least_played", it) }
                                    },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.SwapHoriz,
                                    title = strings.get("crossfade"),
                                    checked = crossfade,
                                    iconTint = cobalt,
                                    onCheckedChange = {
                                        crossfade = it
                                        prefs.edit { putBoolean("crossfade_enabled", it) }
                                    },
                                )
                                if (crossfade) {
                                    SettingsDivider()
                                    SettingsActionRow(
                                        icon = Icons.Rounded.GraphicEq,
                                        title = strings.get("crossfade_duration"),
                                        subtitle = "${strings.get("crossfade_seconds_value").format(crossfadeDurationSec)} · ${crossfadeCurveLabel(strings, crossfadeCurve)}",
                                        showChevron = true,
                                        iconTint = cobalt,
                                        onClick = { showCrossfadeDialog = true },
                                    )
                                }
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = strings.get("silence_trimmer"),
                                    subtitle = strings.get("silence_trimmer_desc"),
                                    checked = silenceTrimmer,
                                    iconTint = emerald,
                                    onCheckedChange = {
                                        silenceTrimmer = it
                                        prefs.edit { putBoolean("silence_trimmer_enabled", it) }
                                    },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    title = strings.get("replay_gain"),
                                    subtitle = strings.get("replay_gain_desc"),
                                    checked = replayGain,
                                    iconTint = teal,
                                    onCheckedChange = { enabled ->
                                        replayGain = enabled
                                        player.setReplayGainEnabled(enabled)
                                    },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.BrightnessHigh,
                                    title = strings.get("keep_screen_on"),
                                    value = keepScreenOnModeLabel(strings, playerStyleConfig.keepScreenOnMode),
                                    showChevron = true,
                                    iconTint = amber,
                                    onClick = { showKeepScreenOnDialog = true },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = strings.get("floating_lyrics"),
                                    subtitle = strings.get("floating_lyrics_desc"),
                                    checked = floatingLyricsOn,
                                    iconTint = magenta,
                                    onCheckedChange = { enable ->
                                        if (!enable) {
                                            com.blackstack.beatbox.lyrics.FloatingLyricsService.stop(ctx)
                                            floatingLyricsOn = false
                                        } else if (Settings.canDrawOverlays(ctx)) {
                                            floatingLyricsOn = com.blackstack.beatbox.lyrics.FloatingLyricsService.start(ctx)
                                        } else {
                                            Toast.makeText(ctx, strings.get("floating_lyrics_permission"), Toast.LENGTH_LONG).show()
                                            runCatching {
                                                ctx.startActivity(
                                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                                        .setData(Uri.parse("package:${ctx.packageName}"))
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    if (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.LIBRARY) {
                        item {
                            SettingsGroupCard(
                                title = strings.get("library"),
                                headerIcon = Icons.Rounded.LibraryMusic,
                                accentColor = amber,
                            ) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.FolderOpen,
                                    title = strings.get("folders"),
                                    showChevron = true,
                                    iconTint = amber,
                                    onClick = onOpenFolderDialog,
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    SettingsDivider()
                                    SettingsActionRow(
                                        icon = Icons.Rounded.SdStorage,
                                        title = strings.get("storage_access"),
                                        subtitle = if (storageAccessGranted) {
                                            strings.get("storage_access_granted")
                                        } else {
                                            strings.get("storage_access_desc")
                                        },
                                        showChevron = true,
                                        iconTint = coral,
                                        onClick = openStorageAccess,
                                    )
                                }
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.ManageSearch,
                                    title = strings.get("auto_song_metadata"),
                                    checked = autoMetadata,
                                    iconTint = cyan,
                                    onCheckedChange = { enabled ->
                                        autoMetadata = enabled
                                        prefs.edit { putBoolean("auto_song_metadata", enabled) }
                                        if (enabled) {
                                            SongMetadataRepository.clearMissCache(ctx)
                                            player.libraryRefreshTick++
                                        }
                                    },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.AutoFixHigh,
                                    title = strings.get("metadata_bulk_title"),
                                    subtitle = strings.get("metadata_bulk_desc"),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = { showBulkMetadataDialog = true },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.History,
                                    title = strings.get("smart_folder_watcher"),
                                    subtitle = strings.get("smart_folder_watcher_desc"),
                                    checked = smartWatcher,
                                    iconTint = emerald,
                                    onCheckedChange = { enabled ->
                                        smartWatcher = enabled
                                        prefs.edit { putBoolean("smart_folder_watcher", enabled) }
                                    },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Restore,
                                    title = strings.get("trash_bin"),
                                    subtitle = strings.get("trash_bin_desc"),
                                    showChevron = true,
                                    iconTint = coral,
                                    onClick = { showTrashDialog = true },
                                )
                            }
                        }
                    }
                    if (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.PERSONALIZATION) {
                        item {
                            SettingsGroupCard(
                                title = strings.get("personalization"),
                                headerIcon = Icons.Rounded.Analytics,
                                accentColor = magenta,
                            ) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Flag,
                                    title = strings.get("daily_goal"),
                                    value = if (dailyGoal <= 0) strings.get("daily_goal_off")
                                    else "$dailyGoal ${strings.get("stats_plays_word")}",
                                    showChevron = true,
                                    iconTint = magenta,
                                    onClick = { showDailyGoalDialog = true },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Analytics,
                                    title = strings.get("wrapped_title"),
                                    subtitle = strings.get("wrapped_desc"),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = onOpenWrappedDialog,
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.History,
                                    title = strings.get("listening_history"),
                                    subtitle = strings.get("history_desc"),
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = onOpenHistoryDialog,
                                )
                            }
                        }
                        item {
                            SettingsGroupCard(
                                title = strings.get("backup_section"),
                                headerIcon = Icons.Rounded.Backup,
                                accentColor = teal,
                            ) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = strings.get("clear_cache"),
                                    subtitle = strings.get("cache_subtitle"),
                                    iconTint = coral,
                                    onClick = clearAllCaches,
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.CloudUpload,
                                    title = strings.get("backup_export"),
                                    subtitle = strings.get("backup_export_desc"),
                                    iconTint = teal,
                                    onClick = { backupExportLauncher.launch("neuro-yedek.json") },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Restore,
                                    title = strings.get("backup_import"),
                                    subtitle = strings.get("backup_import_desc"),
                                    iconTint = cobalt,
                                    onClick = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
                                )
                            }
                        }
                    }
                    if (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.INTEGRATIONS) {
                        item {
                            SettingsGroupCard(
                                title = strings.get("integrations"),
                                headerIcon = Icons.Rounded.Hub,
                                accentColor = cobalt,
                            ) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Podcasts,
                                    title = strings.get("listen_together_title"),
                                    subtitle = strings.get("listen_together_desc"),
                                    showChevron = true,
                                    iconTint = emerald,
                                    onClick = onOpenListenTogether,
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Devices,
                                    title = strings.get("connect_title"),
                                    subtitle = strings.get("connect_desc"),
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = { showConnectSheet = true },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.Hub,
                                    title = strings.get("integrations"),
                                    subtitle = strings.get("integrations_desc"),
                                    showChevron = true,
                                    iconTint = violet,
                                    onClick = onOpenIntegrations,
                                )
                            }
                        }
                    }
                    if (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.ABOUT) {
                        item {
                            SettingsGroupCard(
                                title = strings.get("about"),
                                headerIcon = Icons.Rounded.Info,
                                accentColor = teal,
                            ) {
                                SettingsActionRow(
                                    icon = Icons.Rounded.Info,
                                    title = strings.get("about"),
                                    value = "Neuro ${BuildConfig.VERSION_NAME}",
                                    showChevron = true,
                                    iconTint = cobalt,
                                    onClick = { showAboutDialog = true },
                                )
                                SettingsDivider()
                                SettingsActionRow(
                                    icon = Icons.Rounded.SystemUpdate,
                                    title = strings.get("update_check"),
                                    subtitle = strings.get("update_check_desc"),
                                    showChevron = true,
                                    iconTint = emerald,
                                    onClick = { player.checkForUpdatesManually() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConnectSheet) {
        ConnectSheet(
            strings = strings,
            prefs = prefs,
            currentAudio = player.currentAudio.value,
            currentPositionMs = { player.getCurrentPosition().toLong() },
            isPlaying = player.isPlaying.value,
            allSongs = allSongs,
            onPauseLocal = { player.pauseAudio(player.currentAudio.value) },
            onPlayLocalAt = { song, posMs -> player.playAudio(song, startPositionMs = posMs) },
            onLibraryRefresh = { player.libraryRefreshTick++ },
            onDismiss = { showConnectSheet = false },
        )
    }
    if (showTrashDialog) {
        var trashed by remember { mutableStateOf(com.blackstack.beatbox.library.TrashManager.getTrashedItems(ctx)) }
        AlertDialog(
            onDismissRequest = { showTrashDialog = false },
            title = { Text(strings.get("trash_bin"), fontWeight = FontWeight.Bold) },
            text = {
                if (trashed.isEmpty()) {
                    Text(strings.get("trash_empty"))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        trashed.take(20).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.artist, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                TextButton(onClick = {
                                    com.blackstack.beatbox.library.TrashManager.restore(ctx, entry.id)
                                    trashed = com.blackstack.beatbox.library.TrashManager.getTrashedItems(ctx)
                                    player.libraryRefreshTick++
                                    Toast.makeText(ctx, strings.get("trash_restored"), Toast.LENGTH_SHORT).show()
                                }) {
                                    Text(strings.get("trash_restore"))
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                if (trashed.isNotEmpty()) {
                    TextButton(onClick = {
                        com.blackstack.beatbox.library.TrashManager.restoreAll(ctx)
                        trashed = emptyList()
                        player.libraryRefreshTick++
                        Toast.makeText(ctx, strings.get("trash_restored"), Toast.LENGTH_SHORT).show()
                    }) {
                        Text(strings.get("trash_restore_all"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showTrashDialog = false }) { Text(strings.get("ok")) }
            },
            shape = RoundedCornerShape(28.dp),
        )
    }
    if (showCrossfadeDialog) {
        AlertDialog(
            onDismissRequest = { showCrossfadeDialog = false },
            confirmButton = {
                Button(onClick = { showCrossfadeDialog = false }) {
                    Text(strings.get("ok"))
                }
            },
            title = { Text(strings.get("crossfade_duration"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.get("crossfade_seconds_value").format(crossfadeDurationSec),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Slider(
                        value = crossfadeDurationSec.toFloat(),
                        onValueChange = { v ->
                            val next = kotlin.math.round(v).toInt()
                                .coerceIn(SilenceTrimmer.MIN_CROSSFADE_SEC, SilenceTrimmer.MAX_CROSSFADE_SEC)
                            crossfadeDurationSec = next
                            prefs.edit { putInt("crossfade_duration_sec", next) }
                        },
                        valueRange = SilenceTrimmer.MIN_CROSSFADE_SEC.toFloat()..SilenceTrimmer.MAX_CROSSFADE_SEC.toFloat(),
                        steps = SilenceTrimmer.MAX_CROSSFADE_SEC - SilenceTrimmer.MIN_CROSSFADE_SEC - 1,
                    )
                    Text(
                        text = strings.get("crossfade_curve"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CrossfadeCurve.entries.chunked(2).forEach { rowCurves ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowCurves.forEach { curve ->
                                    FilterChip(
                                        selected = crossfadeCurve == curve,
                                        onClick = {
                                            crossfadeCurve = curve
                                            prefs.edit { putString("crossfade_curve", curve.name) }
                                        },
                                        label = { Text(crossfadeCurveLabel(strings, curve), fontSize = 12.sp, maxLines = 1) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            shape = RoundedCornerShape(28.dp),
        )
    }
    if (showBulkMetadataDialog) {
        MetadataBatchDialog(
            context = ctx,
            songs = allSongs,
            strings = strings,
            onApplied = { player.libraryRefreshTick++ },
            onDismiss = { showBulkMetadataDialog = false },
        )
    }
    if (showVisualizerStyleDialog) {
        SettingsChoiceDialog(
            title = strings.get("visualizer_style"),
            choices = VisualizerStyle.entries.map { style ->
                SettingsChoice(
                    id = style.name,
                    label = visualizerStyleLabel(strings, style),
                    preview = { VisualizerStylePreview(style) },
                )
            },
            selectedId = visualizerStyle.name,
            strings = strings,
            onSelect = { id ->
                val chosen = runCatching { VisualizerStyle.valueOf(id) }.getOrDefault(VisualizerStyle.BARS)
                visualizerStyle = chosen
                prefs.edit { putString(PREF_VISUALIZER_STYLE, chosen.name) }
                showVisualizerStyleDialog = false
            },
            onDismiss = { showVisualizerStyleDialog = false },
        )
    }

    if (showKeepScreenOnDialog) {
        SettingsChoiceDialog(
            title = strings.get("keep_screen_on"),
            choices = KeepScreenOnMode.entries.map { mode ->
                SettingsChoice(mode.name, keepScreenOnModeLabel(strings, mode))
            },
            selectedId = playerStyleConfig.keepScreenOnMode.name,
            strings = strings,
            onSelect = { id ->
                val chosen = KeepScreenOnMode.valueOf(id)
                PlayerStylePreferences.update(prefs) { it.copy(keepScreenOnMode = chosen) }
                player.setKeepScreenOn(chosen != KeepScreenOnMode.NEVER)
                showKeepScreenOnDialog = false
            },
            onDismiss = { showKeepScreenOnDialog = false },
        )
    }

    if (showDailyGoalDialog) {
        val options = listOf(0, 5, 10, 20, 40)
        AlertDialog(
            onDismissRequest = { showDailyGoalDialog = false },
            title = { Text(strings.get("daily_goal"), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = strings.get("daily_goal_desc"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                    Spacer(Modifier.height(12.dp))
                    options.forEach { option ->
                        val selected = dailyGoal == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    dailyGoal = option
                                    prefs.edit { putInt("daily_goal_plays", option) }
                                    showDailyGoalDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (option <= 0) strings.get("daily_goal_off")
                                else "$option ${strings.get("stats_plays_word")}",
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDailyGoalDialog = false }) {
                    Text(strings.get("cancel"))
                }
            },
            shape = RoundedCornerShape(28.dp),
        )
    }

    if (showLanguageDialog) {
        LanguageDialog(
            strings = strings,
            currentLang = currentLang,
            onLangChange = onLangChange,
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showAboutDialog) {
        AboutDialog(strings = strings, onDismiss = { showAboutDialog = false })
    }
}

@Composable
private fun ProfileCard(
    userProfile: UserProfile,
    avatarIcons: List<ImageVector>,
    strings: Strings,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .cardShadow(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
                            Color.Transparent,
                        )
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f), CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = avatarIcons.getOrElse(userProfile.avatarId) { Icons.Rounded.Person },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = userProfile.displayName.ifBlank { strings.get("listener") },
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (userProfile.isLoggedIn) {
                        userProfile.email.ifBlank {
                            userProfile.bio.ifBlank { strings.get("default_bio") }
                        }
                    } else {
                        strings.get("login_prompt")
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    text = if (userProfile.isLoggedIn) strings.get("edit") else strings.get("login"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDialog(
    strings: Strings,
    currentLang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val systemLang = remember(configuration) {
        when (configuration.locales[0].language.lowercase()) {
            "tr" -> AppLanguage.TR
            "en" -> AppLanguage.EN
            "es" -> AppLanguage.ES
            "fr" -> AppLanguage.FR
            "de" -> AppLanguage.DE
            "it" -> AppLanguage.IT
            "pt" -> AppLanguage.PT
            "ru" -> AppLanguage.RU
            "ja" -> AppLanguage.JA
            "zh" -> AppLanguage.ZH
            "ar" -> AppLanguage.AR
            "ko" -> AppLanguage.KO
            else -> AppLanguage.EN
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.buttonShadow(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(strings.get("ok"))
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(strings.get("language"), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppLanguage.entries) { language ->
                    val selected = currentLang == language
                    val systemDefault = language == systemLang
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLangChange(language)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        },
                        border = if (selected) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        } else {
                                            Color.Transparent
                                        },
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = language.code.uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = language.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (systemDefault) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhoneAndroid,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.get("system_default"),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        shape = RoundedCornerShape(28.dp),
    )
}

@Composable
private fun AboutDialog(
    strings: Strings,
    onDismiss: () -> Unit,
) {
    var showUserAgreement by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.buttonShadow()) {
                Text(strings.get("ok"))
            }
        },
        title = { Text(strings.get("about")) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.get("about_desc"),
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 20.sp,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = { showUserAgreement = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = strings.get("user_agreement"),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        shape = RoundedCornerShape(28.dp),
    )

    if (showUserAgreement) {
        UserAgreementDialog(
            strings = strings,
            onDismiss = { showUserAgreement = false },
        )
    }
}

package com.blackstack.beatbox.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.EQPreset
import com.blackstack.beatbox.audio.CrossfadeCurve
import com.blackstack.beatbox.audio.EQ_BAND_LABELS
import com.blackstack.beatbox.audio.EQ_MAX_DB
import com.blackstack.beatbox.audio.EQ_MIN_DB
import com.blackstack.beatbox.audio.EQ_PREAMP_MAX_DB
import com.blackstack.beatbox.audio.EQ_PREAMP_MIN_DB
import com.blackstack.beatbox.audio.ReverbEnvironment
import com.blackstack.beatbox.audio.SpatialAudioConfig
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.audio.VisualizerStyle
import java.io.File

/** Hakkında ekranındaki güncelleme denetiminin durumu. */
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data object Failed : UpdateUiState
    data class Available(val update: DesktopUpdate) : UpdateUiState

    /** Kurulum paketi indiriliyor; [progress] 0..1 arası. */
    data class Downloading(val update: DesktopUpdate, val progress: Float) : UpdateUiState

    /** Paket indirildi; kurulum için uygulama yeniden başlatılacak. */
    data class ReadyToInstall(val installer: File) : UpdateUiState
}

private enum class DesktopSettingsCategory(val icon: ImageVector) {
    ALL(Icons.Rounded.GridView),
    APPEARANCE(Icons.Rounded.Palette),
    PLAYBACK(Icons.Rounded.PlayCircle),
    LIBRARY(Icons.Rounded.LibraryMusic),
    CONNECT_BACKUP(Icons.Rounded.Devices),
    LANGUAGE(Icons.Rounded.Translate),
    ABOUT(Icons.Rounded.Info),
}

@Composable
private fun desktopAccent(dark: Color, light: Color): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) dark else light

/**
 * Masaüstü ayarları.
 *
 * Kategori filtreleme ve anlık arama destekli, renk kodlu ikon rozetli
 * gruplanmış masaüstü ayar ekranı.
 */
@Composable
fun SettingsPage(
    strings: Strings,
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    theme: DesktopTheme,
    onThemeChange: (DesktopTheme) -> Unit,
    visualizerEnabled: Boolean,
    onVisualizerChange: (Boolean) -> Unit,
    visualizerStyle: VisualizerStyle = VisualizerStyle.BARS,
    onVisualizerStyleChange: (VisualizerStyle) -> Unit = {},
    closeToTray: Boolean,
    onCloseToTrayChange: (Boolean) -> Unit,
    glassEnabled: Boolean,
    onGlassEnabledChange: (Boolean) -> Unit,
    motionBlurEnabled: Boolean,
    onMotionBlurEnabledChange: (Boolean) -> Unit,
    motionBlurLevel: DesktopMotionBlurLevel,
    onMotionBlurLevelChange: (DesktopMotionBlurLevel) -> Unit,
    hapticEnabled: Boolean,
    onHapticEnabledChange: (Boolean) -> Unit,
    hapticLevel: DesktopHapticLevel,
    onHapticLevelChange: (DesktopHapticLevel) -> Unit,
    minDurationSeconds: Int,
    onMinDurationChange: (Int) -> Unit,
    downloadCovers: Boolean,
    onDownloadCoversChange: (Boolean) -> Unit,
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit,
    performanceMode: Boolean,
    onPerformanceModeChange: (Boolean) -> Unit,
    shakeToShuffle: Boolean,
    onShakeToShuffleChange: (Boolean) -> Unit,
    crossfadeSeconds: Float,
    onCrossfadeChange: (Float) -> Unit,
    crossfadeCurve: CrossfadeCurve = CrossfadeCurve.CONSTANT_POWER,
    onCrossfadeCurveChange: (CrossfadeCurve) -> Unit = {},
    replayGain: Boolean,
    onReplayGainChange: (Boolean) -> Unit,
    audioDevices: List<AudioDevice>,
    outputDeviceId: String,
    onOutputDeviceChange: (String) -> Unit,
    eqPreset: EQPreset,
    onEqPresetChange: (EQPreset) -> Unit,
    customEqLow: Float = 0f,
    customEqMid: Float = 0f,
    customEqHigh: Float = 0f,
    onCustomEqChange: (Float, Float, Float) -> Unit = { _, _, _ -> },
    tenBandEq: List<Float> = List(EQ_BAND_LABELS.size) { 0f },
    onTenBandEqChange: (List<Float>) -> Unit = {},
    preampDb: Float = 0f,
    onPreampDbChange: (Float) -> Unit = {},
    channelBalance: Float = 0f,
    onChannelBalanceChange: (Float) -> Unit = {},
    spatialConfig: SpatialAudioConfig = SpatialAudioConfig(),
    onSpatialConfigChange: (SpatialAudioConfig) -> Unit = {},
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    folder: File?,
    trackCount: Int,
    totalSeconds: Double,
    onChooseFolder: () -> Unit,
    onRefresh: () -> Unit,
    sleepMinutes: Int,
    onSleepMinutes: (Int) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    connectEnabled: Boolean = false,
    connectAddress: String = "127.0.0.1",
    connectPort: Int = 47821,
    connectPin: String = "",
    connectError: String? = null,
    onConnectEnabledChange: (Boolean) -> Unit = {},
    onConnectPinRegenerate: () -> Unit = {},
    onOpenConnectPage: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    sleepRemaining: Long?,
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf(DesktopSettingsCategory.ALL) }

    val violet = desktopAccent(Color(0xFFB388FF), Color(0xFF6D28D9))
    val cyan = desktopAccent(Color(0xFF00E5FF), Color(0xFF008394))
    val emerald = desktopAccent(Color(0xFF00E676), Color(0xFF058A49))
    val amber = desktopAccent(Color(0xFFFFB300), Color(0xFFB45309))
    val magenta = desktopAccent(Color(0xFFFF4081), Color(0xFFDB2777))
    val cobalt = desktopAccent(Color(0xFF448AFF), Color(0xFF1D4ED8))
    val teal = desktopAccent(Color(0xFF1DE9B6), Color(0xFF0F766E))

    val needle = searchQuery.trim().lowercase()
    fun matches(vararg texts: String): Boolean =
        needle.isEmpty() || texts.any { it.lowercase().contains(needle) }
    fun showSection(cat: DesktopSettingsCategory): Boolean =
        needle.isNotEmpty() || activeCategory == DesktopSettingsCategory.ALL || activeCategory == cat

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.get("settings_search")) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = cyan)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.get("close"))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        )
        if (needle.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesktopSettingsCategory.entries.forEach { cat ->
                    val label = when (cat) {
                        DesktopSettingsCategory.ALL -> strings.get("all")
                        DesktopSettingsCategory.APPEARANCE -> strings.dt("appearance")
                        DesktopSettingsCategory.PLAYBACK -> strings.dt("playback_section")
                        DesktopSettingsCategory.LIBRARY -> strings.get("library")
                        DesktopSettingsCategory.CONNECT_BACKUP -> "${strings.get("connect_title")} · ${strings.get("backup_section")}"
                        DesktopSettingsCategory.LANGUAGE -> strings.get("language")
                        DesktopSettingsCategory.ABOUT -> strings.get("about")
                    }
                    val selected = activeCategory == cat
                    val catTint = when (cat) {
                        DesktopSettingsCategory.ALL -> MaterialTheme.colorScheme.primary
                        DesktopSettingsCategory.APPEARANCE -> violet
                        DesktopSettingsCategory.PLAYBACK -> cyan
                        DesktopSettingsCategory.LIBRARY -> amber
                        DesktopSettingsCategory.CONNECT_BACKUP -> cobalt
                        DesktopSettingsCategory.LANGUAGE -> magenta
                        DesktopSettingsCategory.ABOUT -> teal
                    }
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { activeCategory = cat },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) catTint.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) catTint.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selected) catTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) catTint else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        val showAppearanceSection = showSection(DesktopSettingsCategory.APPEARANCE) && matches(
            strings.dt("appearance"), strings.dt("theme_mode"), strings.dt("accent_color"),
            strings.dt("accent_custom"), strings.dt("visualizer"), strings.get("visualizer_style"),
            strings.dt("close_to_tray"), strings.dt("glass_enabled"), strings.dt("motion_blur"),
            strings.dt("transition_haptic"),
        )
        if (showAppearanceSection) {
        SettingsGroup(strings.dt("appearance"), icon = Icons.Rounded.Palette, accentColor = violet) {
            SettingsRow(
                icon = Icons.Rounded.DarkMode,
                title = strings.dt("theme_mode"),
                subtitle = when (theme.mode) {
                    DesktopThemeMode.DARK -> strings.dt("theme_dark")
                    DesktopThemeMode.LIGHT -> strings.dt("theme_light")
                    DesktopThemeMode.AMOLED -> strings.dt("theme_amoled")
                    DesktopThemeMode.PURE_BLACK -> strings.dt("theme_amoled")
                    DesktopThemeMode.AUTO -> strings.dt("theme_auto")
                    DesktopThemeMode.ALBUM_ART -> strings.dt("theme_album_art")
                },
                iconTint = violet,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesktopThemeMode.values().forEach { mode ->
                        Chip(
                            text = when (mode) {
                                DesktopThemeMode.DARK -> strings.dt("theme_dark")
                                DesktopThemeMode.LIGHT -> strings.dt("theme_light")
                                DesktopThemeMode.AMOLED -> strings.dt("theme_amoled")
                                DesktopThemeMode.PURE_BLACK -> strings.dt("theme_amoled")
                                DesktopThemeMode.AUTO -> strings.dt("theme_auto")
                                DesktopThemeMode.ALBUM_ART -> strings.dt("theme_album_art")
                            },
                            selected = theme.mode == mode,
                            onClick = { onThemeChange(theme.copy(mode = mode)) },
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = strings.dt("accent_color"),
                subtitle = AccentPalette[theme.accentIndex.coerceIn(0, AccentPalette.lastIndex)].label,
                iconTint = cyan,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPalette.forEachIndexed { index, option ->
                        val selected = theme.accentIndex == index
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(option.color, CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                )
                                .clickable { onThemeChange(theme.copy(accentIndex = index)) }
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Colorize,
                title = strings.dt("accent_custom"),
                subtitle = strings.dt("accent_custom_desc"),
                iconTint = magenta,
            ) {
                var hex by remember {
                    mutableStateOf(
                        theme.customAccent?.let {
                            "#%06X".format((it.toArgbInt() shr 8) and 0xFFFFFF)
                        } ?: ""
                    )
                }
                OutlinedTextField(
                    value = hex,
                    onValueChange = { newHex ->
                        hex = newHex
                        val clean = newHex.removePrefix("#").trim()
                        if (clean.length == 6) {
                            clean.toIntOrNull(16)?.let { intVal ->
                                val color = Color(
                                    ((intVal shr 16) and 0xFF) / 255f,
                                    ((intVal shr 8) and 0xFF) / 255f,
                                    (intVal and 0xFF) / 255f,
                                )
                                onThemeChange(theme.copy(customAccent = color))
                            }
                        }
                    },
                    label = { Text(strings.dt("accent_hex")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Equalizer,
                title = strings.dt("visualizer"),
                subtitle = strings.dt("visualizer_desc"),
                iconTint = cyan,
            ) {
                Switch(checked = visualizerEnabled, onCheckedChange = onVisualizerChange)
            }
            if (visualizerEnabled) {
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = strings.get("visualizer_style"),
                    subtitle = "",
                    iconTint = teal,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VisualizerStyle.entries.forEach { style ->
                            val label = when (style) {
                                VisualizerStyle.BARS -> strings.get("viz_style_bars")
                                VisualizerStyle.AURORA_WAVE -> strings.get("viz_style_wave")
                                VisualizerStyle.RADIAL_RING -> strings.get("viz_style_radial")
                                VisualizerStyle.MINIMAL_LINE -> strings.get("viz_style_line")
                            }
                            Chip(
                                text = label,
                                selected = visualizerStyle == style,
                                onClick = { onVisualizerStyleChange(style) },
                            )
                        }
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Minimize,
                title = strings.dt("close_to_tray"),
                subtitle = strings.dt("close_to_tray_desc"),
                iconTint = amber,
            ) {
                Switch(checked = closeToTray, onCheckedChange = onCloseToTrayChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Layers,
                title = strings.dt("glass_enabled"),
                subtitle = strings.dt("glass_enabled_desc"),
                iconTint = violet,
            ) {
                Switch(checked = glassEnabled, onCheckedChange = onGlassEnabledChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.BlurOn,
                title = strings.dt("motion_blur"),
                subtitle = strings.dt("motion_blur_desc"),
                iconTint = cyan,
            ) {
                Switch(checked = motionBlurEnabled, onCheckedChange = onMotionBlurEnabledChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = strings.dt("motion_blur_level"),
                subtitle = strings.dt(motionBlurLevel.labelKey),
                iconTint = cobalt,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesktopMotionBlurLevel.values().forEach { level ->
                        Chip(
                            text = strings.dt(level.labelKey),
                            selected = motionBlurLevel == level,
                            onClick = { onMotionBlurLevelChange(level) },
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Vibration,
                title = strings.dt("transition_haptic"),
                subtitle = strings.dt("transition_haptic_desc"),
                iconTint = emerald,
            ) {
                Switch(checked = hapticEnabled, onCheckedChange = onHapticEnabledChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Speed,
                title = strings.dt("haptic_level"),
                subtitle = strings.dt(hapticLevel.labelKey),
                iconTint = emerald,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesktopHapticLevel.values().forEach { level ->
                        Chip(
                            text = strings.dt(level.labelKey),
                            selected = hapticLevel == level,
                            onClick = { onHapticLevelChange(level) },
                        )
                    }
                }
            }
        }
        }

        val showPlaybackSection = showSection(DesktopSettingsCategory.PLAYBACK) && matches(
            strings.dt("playback_section"), strings.dt("crossfade"), strings.dt("playback_speed"),
            strings.get("performance_mode"), strings.get("shake_to_shuffle"), strings.dt("output_device"),
            strings.dt("replay_gain"), strings.get("equalizer"), strings.dt("volume"),
            strings.get("sleep_timer"), strings.get("keep_screen_on"),
        )
        if (showPlaybackSection) {
        SettingsGroup(strings.dt("playback_section"), icon = Icons.Rounded.PlayCircle, accentColor = cyan) {
            SettingsRow(
                icon = Icons.Rounded.SwapHoriz,
                title = strings.dt("crossfade"),
                subtitle = strings.dt("crossfade_desc"),
                iconTint = cobalt,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f, 2f, 4f, 6f, 8f, 12f).forEach { seconds ->
                        val label = if (seconds == 0f) {
                            strings.dt("gapless")
                        } else {
                            strings.dt("crossfade_value").format(seconds.toInt())
                        }
                        Chip(
                            text = label,
                            selected = crossfadeSeconds == seconds,
                            onClick = { onCrossfadeChange(seconds) },
                        )
                    }
                }
            }
            if (crossfadeSeconds > 0f) {
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = strings.get("crossfade_curve"),
                    subtitle = when (crossfadeCurve) {
                        CrossfadeCurve.CONSTANT_POWER -> strings.get("crossfade_curve_power")
                        CrossfadeCurve.S_CURVE -> strings.get("crossfade_curve_scurve")
                        CrossfadeCurve.DJ_SMOOTH -> strings.get("crossfade_curve_dj")
                        CrossfadeCurve.LINEAR -> strings.get("crossfade_curve_linear")
                    },
                    iconTint = cobalt,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CrossfadeCurve.entries.forEach { curve ->
                            val label = when (curve) {
                                CrossfadeCurve.CONSTANT_POWER -> strings.get("crossfade_curve_power")
                                CrossfadeCurve.S_CURVE -> strings.get("crossfade_curve_scurve")
                                CrossfadeCurve.DJ_SMOOTH -> strings.get("crossfade_curve_dj")
                                CrossfadeCurve.LINEAR -> strings.get("crossfade_curve_linear")
                            }
                            Chip(
                                text = label,
                                selected = crossfadeCurve == curve,
                                onClick = { onCrossfadeCurveChange(curve) },
                            )
                        }
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.FastForward,
                title = strings.dt("playback_speed"),
                subtitle = strings.dt("playback_speed_desc"),
                iconTint = cyan,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                        val label = if (speed == 1f) {
                            "1×"
                        } else {
                            "${speed.toString().trimEnd('0').trimEnd('.')}×"
                        }
                        Chip(
                            text = label,
                            selected = kotlin.math.abs(playbackSpeed - speed) < 0.001f,
                            onClick = { onPlaybackSpeedChange(speed) },
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Bolt,
                title = strings.get("performance_mode"),
                subtitle = strings.dt("performance_mode_desc"),
                iconTint = amber,
            ) {
                Switch(checked = performanceMode, onCheckedChange = onPerformanceModeChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Shuffle,
                title = strings.get("shake_to_shuffle"),
                subtitle = strings.dt("shake_to_shuffle_desc"),
                iconTint = emerald,
            ) {
                Switch(checked = shakeToShuffle, onCheckedChange = onShakeToShuffleChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Headphones,
                title = strings.dt("output_device"),
                subtitle = strings.dt("output_device_desc"),
                iconTint = cobalt,
            ) {
                var open by remember { mutableStateOf(false) }
                val selectedName = audioDevices.firstOrNull { it.id == outputDeviceId }?.name
                    ?: strings.dt("output_device_default")
                Box {
                    Chip(text = selectedName, selected = true, onClick = { open = true })
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        DropdownMenuItem(
                            text = { Text(strings.dt("output_device_default"), fontSize = 12.sp) },
                            onClick = {
                                onOutputDeviceChange(AudioDevices.DEFAULT_ID)
                                open = false
                            },
                        )
                        audioDevices.forEach { device ->
                            DropdownMenuItem(
                                text = { Text(device.name, fontSize = 12.sp, maxLines = 1) },
                                onClick = {
                                    onOutputDeviceChange(device.id)
                                    open = false
                                },
                            )
                        }
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = strings.dt("replay_gain"),
                subtitle = strings.dt("replay_gain_desc"),
                iconTint = teal,
            ) {
                Switch(checked = replayGain, onCheckedChange = onReplayGainChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.GraphicEq,
                title = strings.get("equalizer"),
                subtitle = strings.getEQPresetDesc(eqPreset),
                iconTint = violet,
            ) {
                Text(
                    text = strings.getEQPresetLabel(eqPreset),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
            }
            EQPreset.values().forEach { preset ->
                SettingsDivider()
                PresetRow(
                    strings = strings,
                    preset = preset,
                    selected = preset == eqPreset,
                    onClick = { onEqPresetChange(preset) },
                )
            }
            if (eqPreset == EQPreset.CUSTOM) {
                SettingsDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = strings.get("eq_ten_band"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    EQ_BAND_LABELS.chunked(5).forEachIndexed { rowIdx, labels ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            labels.forEachIndexed { colIdx, label ->
                                val bandIdx = rowIdx * 5 + colIdx
                                val valDb = tenBandEq.getOrElse(bandIdx) { 0f }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${label}Hz: ${if (valDb > 0f) "+" else ""}${valDb.toInt()}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Slider(
                                        value = valDb,
                                        onValueChange = { updated ->
                                            val mutable = tenBandEq.toMutableList()
                                            while (mutable.size < EQ_BAND_LABELS.size) mutable.add(0f)
                                            mutable[bandIdx] = updated
                                            onTenBandEqChange(mutable)
                                        },
                                        valueRange = EQ_MIN_DB..EQ_MAX_DB,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = strings.get("eq_preamp"),
                subtitle = "${if (preampDb > 0f) "+" else ""}${"%.1f".format(preampDb)} dB",
                iconTint = violet,
            ) {
                Slider(
                    value = preampDb,
                    onValueChange = onPreampDbChange,
                    valueRange = EQ_PREAMP_MIN_DB..EQ_PREAMP_MAX_DB,
                    modifier = Modifier.width(180.dp),
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.SwapHoriz,
                title = strings.get("eq_balance"),
                subtitle = when {
                    channelBalance < -0.05f -> "${strings.get("eq_balance_left")} ${(-channelBalance * 100).toInt()}%"
                    channelBalance > 0.05f -> "${strings.get("eq_balance_right")} ${(channelBalance * 100).toInt()}%"
                    else -> strings.get("eq_balance_center")
                },
                iconTint = cyan,
            ) {
                Slider(
                    value = channelBalance,
                    onValueChange = { onChannelBalanceChange(if (kotlin.math.abs(it) < 0.06f) 0f else it) },
                    valueRange = -1f..1f,
                    modifier = Modifier.width(180.dp),
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.GraphicEq,
                title = strings.get("reverb_mode"),
                subtitle = strings.get("spatial_audio_title"),
                iconTint = violet,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReverbEnvironment.entries.forEach { env ->
                        val key = when (env) {
                            ReverbEnvironment.NONE -> "reverb_none"
                            ReverbEnvironment.SMALL_ROOM -> "reverb_small_room"
                            ReverbEnvironment.STUDIO -> "reverb_studio"
                            ReverbEnvironment.CONCERT_HALL -> "reverb_concert_hall"
                            ReverbEnvironment.LARGE_ARENA -> "reverb_arena"
                        }
                        Chip(
                            text = strings.get(key),
                            selected = spatialConfig.reverb == env,
                            onClick = { onSpatialConfigChange(spatialConfig.copy(reverb = env)) },
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Nightlight,
                title = strings.get("night_mode_drc"),
                subtitle = strings.get("night_mode_drc_desc"),
                iconTint = amber,
            ) {
                Switch(
                    checked = spatialConfig.nightModeDrc,
                    onCheckedChange = { onSpatialConfigChange(spatialConfig.copy(nightModeDrc = it)) },
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Headphones,
                title = strings.get("mono_audio"),
                subtitle = strings.get("mono_audio_desc"),
                iconTint = teal,
            ) {
                Switch(
                    checked = spatialConfig.monoAudio,
                    onCheckedChange = { onSpatialConfigChange(spatialConfig.copy(monoAudio = it)) },
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = strings.dt("volume"),
                subtitle = "${(volume * 100).toInt()}%",
                iconTint = emerald,
            ) {
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    modifier = Modifier.width(180.dp),
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Nightlight,
                title = strings.get("sleep_timer"),
                subtitle = sleepRemaining?.let { formatLongTime(it / 1000.0) }
                    ?: if (sleepMinutes == 0) strings.dt("sleep_timer_off") else "$sleepMinutes ${strings.dt("min_short")}",
                iconTint = amber,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 15, 30, 60, 90).forEach { minutes ->
                        Chip(
                            text = if (minutes == 0) strings.dt("sleep_timer_off") else "$minutes",
                            selected = sleepMinutes == minutes,
                            onClick = { onSleepMinutes(minutes) },
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.BrightnessHigh,
                title = strings.get("keep_screen_on"),
                subtitle = strings.dt("keep_screen_on_desc"),
                iconTint = amber,
            ) {
                Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange)
            }
        }
        }

        val showConnectSection = showSection(DesktopSettingsCategory.CONNECT_BACKUP) && matches(
            strings.get("connect_title"), strings.get("connect_enable"), strings.get("connect_desc"),
            strings.get("listen_together_title"), strings.get("listen_together_desc"),
        )
        if (showConnectSection) {
        SettingsGroup(strings.get("connect_title"), icon = Icons.Rounded.Devices, accentColor = cobalt) {
            SettingsRow(
                icon = Icons.Rounded.Podcasts,
                title = strings.get("listen_together_title"),
                subtitle = strings.get("listen_together_desc"),
                iconTint = violet,
            ) {
                Chip(
                    text = strings.dt("connect_open_panel"),
                    selected = false,
                    onClick = onOpenConnectPage,
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Devices,
                title = strings.get("connect_enable"),
                subtitle = strings.get("connect_desc"),
                iconTint = cobalt,
            ) {
                Switch(checked = connectEnabled, onCheckedChange = onConnectEnabledChange)
            }
            if (!connectError.isNullOrBlank()) {
                SettingsDivider()
                Text(
                    text = strings.dt("connect_start_failed").replace("%s", connectError),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            if (connectEnabled) {
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Key,
                    title = "${strings.get("connect_address")}: $connectAddress:$connectPort",
                    subtitle = "${strings.get("connect_pin")}: $connectPin",
                    iconTint = cyan,
                ) {
                    Chip(
                        text = strings.get("refresh"),
                        selected = false,
                        onClick = onConnectPinRegenerate,
                    )
                }
            }
        }
        }

        val showBackupSection = showSection(DesktopSettingsCategory.CONNECT_BACKUP) && matches(
            strings.get("backup_section"), strings.get("backup_export"), strings.get("backup_import"),
        )
        if (showBackupSection) {
        SettingsGroup(strings.get("backup_section"), icon = Icons.Rounded.CloudUpload, accentColor = teal) {
            SettingsRow(
                icon = Icons.Rounded.CloudUpload,
                title = strings.get("backup_export"),
                subtitle = strings.get("backup_export_desc"),
                iconTint = teal,
            ) {
                Chip(text = strings.get("backup_export"), selected = false, onClick = onExportBackup)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Restore,
                title = strings.get("backup_import"),
                subtitle = strings.get("backup_import_desc"),
                iconTint = cobalt,
            ) {
                Chip(text = strings.get("backup_import"), selected = false, onClick = onImportBackup)
            }
        }
        }

        val showLibrarySection = showSection(DesktopSettingsCategory.LIBRARY) && matches(
            strings.get("library"), strings.get("folders"), strings.dt("refresh_library"),
            strings.dt("download_covers"), strings.dt("min_duration"), strings.get("songs"),
        )
        if (showLibrarySection) {
        SettingsGroup(strings.get("library"), icon = Icons.Rounded.LibraryMusic, accentColor = amber) {
            SettingsRow(
                icon = Icons.Rounded.FolderOpen,
                title = strings.get("folders"),
                subtitle = folder?.absolutePath ?: strings.dt("no_folder"),
                iconTint = amber,
            ) {
                Chip(text = strings.get("folders"), selected = false, onClick = onChooseFolder)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Sync,
                title = strings.dt("refresh_library"),
                subtitle = strings.dt("refresh_library_desc"),
                iconTint = emerald,
            ) {
                Chip(text = strings.get("refresh"), selected = false, onClick = onRefresh)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.CloudDownload,
                title = strings.dt("download_covers"),
                subtitle = strings.dt("download_covers_desc"),
                iconTint = cyan,
            ) {
                Switch(checked = downloadCovers, onCheckedChange = onDownloadCoversChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Timer,
                title = strings.dt("min_duration"),
                subtitle = if (minDurationSeconds == 0) {
                    strings.dt("min_duration_desc")
                } else {
                    strings.dt("min_duration_value").format(minDurationSeconds / 60)
                },
                iconTint = amber,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 30, 60, 120, 300).forEach { seconds ->
                        val label = when {
                            seconds == 0 -> strings.dt("min_duration_off")
                            seconds < 60 -> "$seconds ${strings.dt("sec_short")}"
                            else -> "${seconds / 60} ${strings.dt("min_short")}"
                        }
                        Chip(
                            text = label,
                            selected = minDurationSeconds == seconds,
                            onClick = { onMinDurationChange(seconds) },
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.LibraryMusic,
                title = strings.get("songs"),
                subtitle = "$trackCount ${strings.dt("tracks")} · ${formatLongTime(totalSeconds)}",
                iconTint = violet,
            ) {}
        }
        }

        val showLanguageSection = showSection(DesktopSettingsCategory.LANGUAGE) && matches(
            strings.get("language"), language.label,
        )
        if (showLanguageSection) {
        SettingsGroup(strings.get("language"), icon = Icons.Rounded.Translate, accentColor = magenta) {
            SettingsRow(
                icon = Icons.Rounded.Translate,
                title = strings.get("language"),
                subtitle = language.label,
                iconTint = magenta,
            ) {}
            Spacer(Modifier.height(4.dp))
            AppLanguage.values().toList().chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { option ->
                        Chip(
                            text = option.label,
                            selected = option == language,
                            onClick = { onLanguage(option) },
                        )
                    }
                }
            }
        }
        }

        var showTermsDialog by remember { mutableStateOf(false) }

        val showAboutSection = showSection(DesktopSettingsCategory.ABOUT) && matches(
            strings.get("about"), "neuro", strings.get("update_check"),
            strings.dt("supported_formats"), strings.get("user_agreement"),
        )
        if (showAboutSection) {
        SettingsGroup(strings.get("about"), icon = Icons.Rounded.Info, accentColor = teal) {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "Neuro ${DesktopUpdateChecker.VERSION_NAME}",
                subtitle = "BlackStack Labs · ${strings.dt("desktop_build")}",
                iconTint = cobalt,
            ) {}
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.SystemUpdate,
                title = strings.get("update_check"),
                subtitle = when (val state = updateState) {
                    UpdateUiState.Idle, UpdateUiState.Checking -> strings.get("update_check_desc")
                    UpdateUiState.UpToDate -> strings.get("update_up_to_date")
                    UpdateUiState.Failed -> strings.get("update_check_failed")
                    is UpdateUiState.Available ->
                        "${strings.get("update_version")}: ${state.update.versionName}"
                    is UpdateUiState.Downloading ->
                        "${strings.get("update_downloading")} ${(state.progress * 100).toInt()}%"
                    is UpdateUiState.ReadyToInstall -> strings.get("update_ready")
                },
                iconTint = emerald,
            ) {
                when (val state = updateState) {
                    is UpdateUiState.Available -> Chip(
                        text = strings.get("update_download"),
                        selected = true,
                        onClick = onDownloadUpdate,
                    )
                    is UpdateUiState.Downloading -> Chip(
                        text = "${(state.progress * 100).toInt()}%",
                        selected = false,
                        onClick = {},
                    )
                    is UpdateUiState.ReadyToInstall -> Chip(
                        text = strings.get("update_install"),
                        selected = true,
                        onClick = onInstallUpdate,
                    )
                    UpdateUiState.Checking -> Chip(text = "…", selected = false, onClick = {})
                    else -> Chip(
                        text = strings.get("update_check"),
                        selected = false,
                        onClick = onCheckUpdate,
                    )
                }
            }
            val pending = when (val state = updateState) {
                is UpdateUiState.Available -> state.update
                is UpdateUiState.Downloading -> state.update
                else -> null
            }
            if (pending != null && pending.changelog.isNotBlank()) {
                SettingsDivider()
                Text(
                    text = pending.changelog,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 52.dp, end = 8.dp, top = 2.dp, bottom = 12.dp),
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.AudioFile,
                title = strings.dt("supported_formats"),
                subtitle = "MP3, WAV, OGG, AIFF, AU",
                iconTint = violet,
            ) {}
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Description,
                title = strings.get("user_agreement"),
                subtitle = "Neuro · BlackStack Labs",
                iconTint = teal,
            ) {
                Chip(
                    text = strings.get("user_agreement"),
                    selected = false,
                    onClick = { showTermsDialog = true },
                )
            }
        }
        }

        if (!showAppearanceSection && !showPlaybackSection && !showConnectSection &&
            !showBackupSection && !showLibrarySection && !showLanguageSection && !showAboutSection
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.get("settings_no_results"),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (showTermsDialog) {
            AlertDialog(
                onDismissRequest = { showTermsDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.get("user_agreement"),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                text = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = strings.get("user_agreement_full"),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { showTermsDialog = false }) {
                        Text(strings.get("ok"))
                    }
                },
                shape = RoundedCornerShape(20.dp),
            )
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = title,
                color = accentColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.20f))
                .border(1.dp, iconTint.copy(alpha = 0.44f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 50.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = GlassAlphaLow))
    )
}

@Composable
private fun PresetRow(
    strings: Strings,
    preset: EQPreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 9.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .border(
                    width = 2.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(9.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = strings.getEQPresetLabel(preset),
                fontSize = 13.5.sp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                text = strings.getEQPresetDesc(preset),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

package com.blackstack.beatbox.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.EQPreset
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

/**
 * Masaüstü ayarları.
 *
 * Android'deki gruplanmış ayar ekranının masaüstü karşılığı: görünüm, ses,
 * kitaplık, zamanlayıcı, dil ve hakkında. Her satır gerçekten çalışır.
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
    onConnectEnabledChange: (Boolean) -> Unit = {},
    onConnectPinRegenerate: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    sleepRemaining: Long?,
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        SettingsGroup(strings.dt("appearance")) {
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = strings.dt("theme_mode"),
                subtitle = when (theme.mode) {
                    DesktopThemeMode.DARK -> strings.dt("theme_dark")
                    DesktopThemeMode.LIGHT -> strings.dt("theme_light")
                    DesktopThemeMode.AMOLED -> strings.dt("theme_amoled")
                    DesktopThemeMode.PURE_BLACK -> strings.dt("theme_amoled")
                    DesktopThemeMode.AUTO -> strings.dt("theme_auto")
                    DesktopThemeMode.ALBUM_ART -> strings.dt("theme_album_art")
                },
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
                icon = Icons.Rounded.Edit,
                title = strings.dt("accent_color"),
                subtitle = AccentPalette[theme.accentIndex.coerceIn(0, AccentPalette.lastIndex)].label,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPalette.forEachIndexed { index, option ->
                        val selected = theme.accentIndex == index
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(option.color, CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape,
                                )
                                .clickable { onThemeChange(theme.copy(accentIndex = index)) }
                        )
                    }
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Edit,
                title = strings.dt("accent_custom"),
                subtitle = strings.dt("accent_custom_desc"),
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
                icon = Icons.Rounded.Tune,
                title = strings.dt("visualizer"),
                subtitle = strings.dt("visualizer_desc"),
            ) {
                Switch(checked = visualizerEnabled, onCheckedChange = onVisualizerChange)
            }
            if (visualizerEnabled) {
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = strings.get("visualizer_style"),
                    subtitle = "",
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
            ) {
                Switch(checked = closeToTray, onCheckedChange = onCloseToTrayChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.FilterNone,
                title = strings.dt("glass_enabled"),
                subtitle = strings.dt("glass_enabled_desc"),
            ) {
                Switch(checked = glassEnabled, onCheckedChange = onGlassEnabledChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.BlurOn,
                title = strings.dt("motion_blur"),
                subtitle = strings.dt("motion_blur_desc"),
            ) {
                Switch(checked = motionBlurEnabled, onCheckedChange = onMotionBlurEnabledChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.BlurOn,
                title = strings.dt("motion_blur_level"),
                subtitle = strings.dt(motionBlurLevel.labelKey),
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
            ) {
                Switch(checked = hapticEnabled, onCheckedChange = onHapticEnabledChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Vibration,
                title = strings.dt("haptic_level"),
                subtitle = strings.dt(hapticLevel.labelKey),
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

        SettingsGroup(strings.dt("playback_section")) {
            SettingsRow(
                icon = Icons.Rounded.GraphicEq,
                title = strings.dt("crossfade"),
                subtitle = strings.dt("crossfade_desc"),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f, 2f, 4f, 6f).forEach { seconds ->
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
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Speed,
                title = strings.dt("playback_speed"),
                subtitle = strings.dt("playback_speed_desc"),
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
                icon = Icons.Rounded.Speed,
                title = strings.get("performance_mode"),
                subtitle = strings.dt("performance_mode_desc"),
            ) {
                Switch(checked = performanceMode, onCheckedChange = onPerformanceModeChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Shuffle,
                title = strings.get("shake_to_shuffle"),
                subtitle = strings.dt("shake_to_shuffle_desc"),
            ) {
                Switch(checked = shakeToShuffle, onCheckedChange = onShakeToShuffleChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.VolumeUp,
                title = strings.dt("output_device"),
                subtitle = strings.dt("output_device_desc"),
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
                icon = Icons.Rounded.VolumeUp,
                title = strings.dt("replay_gain"),
                subtitle = strings.dt("replay_gain_desc"),
            ) {
                Switch(checked = replayGain, onCheckedChange = onReplayGainChange)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = strings.get("equalizer"),
                subtitle = strings.getEQPresetDesc(eqPreset),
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
                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = strings.get("eq_band_low"),
                    subtitle = "${if (customEqLow > 0f) "+" else ""}${customEqLow.toInt()} dB",
                ) {
                    Slider(
                        value = customEqLow,
                        onValueChange = { onCustomEqChange(it, customEqMid, customEqHigh) },
                        valueRange = -10f..10f,
                        modifier = Modifier.width(180.dp),
                    )
                }
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = strings.get("eq_band_mid"),
                    subtitle = "${if (customEqMid > 0f) "+" else ""}${customEqMid.toInt()} dB",
                ) {
                    Slider(
                        value = customEqMid,
                        onValueChange = { onCustomEqChange(customEqLow, it, customEqHigh) },
                        valueRange = -10f..10f,
                        modifier = Modifier.width(180.dp),
                    )
                }
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = strings.get("eq_band_high"),
                    subtitle = "${if (customEqHigh > 0f) "+" else ""}${customEqHigh.toInt()} dB",
                ) {
                    Slider(
                        value = customEqHigh,
                        onValueChange = { onCustomEqChange(customEqLow, customEqMid, it) },
                        valueRange = -10f..10f,
                        modifier = Modifier.width(180.dp),
                    )
                }
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = strings.dt("volume"),
                subtitle = "${(volume * 100).toInt()}%",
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
                icon = Icons.Rounded.ScreenLockLandscape,
                title = strings.get("keep_screen_on"),
                subtitle = strings.dt("keep_screen_on_desc"),
            ) {
                Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange)
            }
        }

        SettingsGroup(strings.get("connect_title")) {
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = strings.get("connect_enable"),
                subtitle = strings.get("connect_desc"),
            ) {
                Switch(checked = connectEnabled, onCheckedChange = onConnectEnabledChange)
            }
            if (connectEnabled) {
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Refresh,
                    title = "${strings.get("connect_address")}: $connectAddress:$connectPort",
                    subtitle = "${strings.get("connect_pin")}: $connectPin",
                ) {
                    Chip(
                        text = strings.get("refresh"),
                        selected = false,
                        onClick = onConnectPinRegenerate,
                    )
                }
            }
        }

        SettingsGroup(strings.get("backup_section")) {
            SettingsRow(
                icon = Icons.Rounded.FolderOpen,
                title = strings.get("backup_export"),
                subtitle = strings.get("backup_export_desc"),
            ) {
                Chip(text = strings.get("backup_export"), selected = false, onClick = onExportBackup)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Refresh,
                title = strings.get("backup_import"),
                subtitle = strings.get("backup_import_desc"),
            ) {
                Chip(text = strings.get("backup_import"), selected = false, onClick = onImportBackup)
            }
        }

        SettingsGroup(strings.get("library")) {
            SettingsRow(
                icon = Icons.Rounded.FolderOpen,
                title = strings.get("folders"),
                subtitle = folder?.absolutePath ?: strings.dt("no_folder"),
            ) {
                Chip(text = strings.get("folders"), selected = false, onClick = onChooseFolder)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Refresh,
                title = strings.dt("refresh_library"),
                subtitle = strings.dt("refresh_library_desc"),
            ) {
                Chip(text = strings.get("refresh"), selected = false, onClick = onRefresh)
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = strings.dt("download_covers"),
                subtitle = strings.dt("download_covers_desc"),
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
                icon = Icons.Rounded.FolderOpen,
                title = strings.get("songs"),
                subtitle = "$trackCount ${strings.dt("tracks")} · ${formatLongTime(totalSeconds)}",
            ) {}
        }

        SettingsGroup(strings.get("language")) {
            SettingsRow(
                icon = Icons.Rounded.Language,
                title = strings.get("language"),
                subtitle = language.label,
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

        var showTermsDialog by remember { mutableStateOf(false) }

        SettingsGroup(strings.get("about")) {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "Neuro ${DesktopUpdateChecker.VERSION_NAME}",
                subtitle = "BlackStack Labs · ${strings.dt("desktop_build")}",
            ) {}
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Refresh,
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
                    modifier = Modifier.padding(start = 48.dp, end = 8.dp, top = 2.dp, bottom = 12.dp),
                )
            }
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = strings.dt("supported_formats"),
                subtitle = "MP3, WAV, OGG, AIFF, AU",
            ) {}
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Description,
                title = strings.get("user_agreement"),
                subtitle = "Neuro · BlackStack Labs",
            ) {
                Chip(
                    text = strings.get("user_agreement"),
                    selected = false,
                    onClick = { showTermsDialog = true },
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
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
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
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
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
            .padding(start = 48.dp)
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

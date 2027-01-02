/*
 * BeatBox Project (C) 2026
 *
 * Tam ekran oynatıcı stili ayar ekranı Metrolist'in `AppearanceSettingsRegistration.kt`
 * (PLAYER_STYLE) bölümünden (GPL-3.0) uyarlanmıştır.
 */

package com.blackstack.beatbox.ui.settings

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.audio.VisualizerStyle
import com.blackstack.beatbox.metadata.SongCanvasRepository
import com.blackstack.beatbox.ui.components.PREF_VISUALIZER_STYLE
import com.blackstack.beatbox.ui.components.loadVisualizerStyle
import com.blackstack.beatbox.ui.player.CanvasVideoCache
import com.blackstack.beatbox.ui.player.PlayerBackgroundStyle
import com.blackstack.beatbox.ui.player.PlayerSliderStyle
import com.blackstack.beatbox.ui.player.PlayerStylePreferences
import com.blackstack.beatbox.ui.player.PlayerThumbnailStyle
import com.blackstack.beatbox.ui.player.PlayerType
import com.blackstack.beatbox.ui.player.rememberPlayerStyleConfig
import kotlin.math.roundToInt

internal fun playerTypeLabel(strings: Strings, type: PlayerType): String = when (type) {
    PlayerType.MODERN -> strings.get("player_type_modern")
    PlayerType.VINTAGE -> strings.get("player_type_vintage")
    PlayerType.CLASSIC -> strings.get("player_type_classic")
}

internal fun playerBackgroundLabel(strings: Strings, style: PlayerBackgroundStyle): String = when (style) {
    PlayerBackgroundStyle.BLURRED_ARTWORK -> strings.get("blurred_artwork")
    PlayerBackgroundStyle.SOLID -> strings.get("background_solid")
    PlayerBackgroundStyle.GRADIENT -> strings.get("background_gradient")
    PlayerBackgroundStyle.ANIMATED_GRADIENT -> strings.get("animated_gradient")
    PlayerBackgroundStyle.LIQUID -> strings.get("background_liquid")
}

internal fun playerThumbnailLabel(strings: Strings, style: PlayerThumbnailStyle): String = when (style) {
    PlayerThumbnailStyle.COMPACT -> strings.get("compact_rounded")
    PlayerThumbnailStyle.FULLSCREEN -> strings.get("full_screen")
}

internal fun playerSliderLabel(strings: Strings, style: PlayerSliderStyle): String = when (style) {
    PlayerSliderStyle.WAVY -> strings.get("slider_wavy")
    PlayerSliderStyle.SQUIGGLY -> strings.get("slider_squiggly")
    PlayerSliderStyle.SLIM -> strings.get("slider_slim")
    PlayerSliderStyle.WAVEFORM -> strings.get("slider_waveform")
    PlayerSliderStyle.DEFAULT -> strings.get("slider_default")
}

private fun styleVisualizerLabel(strings: Strings, style: VisualizerStyle): String = when (style) {
    VisualizerStyle.BARS -> strings.get("viz_style_bars")
    VisualizerStyle.AURORA_WAVE -> strings.get("viz_style_wave")
    VisualizerStyle.RADIAL_RING -> strings.get("viz_style_radial")
    VisualizerStyle.MINIMAL_LINE -> strings.get("viz_style_line")
}

/**
 * Metrolist'teki "Oynatıcı stili" (`PLAYER_STYLE`) alt ekranı.
 * Tüm değişiklikler `PlayerStylePreferences` üzerinden anında kaydedilir ve açık oynatıcıya yansır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerStyleSettingsScreen(
    strings: Strings,
    prefs: SharedPreferences,
    ctx: Context,
    tempoViz: Boolean,
    onTempoVizChange: (Boolean) -> Unit,
    micLauncher: ActivityResultLauncher<String>?,
    librarySongs: List<AudioFile> = emptyList(),
    onBack: () -> Unit,
) {
    val config = rememberPlayerStyleConfig(prefs)
    var visualizerStyle by remember { mutableStateOf(loadVisualizerStyle(prefs)) }

    var showTypeDialog by remember { mutableStateOf(false) }
    var showThumbnailDialog by remember { mutableStateOf(false) }
    var showBackgroundDialog by remember { mutableStateOf(false) }
    var showSliderDialog by remember { mutableStateOf(false) }
    var showVizDialog by remember { mutableStateOf(false) }

    val updateConfig: ((com.blackstack.beatbox.ui.player.PlayerStyleConfig) -> com.blackstack.beatbox.ui.player.PlayerStyleConfig) -> Unit = { transform ->
        PlayerStylePreferences.save(prefs, transform(config))
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.statusBarsPadding()) {
            TopAppBar(
                title = { Text(strings.get("appearance_player_style"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.get("back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(Color.Transparent),
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            ) {
                item {
                    LivePlayerStylePreviewCard(
                        strings = strings,
                        config = config,
                        visualizerStyle = visualizerStyle,
                        tempoViz = tempoViz,
                    )
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("layout_section"),
                        headerIcon = Icons.Rounded.ViewCarousel,
                        accentColor = SettingsAccents.cyan(),
                    ) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Style,
                            title = strings.get("player_type"),
                            value = playerTypeLabel(strings, config.playerType),
                            showChevron = true,
                            iconTint = SettingsAccents.cyan(),
                            onClick = { showTypeDialog = true },
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.PhotoSizeSelectLarge,
                            title = strings.get("player_thumbnail_style"),
                            value = playerThumbnailLabel(strings, config.thumbnailStyle),
                            showChevron = true,
                            iconTint = SettingsAccents.violet(),
                            onClick = { showThumbnailDialog = true },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            title = strings.get("show_player_collapse_button"),
                            checked = config.showCollapseButton,
                            iconTint = SettingsAccents.cobalt(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(showCollapseButton = enabled) }
                            },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.VerticalAlignBottom,
                            title = strings.get("player_actions_at_bottom"),
                            subtitle = strings.get("player_actions_at_bottom_desc"),
                            checked = config.actionsAtBottom,
                            enabled = config.playerType != PlayerType.CLASSIC,
                            iconTint = SettingsAccents.teal(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(actionsAtBottom = enabled) }
                            },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.Fullscreen,
                            title = strings.get("immersive_player"),
                            subtitle = strings.get("immersive_player_desc"),
                            checked = config.immersivePlayer,
                            iconTint = SettingsAccents.cyan(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(immersivePlayer = enabled) }
                            },
                        )
                        if (config.playerType == PlayerType.MODERN) {
                            SettingsDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.CropSquare,
                                title = strings.get("use_rounded_rect_play_button"),
                                checked = config.useRoundedRectPlayButton,
                                iconTint = SettingsAccents.emerald(),
                                onCheckedChange = { enabled ->
                                    updateConfig { it.copy(useRoundedRectPlayButton = enabled) }
                                },
                            )
                        }
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.Contrast,
                            title = strings.get("monochrome_player_controls"),
                            subtitle = strings.get("monochrome_player_controls_desc"),
                            checked = config.monochromeControls,
                            iconTint = SettingsAccents.amber(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(monochromeControls = enabled) }
                            },
                        )
                        if (config.thumbnailStyle == PlayerThumbnailStyle.COMPACT) {
                            SettingsDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.Album,
                                title = strings.get("vinyl_mode"),
                                checked = config.vinylMode,
                                iconTint = SettingsAccents.magenta(),
                                onCheckedChange = { enabled ->
                                    updateConfig { it.copy(vinylMode = enabled) }
                                },
                            )
                        }
                    }
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("background_section"),
                        headerIcon = Icons.Rounded.Gradient,
                        accentColor = SettingsAccents.violet(),
                    ) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Gradient,
                            title = strings.get("player_background_style"),
                            value = playerBackgroundLabel(strings, config.backgroundStyle),
                            showChevron = true,
                            iconTint = SettingsAccents.violet(),
                            onClick = { showBackgroundDialog = true },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.Flare,
                            title = strings.get("ambient_edge_aura"),
                            subtitle = strings.get("ambient_edge_aura_desc"),
                            checked = config.ambientEdgeAura,
                            iconTint = SettingsAccents.magenta(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(ambientEdgeAura = enabled) }
                            },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = strings.get("tempo_visualization"),
                            checked = tempoViz,
                            iconTint = SettingsAccents.cyan(),
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val needsMic = ContextCompat.checkSelfPermission(
                                        ctx,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) != PackageManager.PERMISSION_GRANTED
                                    if (needsMic && micLauncher != null) {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        onTempoVizChange(true)
                                        prefs.edit { putBoolean("tempo_visualization", true) }
                                    }
                                } else {
                                    onTempoVizChange(false)
                                    prefs.edit { putBoolean("tempo_visualization", false) }
                                }
                            },
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.Equalizer,
                            title = strings.get("visualizer_style"),
                            value = styleVisualizerLabel(strings, visualizerStyle),
                            showChevron = true,
                            iconTint = SettingsAccents.emerald(),
                            onClick = { showVizDialog = true },
                        )
                    }
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("canvas_section"),
                        headerIcon = Icons.Rounded.Movie,
                        accentColor = SettingsAccents.magenta(),
                    ) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.Movie,
                            title = strings.get("canvas_enabled"),
                            subtitle = strings.get("canvas_enabled_desc"),
                            checked = config.canvasEnabled,
                            iconTint = SettingsAccents.magenta(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(canvasEnabled = enabled) }
                            },
                        )
                        if (config.canvasEnabled) {
                            SettingsDivider()
                            SettingsToggleRow(
                                icon = Icons.Rounded.CloudDownload,
                                title = strings.get("canvas_online_enabled"),
                                subtitle = strings.get("canvas_online_enabled_desc"),
                                checked = config.canvasOnlineEnabled,
                                iconTint = SettingsAccents.cobalt(),
                                onCheckedChange = { enabled ->
                                    updateConfig { it.copy(canvasOnlineEnabled = enabled) }
                                },
                            )
                            if (config.canvasOnlineEnabled) {
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.AutoFixHigh,
                                    title = strings.get("canvas_auto_scan"),
                                    subtitle = strings.get("canvas_auto_scan_desc"),
                                    checked = config.canvasAutoScan,
                                    iconTint = SettingsAccents.amber(),
                                    onCheckedChange = { enabled ->
                                        updateConfig { it.copy(canvasAutoScan = enabled) }
                                    },
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Wifi,
                                    title = strings.get("canvas_disable_mobile_data"),
                                    subtitle = strings.get("canvas_disable_mobile_data_desc"),
                                    checked = config.canvasDisableOnMobileData,
                                    iconTint = SettingsAccents.emerald(),
                                    onCheckedChange = { enabled ->
                                        updateConfig { it.copy(canvasDisableOnMobileData = enabled) }
                                    },
                                )
                                SettingsDivider()
                                val scanning = SongCanvasRepository.isScanning
                                val cachedCount = remember(librarySongs, SongCanvasRepository.cachedCountVersion) {
                                    SongCanvasRepository.cachedClipCount(ctx, librarySongs)
                                }
                                SettingsActionRow(
                                    icon = Icons.AutoMirrored.Rounded.ManageSearch,
                                    title = if (scanning) {
                                        strings.get("canvas_scan_stop")
                                    } else {
                                        strings.get("canvas_scan_library")
                                    },
                                    subtitle = if (scanning) {
                                        strings.get("canvas_scan_running")
                                    } else {
                                        strings.get("canvas_scan_library_desc")
                                    },
                                    value = if (scanning) {
                                        "${SongCanvasRepository.scanDone}/${SongCanvasRepository.scanTotal} · +${SongCanvasRepository.scanFound}"
                                    } else if (librarySongs.isNotEmpty()) {
                                        "$cachedCount/${librarySongs.size}"
                                    } else {
                                        null
                                    },
                                    showChevron = !scanning,
                                    iconTint = SettingsAccents.cyan(),
                                    onClick = {
                                        if (scanning) {
                                            SongCanvasRepository.cancelLibraryScan()
                                        } else if (librarySongs.isEmpty()) {
                                            Toast.makeText(
                                                ctx,
                                                strings.get("canvas_scan_empty"),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        } else {
                                            SongCanvasRepository.startLibraryScan(
                                                context = ctx,
                                                songs = librarySongs,
                                                includeRetried = false,
                                            )
                                        }
                                    },
                                )
                            }
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.DeleteSweep,
                                title = strings.get("canvas_clear_cache"),
                                subtitle = strings.get("canvas_clear_cache_desc"),
                                showChevron = false,
                                iconTint = SettingsAccents.coral(),
                                onClick = {
                                    SongCanvasRepository.clearOnlineCache(ctx)
                                    CanvasVideoCache.clear(ctx)
                                    Toast.makeText(
                                        ctx,
                                        strings.get("canvas_cache_cleared"),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )
                        }
                    }
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("progress_bar"),
                        headerIcon = Icons.Rounded.LinearScale,
                        accentColor = SettingsAccents.emerald(),
                    ) {
                        SettingsActionRow(
                            icon = Icons.Rounded.LinearScale,
                            title = strings.get("slider_style"),
                            value = playerSliderLabel(strings, config.sliderStyle),
                            showChevron = true,
                            iconTint = SettingsAccents.emerald(),
                            onClick = { showSliderDialog = true },
                        )
                        val thicknessAdjustable = config.sliderStyle == PlayerSliderStyle.WAVY ||
                            config.sliderStyle == PlayerSliderStyle.SQUIGGLY ||
                            config.sliderStyle == PlayerSliderStyle.SLIM
                        SettingsDivider()
                        SettingsSliderRow(
                            icon = Icons.Rounded.LineWeight,
                            title = strings.get("slider_track_thickness"),
                            valueLabel = strings.get("dp_value").replace("%d", config.sliderThicknessDp.roundToInt().toString()),
                            value = config.sliderThicknessDp,
                            defaultValue = 4f,
                            range = 2f..10f,
                            steps = 7,
                            resetLabel = strings.get("reset_default"),
                            enabled = thicknessAdjustable,
                            iconTint = SettingsAccents.teal(),
                            onValueChange = { thickness ->
                                updateConfig { it.copy(sliderThicknessDp = thickness.roundToInt().toFloat()) }
                            },
                        )
                    }
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("song_gestures"),
                        headerIcon = Icons.Rounded.SwipeRight,
                        accentColor = SettingsAccents.amber(),
                    ) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.SwipeRight,
                            title = strings.get("enable_swipe_to_change_track"),
                            checked = config.swipeThumbnail,
                            iconTint = SettingsAccents.amber(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(swipeThumbnail = enabled) }
                            },
                        )
                        SettingsDivider()
                        SettingsSliderRow(
                            icon = Icons.Rounded.Tune,
                            title = strings.get("swipe_sensitivity"),
                            valueLabel = "${config.swipeSensitivity.roundToInt()}%",
                            value = config.swipeSensitivity,
                            defaultValue = 50f,
                            range = 0f..100f,
                            steps = 19,
                            resetLabel = strings.get("reset_default"),
                            enabled = config.swipeThumbnail,
                            iconTint = SettingsAccents.amber(),
                            onValueChange = { value ->
                                updateConfig { it.copy(swipeSensitivity = value.roundToInt().toFloat()) }
                            },
                        )
                        SettingsDivider()
                        SettingsSliderRow(
                            icon = Icons.Rounded.Forward10,
                            title = strings.get("seek_duration"),
                            valueLabel = strings.get("seconds_short").replace("%d", config.seekDurationSeconds.toString()),
                            value = config.seekDurationSeconds.toFloat(),
                            defaultValue = 10f,
                            range = 5f..30f,
                            steps = 4,
                            resetLabel = strings.get("reset_default"),
                            iconTint = SettingsAccents.cyan(),
                            onValueChange = { seconds ->
                                updateConfig { it.copy(seekDurationSeconds = seconds.roundToInt()) }
                            },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.FastForward,
                            title = strings.get("seek_seconds_addup"),
                            subtitle = strings.get("seek_seconds_addup_desc"),
                            checked = config.seekExtraSeconds,
                            iconTint = SettingsAccents.cobalt(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(seekExtraSeconds = enabled) }
                            },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.Subtitles,
                            title = strings.get("lyrics_show_on_player"),
                            checked = config.showLyricsOnPlayer,
                            iconTint = SettingsAccents.violet(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(showLyricsOnPlayer = enabled) }
                            },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.VerticalAlignTop,
                            title = strings.get("lyrics_active_above_artwork"),
                            checked = config.activeLyricsAboveArtwork,
                            enabled = config.showLyricsOnPlayer,
                            iconTint = SettingsAccents.magenta(),
                            onCheckedChange = { enabled ->
                                updateConfig { it.copy(activeLyricsAboveArtwork = enabled) }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showTypeDialog) {
        SettingsChoiceDialog(
            title = strings.get("player_type"),
            choices = PlayerType.entries.map { type ->
                SettingsChoice(
                    id = type.name,
                    label = playerTypeLabel(strings, type),
                    preview = { PlayerTypePreview(type) },
                )
            },
            selectedId = config.playerType.name,
            strings = strings,
            onSelect = { id ->
                val chosen = PlayerType.valueOf(id)
                updateConfig {
                    it.copy(
                        playerType = chosen,
                        monochromeControls = if (chosen == PlayerType.CLASSIC) true else it.monochromeControls,
                    )
                }
                showTypeDialog = false
            },
            onDismiss = { showTypeDialog = false },
        )
    }

    if (showThumbnailDialog) {
        SettingsChoiceDialog(
            title = strings.get("player_thumbnail_style"),
            choices = PlayerThumbnailStyle.entries.map { style ->
                SettingsChoice(
                    id = style.name,
                    label = playerThumbnailLabel(strings, style),
                    preview = { PlayerThumbnailPreview(style) },
                )
            },
            selectedId = config.thumbnailStyle.name,
            strings = strings,
            onSelect = { id ->
                updateConfig { it.copy(thumbnailStyle = PlayerThumbnailStyle.valueOf(id)) }
                showThumbnailDialog = false
            },
            onDismiss = { showThumbnailDialog = false },
        )
    }

    if (showBackgroundDialog) {
        SettingsChoiceDialog(
            title = strings.get("player_background_style"),
            choices = PlayerBackgroundStyle.entries.map { style ->
                SettingsChoice(
                    id = style.name,
                    label = playerBackgroundLabel(strings, style),
                    preview = { PlayerBackgroundPreview(style) },
                )
            },
            selectedId = config.backgroundStyle.name,
            strings = strings,
            onSelect = { id ->
                updateConfig { it.copy(backgroundStyle = PlayerBackgroundStyle.valueOf(id)) }
                showBackgroundDialog = false
            },
            onDismiss = { showBackgroundDialog = false },
        )
    }

    if (showSliderDialog) {
        SettingsChoiceDialog(
            title = strings.get("slider_style"),
            choices = PlayerSliderStyle.entries.map { style ->
                SettingsChoice(
                    id = style.name,
                    label = playerSliderLabel(strings, style),
                    preview = { PlayerSliderPreview(style, config.sliderThicknessDp) },
                )
            },
            selectedId = config.sliderStyle.name,
            strings = strings,
            onSelect = { id ->
                updateConfig { it.copy(sliderStyle = PlayerSliderStyle.valueOf(id)) }
                showSliderDialog = false
            },
            onDismiss = { showSliderDialog = false },
        )
    }

    if (showVizDialog) {
        SettingsChoiceDialog(
            title = strings.get("visualizer_style"),
            choices = VisualizerStyle.entries.map { style ->
                SettingsChoice(
                    id = style.name,
                    label = styleVisualizerLabel(strings, style),
                    preview = { VisualizerStylePreview(style) },
                )
            },
            selectedId = visualizerStyle.name,
            strings = strings,
            onSelect = { id ->
                val chosen = runCatching { VisualizerStyle.valueOf(id) }.getOrDefault(VisualizerStyle.BARS)
                visualizerStyle = chosen
                prefs.edit { putString(PREF_VISUALIZER_STYLE, chosen.name) }
                showVizDialog = false
            },
            onDismiss = { showVizDialog = false },
        )
    }
}

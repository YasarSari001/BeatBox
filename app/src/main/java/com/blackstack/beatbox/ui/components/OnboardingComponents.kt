package com.blackstack.beatbox.ui.components

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.audio.VisualizerStyle
import com.blackstack.beatbox.ui.player.KeepScreenOnMode
import com.blackstack.beatbox.ui.player.PlayerBackgroundStyle
import com.blackstack.beatbox.ui.player.PlayerSliderStyle
import com.blackstack.beatbox.ui.player.PlayerStylePreferences
import com.blackstack.beatbox.ui.player.PlayerThumbnailStyle
import com.blackstack.beatbox.ui.player.PlayerType
import com.blackstack.beatbox.ui.player.rememberPlayerStyleConfig
import com.blackstack.beatbox.ui.theme.DeviceProfile
import com.blackstack.beatbox.ui.theme.HapticLevel
import com.blackstack.beatbox.ui.theme.MotionBlurLevel
import com.blackstack.beatbox.ui.theme.ThemeConfig
import com.blackstack.beatbox.ui.theme.ThemeMode
import com.blackstack.beatbox.ui.theme.ThemePaletteStyle
import com.blackstack.beatbox.ui.theme.ThemeSeedPresets
import com.blackstack.beatbox.ui.theme.generateColorScheme
import com.blackstack.beatbox.ui.theme.withBeatBoxPolish
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val WIZARD_TOTAL_STEPS = 6

/**
 * First-launch (and re-openable from Settings) live customization wizard.
 * Every selection persists immediately so users see & feel their exact Neuro setup.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    strings: Strings,
    currentLang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    themeConfig: ThemeConfig,
    onThemeConfigChange: (ThemeConfig) -> Unit,
    prefs: SharedPreferences,
    tempoViz: Boolean,
    onTempoVizChange: (Boolean) -> Unit,
    onFinish: () -> Unit,
) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var step by remember { mutableIntStateOf(0) }
    val styleConfig = rememberPlayerStyleConfig(prefs)
    var vizStyle by remember { mutableStateOf(loadVisualizerStyle(prefs)) }
    var crossfade by remember { mutableStateOf(prefs.getBoolean("crossfade_enabled", true)) }
    var replayGain by remember { mutableStateOf(prefs.getBoolean("replay_gain_enabled", false)) }
    var shakeToShuffle by remember { mutableStateOf(prefs.getBoolean("shake_to_shuffle", true)) }
    var performanceMode by remember { mutableStateOf(DeviceProfile.isReduced(ctx)) }

    val primary = MaterialTheme.colorScheme.primary
    val accent by animateColorAsState(
        targetValue = primary,
        animationSpec = tween(280),
        label = "wizard_accent",
    )

    val stepIcons = listOf(
        Icons.Rounded.Language,
        Icons.Rounded.Palette,
        Icons.Rounded.Style,
        Icons.Rounded.GraphicEq,
        Icons.Rounded.Vibration,
        Icons.Rounded.Tune,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            // Top bar: step indicator + skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = strings.get("wizard_step_counter")
                            .replaceFirst("%d", (step + 1).toString())
                            .replaceFirst("%d", WIZARD_TOTAL_STEPS.toString()),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                TextButton(onClick = onFinish) {
                    Text(
                        text = strings.get("wizard_use_defaults"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Segmented progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(WIZARD_TOTAL_STEPS) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (idx <= step) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                            ),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Animated scrollable step content
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn: (Int) -> Int = { if (forward) it / 4 else -it / 4 }
                    val slideOut: (Int) -> Int = { if (forward) -it / 4 else it / 4 }
                    (slideInHorizontally(tween(260), slideIn) + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200), slideOut) + fadeOut(tween(180)))
                },
                label = "wizard_step",
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { activeStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val titleKey = when (activeStep) {
                        0 -> "wizard_welcome_title"
                        1 -> "wizard_theme_title"
                        2 -> "wizard_player_title"
                        3 -> "wizard_visualizer_title"
                        4 -> "wizard_motion_title"
                        else -> "wizard_playback_title"
                    }
                    val descKey = when (activeStep) {
                        0 -> "wizard_welcome_desc"
                        1 -> "wizard_theme_desc"
                        2 -> "wizard_player_desc"
                        3 -> "wizard_visualizer_desc"
                        4 -> "wizard_motion_desc"
                        else -> "wizard_playback_desc"
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(accent.copy(alpha = 0.18f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(stepIcons[activeStep], null, tint = accent, modifier = Modifier.size(26.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = strings.get(titleKey),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.get(descKey),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp,
                            )
                        }
                    }

                    when (activeStep) {
                        0 -> {
                            WizardCard(title = strings.get("wizard_lang_label")) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AppLanguage.entries.forEach { lang ->
                                        WizardChip(
                                            label = lang.label,
                                            selected = lang == currentLang,
                                            accent = accent,
                                            onClick = { onLangChange(lang) },
                                        )
                                    }
                                }
                            }
                            WizardPreviewBanner(
                                label = strings.get("wizard_preview_label"),
                                accent = accent,
                            )
                        }

                        1 -> {
                            WizardLiveThemePreview(themeConfig = themeConfig, label = strings.get("wizard_preview_label"))

                            WizardCard(title = strings.get("theme_mode")) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(
                                        ThemeMode.AUTO to strings.get("theme_mode_auto"),
                                        ThemeMode.LIGHT to strings.get("theme_mode_light"),
                                        ThemeMode.DARK to strings.get("theme_mode_dark"),
                                        ThemeMode.PURE_BLACK to strings.get("pure_black"),
                                    ).forEach { (mode, label) ->
                                        WizardChip(
                                            label = label,
                                            selected = themeConfig.mode == mode,
                                            accent = accent,
                                            onClick = { onThemeConfigChange(themeConfig.copy(mode = mode)) },
                                        )
                                    }
                                }
                            }

                            WizardCard(title = strings.get("theme_color")) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    ThemeSeedPresets.forEach { swatch ->
                                        val isSel = !themeConfig.materialYou && themeConfig.selectedThemeColor == swatch
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(
                                                    width = if (isSel) 3.dp else 1.dp,
                                                    color = if (isSel) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape,
                                                )
                                                .clickable {
                                                    onThemeConfigChange(
                                                        themeConfig.copy(
                                                            materialYou = false,
                                                            dynamicTheme = false,
                                                            selectedThemeColor = swatch,
                                                        ),
                                                    )
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isSel) {
                                                Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                WizardToggle(
                                    title = strings.get("material_you"),
                                    subtitle = strings.get("material_you_desc"),
                                    checked = themeConfig.materialYou,
                                    onCheckedChange = { onThemeConfigChange(themeConfig.copy(materialYou = it)) },
                                )
                                WizardToggle(
                                    title = strings.get("song_artwork_colors"),
                                    subtitle = strings.get("song_artwork_colors_desc"),
                                    checked = themeConfig.dynamicTheme,
                                    enabled = themeConfig.materialYou,
                                    onCheckedChange = { onThemeConfigChange(themeConfig.copy(dynamicTheme = it)) },
                                )
                            }

                            WizardCard(title = strings.get("palette_style")) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(
                                        ThemePaletteStyle.VIBRANT to "VIBRANT",
                                        ThemePaletteStyle.EXPRESSIVE to "EXPRESSIVE",
                                        ThemePaletteStyle.TONAL_SPOT to "TONAL",
                                        ThemePaletteStyle.RAINBOW to "RAINBOW",
                                        ThemePaletteStyle.MONOCHROME to "MONO",
                                    ).forEach { (style, label) ->
                                        WizardChip(
                                            label = label,
                                            selected = themeConfig.paletteStyle == style,
                                            accent = accent,
                                            onClick = { onThemeConfigChange(themeConfig.copy(paletteStyle = style)) },
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            WizardCard(title = strings.get("appearance_player")) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PlayerType.entries.forEach { t ->
                                        WizardChip(
                                            label = t.name.lowercase().replaceFirstChar { it.uppercase() },
                                            selected = styleConfig.playerType == t,
                                            accent = accent,
                                            onClick = { PlayerStylePreferences.update(prefs) { it.copy(playerType = t) } },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PlayerBackgroundStyle.entries.forEach { bg ->
                                        WizardChip(
                                            label = bg.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                                            selected = styleConfig.backgroundStyle == bg,
                                            accent = accent,
                                            onClick = { PlayerStylePreferences.update(prefs) { it.copy(backgroundStyle = bg) } },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PlayerThumbnailStyle.entries.forEach { th ->
                                        WizardChip(
                                            label = th.name.lowercase().replaceFirstChar { it.uppercase() },
                                            selected = styleConfig.thumbnailStyle == th,
                                            accent = accent,
                                            onClick = { PlayerStylePreferences.update(prefs) { it.copy(thumbnailStyle = th) } },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PlayerSliderStyle.entries.forEach { sl ->
                                        WizardChip(
                                            label = sl.name.lowercase().replaceFirstChar { it.uppercase() },
                                            selected = styleConfig.sliderStyle == sl,
                                            accent = accent,
                                            onClick = { PlayerStylePreferences.update(prefs) { it.copy(sliderStyle = sl) } },
                                        )
                                    }
                                }
                            }

                            WizardCard(title = strings.get("canvas_section")) {
                                WizardToggle(
                                    title = strings.get("vinyl_mode"),
                                    checked = styleConfig.vinylMode,
                                    onCheckedChange = { v -> PlayerStylePreferences.update(prefs) { it.copy(vinylMode = v) } },
                                )
                                WizardToggle(
                                    title = strings.get("ambient_edge_aura"),
                                    subtitle = strings.get("ambient_edge_aura_desc"),
                                    checked = styleConfig.ambientEdgeAura,
                                    onCheckedChange = { v -> PlayerStylePreferences.update(prefs) { it.copy(ambientEdgeAura = v) } },
                                )
                                WizardToggle(
                                    title = strings.get("canvas_section"),
                                    checked = styleConfig.canvasEnabled,
                                    onCheckedChange = { v -> PlayerStylePreferences.update(prefs) { it.copy(canvasEnabled = v) } },
                                )
                                WizardToggle(
                                    title = strings.get("canvas_online_auto"),
                                    checked = styleConfig.canvasOnlineEnabled,
                                    enabled = styleConfig.canvasEnabled,
                                    onCheckedChange = { v -> PlayerStylePreferences.update(prefs) { it.copy(canvasOnlineEnabled = v, canvasAutoScan = v) } },
                                )
                            }
                        }

                        3 -> {
                            WizardVisualizerPreview(style = vizStyle, active = tempoViz, accent = accent)

                            WizardCard(title = strings.get("visualizer_style")) {
                                WizardToggle(
                                    title = strings.get("tempo_visualization"),
                                    checked = tempoViz,
                                    onCheckedChange = { enabled ->
                                        onTempoVizChange(enabled)
                                        prefs.edit { putBoolean("tempo_visualization", enabled) }
                                    },
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(
                                        VisualizerStyle.BARS to strings.get("viz_style_bars"),
                                        VisualizerStyle.AURORA_WAVE to strings.get("viz_style_wave"),
                                        VisualizerStyle.RADIAL_RING to strings.get("viz_style_radial"),
                                        VisualizerStyle.MINIMAL_LINE to strings.get("viz_style_line"),
                                    ).forEach { (style, label) ->
                                        WizardChip(
                                            label = label,
                                            selected = vizStyle == style,
                                            accent = accent,
                                            onClick = {
                                                vizStyle = style
                                                prefs.edit { putString(PREF_VISUALIZER_STYLE, style.name) }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        4 -> {
                            WizardCard(title = strings.get("motion_haptics_section")) {
                                WizardToggle(
                                    title = strings.get("ui_enhancements"),
                                    subtitle = strings.get("ui_enhancements_desc"),
                                    checked = themeConfig.uiEnhancements,
                                    onCheckedChange = { onThemeConfigChange(themeConfig.copy(uiEnhancements = it)) },
                                )
                                WizardToggle(
                                    title = strings.get("motion_blur"),
                                    checked = themeConfig.motionBlurEnabled,
                                    onCheckedChange = { onThemeConfigChange(themeConfig.copy(motionBlurEnabled = it)) },
                                )
                                if (themeConfig.motionBlurEnabled) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        MotionBlurLevel.entries.forEach { level ->
                                            WizardChip(
                                                label = level.name.lowercase().replaceFirstChar { it.uppercase() },
                                                selected = themeConfig.motionBlurLevel == level,
                                                accent = accent,
                                                onClick = { onThemeConfigChange(themeConfig.copy(motionBlurLevel = level)) },
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                WizardToggle(
                                    title = strings.get("haptic_feedback"),
                                    subtitle = strings.get("wizard_haptic_test_hint"),
                                    checked = themeConfig.hapticEnabled,
                                    onCheckedChange = { onThemeConfigChange(themeConfig.copy(hapticEnabled = it)) },
                                )
                                if (themeConfig.hapticEnabled) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        HapticLevel.entries.forEach { level ->
                                            WizardChip(
                                                label = level.name.lowercase().replaceFirstChar { it.uppercase() },
                                                selected = themeConfig.hapticLevel == level,
                                                accent = accent,
                                                onClick = {
                                                    onThemeConfigChange(themeConfig.copy(hapticLevel = level))
                                                    haptic.performHapticFeedback(
                                                        if (level == HapticLevel.STRONG) {
                                                            HapticFeedbackType.LongPress
                                                        } else {
                                                            HapticFeedbackType.TextHandleMove
                                                        },
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                WizardToggle(
                                    title = strings.get("performance_mode"),
                                    checked = performanceMode,
                                    onCheckedChange = { enabled ->
                                        performanceMode = enabled
                                        DeviceProfile.setEnabled(ctx, enabled)
                                        if (enabled) {
                                            onTempoVizChange(false)
                                            prefs.edit { putBoolean("tempo_visualization", false) }
                                        }
                                    },
                                )
                            }
                        }

                        else -> {
                            WizardCard(title = strings.get("playback")) {
                                WizardToggle(
                                    title = strings.get("crossfade"),
                                    checked = crossfade,
                                    onCheckedChange = {
                                        crossfade = it
                                        prefs.edit { putBoolean("crossfade_enabled", it) }
                                    },
                                )
                                WizardToggle(
                                    title = strings.get("replay_gain"),
                                    subtitle = strings.get("replay_gain_desc"),
                                    checked = replayGain,
                                    onCheckedChange = {
                                        replayGain = it
                                        prefs.edit { putBoolean("replay_gain_enabled", it) }
                                    },
                                )
                                WizardToggle(
                                    title = strings.get("shake_to_shuffle"),
                                    checked = shakeToShuffle,
                                    onCheckedChange = {
                                        shakeToShuffle = it
                                        prefs.edit { putBoolean("shake_to_shuffle", it) }
                                    },
                                )
                                WizardToggle(
                                    title = strings.get("swipe_thumbnail"),
                                    checked = styleConfig.swipeThumbnail,
                                    onCheckedChange = { v -> PlayerStylePreferences.update(prefs) { it.copy(swipeThumbnail = v) } },
                                )
                            }

                            WizardCard(title = strings.get("keep_screen_on")) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(
                                        KeepScreenOnMode.NEVER to strings.get("keep_screen_never"),
                                        KeepScreenOnMode.PLAYER to strings.get("appearance_player"),
                                        KeepScreenOnMode.LYRICS to strings.get("lyrics"),
                                        KeepScreenOnMode.PLAYER_AND_LYRICS to strings.get("keep_screen_both"),
                                    ).forEach { (mode, label) ->
                                        WizardChip(
                                            label = label,
                                            selected = styleConfig.keepScreenOnMode == mode,
                                            accent = accent,
                                            onClick = { PlayerStylePreferences.update(prefs) { it.copy(keepScreenOnMode = mode) } },
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = accent, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = strings.get("wizard_summary_ready"),
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Controls
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.get("wizard_back"), fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (step < WIZARD_TOTAL_STEPS - 1) step++ else onFinish()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.height(52.dp),
                ) {
                    Text(
                        text = strings.get(if (step == WIZARD_TOTAL_STEPS - 1) "wizard_finish" else "wizard_next"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun WizardCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun WizardChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun WizardToggle(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun WizardPreviewBanner(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(accent, MaterialTheme.colorScheme.secondary))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.Black, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Neuro", fontSize = 20.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                Text(label, fontSize = 12.5.sp, color = accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WizardLiveThemePreview(themeConfig: ThemeConfig, label: String) {
    val isDark = themeConfig.mode != ThemeMode.LIGHT
    val pureBlack = themeConfig.mode == ThemeMode.PURE_BLACK
    val scheme = remember(themeConfig) {
        generateColorScheme(themeConfig.selectedThemeColor, isDark, themeConfig.paletteStyle)
            .withBeatBoxPolish(pureBlack = pureBlack)
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = scheme.surfaceContainer,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(scheme.primary, scheme.tertiary))),
            )
            Column(Modifier.weight(1f)) {
                Text("Aurora Nights", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                Text(label, fontSize = 12.sp, color = scheme.primary, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = scheme.onPrimary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun WizardVisualizerPreview(
    style: VisualizerStyle,
    active: Boolean,
    accent: Color,
) {
    val secondary = MaterialTheme.colorScheme.secondary
    val inf = rememberInfiniteTransition(label = "wizard_viz")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "wizard_viz_phase",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().height(120.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
            val w = size.width
            val h = size.height
            val amp = if (active) 1f else 0.2f
            when (style) {
                VisualizerStyle.BARS -> {
                    val count = 16
                    val gap = 6.dp.toPx()
                    val bw = (w - gap * (count - 1)) / count
                    for (i in 0 until count) {
                        val v = (0.25f + 0.7f * ((sin(phase + i * 0.55f) + 1f) / 2f)) * amp
                        val bh = (h * v).coerceAtLeast(6.dp.toPx())
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(accent, secondary)),
                            topLeft = Offset(i * (bw + gap), (h - bh) / 2f),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(bw / 2f),
                        )
                    }
                }
                VisualizerStyle.AURORA_WAVE -> {
                    val path = Path()
                    val steps = 40
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = h / 2f + sin(phase + i * 0.35f) * (h * 0.34f * amp)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(listOf(accent, secondary)),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                VisualizerStyle.RADIAL_RING -> {
                    val center = Offset(w / 2f, h / 2f)
                    val baseR = minOf(w, h) * 0.30f
                    val rays = 24
                    for (i in 0 until rays) {
                        val angle = (2 * PI * i / rays).toFloat()
                        val ext = (6f + 16f * ((sin(phase * 2f + i * 0.6f) + 1f) / 2f)) * amp
                        val r1 = baseR
                        val r2 = baseR + ext
                        drawLine(
                            color = if (i % 2 == 0) accent else secondary,
                            start = Offset(center.x + cos(angle) * r1, center.y + sin(angle) * r1),
                            end = Offset(center.x + cos(angle) * r2, center.y + sin(angle) * r2),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                VisualizerStyle.MINIMAL_LINE -> {
                    val midY = h / 2f
                    val pulseW = w * (0.28f + 0.68f * ((sin(phase) + 1f) / 2f) * amp)
                    drawLine(
                        color = accent.copy(alpha = 0.25f),
                        start = Offset(0f, midY),
                        end = Offset(w, midY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(accent, secondary)),
                        start = Offset((w - pulseW) / 2f, midY),
                        end = Offset((w + pulseW) / 2f, midY),
                        strokeWidth = 5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
fun UserAgreementDialog(strings: Strings, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Description,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    strings.get("user_agreement"),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        text = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(0.3f),
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    Text(
                        strings.get("user_agreement_full"),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(strings.get("ok"))
            }
        },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

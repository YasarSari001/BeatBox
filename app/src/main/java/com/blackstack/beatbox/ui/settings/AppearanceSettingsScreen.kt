/*
 * BeatBox Project (C) 2026
 *
 * Metrolist projesinin görünüm ayarlarından (GPL-3.0) uyarlanmıştır.
 * Kaynak: shared/src/commonMain/kotlin/com/metrolist/shared/ui/settings/AppearanceSettingsRegistration.kt
 */

package com.blackstack.beatbox.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.pressSpring
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.theme.DefaultThemeSeedColor
import com.blackstack.beatbox.ui.theme.HapticLevel
import com.blackstack.beatbox.ui.theme.MotionBlurLevel
import com.blackstack.beatbox.ui.theme.ThemeConfig
import com.blackstack.beatbox.ui.theme.ThemeMode
import com.blackstack.beatbox.ui.theme.ThemePaletteStyle
import com.blackstack.beatbox.ui.theme.ThemeSeedPresets
import com.blackstack.beatbox.ui.theme.generateColorScheme
import com.blackstack.beatbox.ui.theme.withBeatBoxPolish

/**
 * Metrolist tarzı "Görünüm" alt ekranı.
 *
 * Tema modu, Material You, albüm kapağı renkleri, tohum renk ve palet stili
 * burada yönetilir. Tüm değişiklikler anında uygulanır.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(
    strings: Strings,
    themeConfig: ThemeConfig,
    onThemeConfigChange: (ThemeConfig) -> Unit,
    onOpenPlayerStyle: () -> Unit = {},
    playerStyleSummary: String? = null,
    onBack: () -> Unit,
) {
    var showModeDialog by remember { mutableStateOf(false) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showMotionBlurDialog by remember { mutableStateOf(false) }
    var showHapticDialog by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.statusBarsPadding()) {
            TopAppBar(
                title = { Text(strings.get("appearance_title"), fontWeight = FontWeight.Bold) },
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
                    LiveAppearancePreviewCard(strings = strings, themeConfig = themeConfig)
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("appearance_theme"),
                        headerIcon = Icons.Rounded.Palette,
                        accentColor = SettingsAccents.violet(),
                    ) {
                        ThemeModeRow(
                            strings = strings,
                            mode = themeConfig.mode,
                            accent = SettingsAccents.violet(),
                            onClick = { showModeDialog = true },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.Wallpaper,
                            title = strings.get("material_you"),
                            subtitle = strings.get("material_you_desc"),
                            checked = themeConfig.materialYou,
                            iconTint = SettingsAccents.cyan(),
                            onCheckedChange = { enabled ->
                                onThemeConfigChange(
                                    themeConfig.copy(
                                        materialYou = enabled,
                                        dynamicTheme = if (enabled) themeConfig.dynamicTheme else false,
                                    )
                                )
                            },
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Rounded.Album,
                            title = strings.get("song_artwork_colors"),
                            subtitle = strings.get("song_artwork_colors_desc"),
                            checked = themeConfig.dynamicTheme,
                            enabled = themeConfig.materialYou,
                            iconTint = SettingsAccents.amber(),
                            onCheckedChange = { onThemeConfigChange(themeConfig.copy(dynamicTheme = it)) },
                        )
                        SettingsDivider()
                        PaletteStyleRow(
                            strings = strings,
                            style = themeConfig.paletteStyle,
                            accent = SettingsAccents.magenta(),
                            onClick = { showPaletteDialog = true },
                        )
                    }
                }

                item {
                    ThemeStudioCard(
                        strings = strings,
                        themeConfig = themeConfig,
                        onThemeConfigChange = onThemeConfigChange,
                    )
                }

                if (!themeConfig.materialYou) {
                    item {
                        ThemeColorCard(
                            strings = strings,
                            themeConfig = themeConfig,
                            onThemeConfigChange = onThemeConfigChange,
                        )
                    }
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("motion_haptics_section"),
                        headerIcon = Icons.Rounded.Animation,
                        accentColor = SettingsAccents.emerald(),
                    ) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = strings.get("ui_enhancements"),
                            subtitle = strings.get("ui_enhancements_desc"),
                            checked = themeConfig.uiEnhancements,
                            iconTint = SettingsAccents.magenta(),
                            onCheckedChange = { onThemeConfigChange(themeConfig.copy(uiEnhancements = it)) },
                        )
                        SettingsDivider()
                        SettingsSelectRow(
                            icon = Icons.Rounded.BlurOn,
                            title = strings.get("motion_blur"),
                            value = if (themeConfig.motionBlurEnabled) {
                                motionBlurLabel(strings, themeConfig.motionBlurLevel)
                            } else {
                                strings.get("motion_blur_off")
                            },
                            iconTint = SettingsAccents.cyan(),
                            onClick = { showMotionBlurDialog = true },
                            switchChecked = themeConfig.motionBlurEnabled,
                            onSwitchChange = { enabled ->
                                onThemeConfigChange(themeConfig.copy(motionBlurEnabled = enabled))
                            },
                        )
                        SettingsDivider()
                        SettingsSelectRow(
                            icon = Icons.Rounded.Vibration,
                            title = strings.get("haptic_feedback"),
                            value = if (themeConfig.hapticEnabled) {
                                hapticLabel(strings, themeConfig.hapticLevel)
                            } else {
                                strings.get("haptic_off")
                            },
                            iconTint = SettingsAccents.emerald(),
                            onClick = { showHapticDialog = true },
                            switchChecked = themeConfig.hapticEnabled,
                            onSwitchChange = { enabled ->
                                onThemeConfigChange(themeConfig.copy(hapticEnabled = enabled))
                            },
                        )
                    }
                }

                item {
                    SettingsGroupCard(
                        title = strings.get("appearance_player"),
                        headerIcon = Icons.Rounded.Style,
                        accentColor = SettingsAccents.cyan(),
                    ) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Style,
                            title = strings.get("appearance_player_style"),
                            subtitle = playerStyleSummary ?: strings.get("appearance_player_style_desc"),
                            showChevron = true,
                            iconTint = SettingsAccents.cyan(),
                            onClick = onOpenPlayerStyle,
                        )
                    }
                }

                item {
                    PalettePreviewCard(strings = strings, themeConfig = themeConfig)
                }
            }
        }
    }

    if (showModeDialog) {
        val choices = listOf(
            SettingsChoice(ThemeMode.AUTO.name, strings.get("theme_mode_auto")) { ThemeModePreview(ThemeMode.AUTO) },
            SettingsChoice(ThemeMode.LIGHT.name, strings.get("theme_mode_light")) { ThemeModePreview(ThemeMode.LIGHT) },
            SettingsChoice(ThemeMode.DARK.name, strings.get("theme_mode_dark")) { ThemeModePreview(ThemeMode.DARK) },
            SettingsChoice(ThemeMode.PURE_BLACK.name, strings.get("pure_black")) { ThemeModePreview(ThemeMode.PURE_BLACK) },
        )
        SettingsChoiceDialog(
            title = strings.get("theme_mode"),
            choices = choices,
            selectedId = themeConfig.mode.name,
            strings = strings,
            onSelect = { id ->
                showModeDialog = false
                onThemeConfigChange(themeConfig.copy(mode = ThemeMode.valueOf(id)))
            },
            onDismiss = { showModeDialog = false },
        )
    }

    if (showMotionBlurDialog) {
        SettingsChoiceDialog(
            title = strings.get("motion_blur"),
            choices = MotionBlurLevel.entries.map { level ->
                SettingsChoice(
                    id = level.name,
                    label = motionBlurLabel(strings, level),
                    preview = { MotionBlurPreview(level) },
                )
            },
            selectedId = themeConfig.motionBlurLevel.name,
            strings = strings,
            onSelect = { id ->
                showMotionBlurDialog = false
                onThemeConfigChange(themeConfig.copy(motionBlurLevel = MotionBlurLevel.valueOf(id)))
            },
            onDismiss = { showMotionBlurDialog = false },
        )
    }

    if (showHapticDialog) {
        SettingsChoiceDialog(
            title = strings.get("haptic_feedback"),
            choices = HapticLevel.entries.map { level ->
                SettingsChoice(id = level.name, label = hapticLabel(strings, level))
            },
            selectedId = themeConfig.hapticLevel.name,
            strings = strings,
            onSelect = { id ->
                showHapticDialog = false
                onThemeConfigChange(themeConfig.copy(hapticLevel = HapticLevel.valueOf(id)))
            },
            onDismiss = { showHapticDialog = false },
        )
    }

    if (showPaletteDialog) {
        val choices = ThemePaletteStyle.entries.map { style ->
            SettingsChoice(
                id = style.name,
                label = strings.get(paletteStyleKey(style)),
                preview = { PaletteStylePreview(style, themeConfig.selectedThemeColor) },
            )
        }
        SettingsChoiceDialog(
            title = strings.get("palette_style"),
            choices = choices,
            selectedId = themeConfig.paletteStyle.name,
            strings = strings,
            onSelect = { id ->
                showPaletteDialog = false
                onThemeConfigChange(themeConfig.copy(paletteStyle = ThemePaletteStyle.valueOf(id)))
            },
            onDismiss = { showPaletteDialog = false },
        )
    }
}

@Composable
private fun ThemeModeRow(
    strings: Strings,
    mode: ThemeMode,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(Icons.Rounded.DarkMode, enabled = true, tint = accent)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = strings.get("theme_mode"),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = themeModeLabel(strings, mode),
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                fontWeight = FontWeight.Medium,
            )
        }
        ThemeModePreview(mode)
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PaletteStyleRow(
    strings: Strings,
    style: ThemePaletteStyle,
    accent: Color,
    onClick: () -> Unit,
) {
    SettingsActionRow(
        icon = Icons.Rounded.ColorLens,
        title = strings.get("palette_style"),
        value = strings.get(paletteStyleKey(style)),
        showChevron = true,
        iconTint = accent,
        onClick = onClick,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeColorCard(
    strings: Strings,
    themeConfig: ThemeConfig,
    onThemeConfigChange: (ThemeConfig) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val selected = themeConfig.selectedThemeColor
    var hex by remember(selected) { mutableStateOf(selected.toHexRgb()) }

    SettingsGroupCard(
        title = strings.get("theme_color"),
        headerIcon = Icons.Rounded.ColorLens,
        accentColor = SettingsAccents.cobalt(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = strings.get("theme_color_desc"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ThemeSeedPresets.forEach { color ->
                    val isSelected = color.toHexRgb() == selected.toHexRgb()
                    val preserveGray = themeConfig.paletteStyle == ThemePaletteStyle.MONOCHROME ||
                        themeConfig.paletteStyle == ThemePaletteStyle.NEUTRAL
                    val scheme = remember(color, isDark, themeConfig.paletteStyle) {
                        generateColorScheme(color, isDark, themeConfig.paletteStyle)
                            .withBeatBoxPolish(preserveGrayscale = preserveGray)
                    }
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = CircleShape,
                            ),
                        shape = CircleShape,
                        color = scheme.surfaceContainerHighest,
                        onClick = {
                            hex = color.toHexRgb()
                            onThemeConfigChange(themeConfig.copy(selectedThemeColor = color))
                            focusManager.clearFocus()
                        },
                    ) {
                        Canvas(Modifier.fillMaxSize().padding(if (isSelected) 7.dp else 5.dp)) {
                            drawArc(scheme.primary, 180f, 180f, useCenter = true)
                            drawArc(scheme.secondary, 90f, 90f, useCenter = true)
                            drawArc(scheme.tertiary, 0f, 90f, useCenter = true)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = hex,
                onValueChange = { input ->
                    val normalized = input
                        .filter { character -> character in '0'..'9' || character.lowercaseChar() in 'a'..'f' }
                        .take(6)
                        .uppercase()
                    hex = normalized
                    if (normalized.length == 6) {
                        normalized.toLongOrNull(16)?.let { rgb ->
                            onThemeConfigChange(
                                themeConfig.copy(selectedThemeColor = Color(0xFF000000L or rgb))
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings.get("color_hex")) },
                prefix = { Text("#") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        hex.toLongOrNull(16)?.takeIf { hex.length == 6 }?.let { rgb ->
                            onThemeConfigChange(
                                themeConfig.copy(selectedThemeColor = Color(0xFF000000L or rgb))
                            )
                        }
                        focusManager.clearFocus()
                    }
                ),
                trailingIcon = {
                    if (hex.length == 6) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PalettePreviewCard(
    strings: Strings,
    themeConfig: ThemeConfig,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val preserveGray = themeConfig.paletteStyle == ThemePaletteStyle.MONOCHROME ||
        themeConfig.paletteStyle == ThemePaletteStyle.NEUTRAL
    val scheme = remember(themeConfig, isDark) {
        generateColorScheme(themeConfig.selectedThemeColor, isDark, themeConfig.paletteStyle)
            .withBeatBoxPolish(
                pureBlack = themeConfig.mode == ThemeMode.PURE_BLACK && isDark,
                preserveGrayscale = preserveGray,
            )
    }
    SettingsGroupCard(
        title = strings.get("theme_preview"),
        headerIcon = Icons.Rounded.Palette,
        accentColor = SettingsAccents.teal(),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerHigh, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .background(scheme.primaryContainer, RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.get("theme_preview_title"),
                        color = scheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = strings.get("theme_preview_subtitle"),
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Box(
                    Modifier
                        .size(38.dp)
                        .background(scheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(
                    scheme.primary to "P",
                    scheme.secondary to "S",
                    scheme.tertiary to "T",
                    scheme.surfaceContainerHighest to "S",
                    scheme.onSurface to "O",
                ).forEach { (color, label) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(color, RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    RoundedCornerShape(10.dp),
                                )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteStylePreview(style: ThemePaletteStyle, seedColor: Color) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val preserveGray = style == ThemePaletteStyle.MONOCHROME || style == ThemePaletteStyle.NEUTRAL
    val scheme = remember(style, seedColor, isDark) {
        generateColorScheme(seedColor, isDark, style).withBeatBoxPolish(preserveGrayscale = preserveGray)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.primaryContainer).forEach { color ->
            Box(Modifier.size(14.dp).background(color, CircleShape))
        }
    }
}

private fun paletteStyleKey(style: ThemePaletteStyle): String = when (style) {
    ThemePaletteStyle.TONAL_SPOT -> "palette_tonal_spot"
    ThemePaletteStyle.VIBRANT -> "palette_vibrant"
    ThemePaletteStyle.EXPRESSIVE -> "palette_expressive"
    ThemePaletteStyle.RAINBOW -> "palette_rainbow"
    ThemePaletteStyle.FRUIT_SALAD -> "palette_fruit_salad"
    ThemePaletteStyle.MONOCHROME -> "palette_monochrome"
    ThemePaletteStyle.NEUTRAL -> "palette_neutral"
    ThemePaletteStyle.CONTENT -> "palette_content"
}

/** Bulanıklık gücünün görünen adı. */
private fun motionBlurLabel(strings: Strings, level: MotionBlurLevel): String = when (level) {
    MotionBlurLevel.LOW -> strings.get("motion_blur_low")
    MotionBlurLevel.MEDIUM -> strings.get("motion_blur_medium")
    MotionBlurLevel.HIGH -> strings.get("motion_blur_high")
}

/** Titreşim gücünün görünen adı. */
private fun hapticLabel(strings: Strings, level: HapticLevel): String = when (level) {
    HapticLevel.LIGHT -> strings.get("haptic_light")
    HapticLevel.STRONG -> strings.get("haptic_strong")
}

/** Tema stüdyosundaki hazır görünümler. */
private data class ThemeStudioPreset(
    val key: String,
    val config: ThemeConfig,
    val previewSeed: Color,
    val previewStyle: ThemePaletteStyle,
    val labelKey: String,
)

private val ThemeStudioPresets = listOf(
    ThemeStudioPreset(
        key = "aurora",
        config = ThemeConfig(),
        previewSeed = DefaultThemeSeedColor,
        previewStyle = ThemePaletteStyle.VIBRANT,
        labelKey = "theme_preset_aurora",
    ),
    ThemeStudioPreset(
        key = "amoled",
        config = ThemeConfig(
            mode = ThemeMode.PURE_BLACK,
            materialYou = false,
            dynamicTheme = false,
            selectedThemeColor = Color(0xFF7C3AED),
            paletteStyle = ThemePaletteStyle.VIBRANT,
        ),
        previewSeed = Color(0xFF7C3AED),
        previewStyle = ThemePaletteStyle.VIBRANT,
        labelKey = "theme_preset_amoled",
    ),
    ThemeStudioPreset(
        key = "neon",
        config = ThemeConfig(
            mode = ThemeMode.DARK,
            materialYou = false,
            dynamicTheme = false,
            selectedThemeColor = Color(0xFF00F5D4),
            paletteStyle = ThemePaletteStyle.VIBRANT,
        ),
        previewSeed = Color(0xFF00F5D4),
        previewStyle = ThemePaletteStyle.VIBRANT,
        labelKey = "theme_preset_neon",
    ),
    ThemeStudioPreset(
        key = "rose",
        config = ThemeConfig(
            mode = ThemeMode.DARK,
            materialYou = false,
            dynamicTheme = false,
            selectedThemeColor = Color(0xFFFF4D8D),
            paletteStyle = ThemePaletteStyle.EXPRESSIVE,
        ),
        previewSeed = Color(0xFFFF4D8D),
        previewStyle = ThemePaletteStyle.EXPRESSIVE,
        labelKey = "theme_preset_rose",
    ),
)

private fun isThemePresetSelected(preset: ThemeStudioPreset, config: ThemeConfig): Boolean = when (preset.key) {
    "aurora" -> config.materialYou && config.dynamicTheme
    "amoled" -> config.mode == ThemeMode.PURE_BLACK && !config.materialYou &&
        (config.selectedThemeColor.toHexRgb() == "7C3AED" || config.selectedThemeColor.toHexRgb() == "6750A4")
    "neon" -> !config.materialYou && config.selectedThemeColor.toHexRgb() == "00F5D4"
    "rose" -> !config.materialYou &&
        (config.selectedThemeColor.toHexRgb() == "FF4D8D" || config.selectedThemeColor.toHexRgb() == "F2CC8F")
    else -> false
}

/** Canlı mini önizlemeli tema seçim kartları. */
@Composable
private fun ThemeStudioCard(
    strings: Strings,
    themeConfig: ThemeConfig,
    onThemeConfigChange: (ThemeConfig) -> Unit,
) {
    SettingsGroupCard(
        title = strings.get("theme_studio"),
        headerIcon = Icons.Rounded.AutoAwesome,
        accentColor = SettingsAccents.magenta(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = strings.get("theme_studio_desc"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            ThemeStudioPresets.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowPresets.forEach { preset ->
                        ThemeStudioPresetCard(
                            preset = preset,
                            selected = isThemePresetSelected(preset, themeConfig),
                            label = strings.get(preset.labelKey),
                            onSelect = { onThemeConfigChange(preset.config) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ThemeStudioPresetCard(
    preset: ThemeStudioPreset,
    selected: Boolean,
    label: String,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val scheme = remember(preset) {
        generateColorScheme(preset.previewSeed, darkTheme = true, paletteStyle = preset.previewStyle)
            .withBeatBoxPolish(pureBlack = preset.key == "amoled")
    }
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .pressSpring(interaction, 0.96f)
            .clip(shape)
            .clickable(interactionSource = interaction, indication = null) {
                tapHaptic()
                onSelect()
            },
        shape = shape,
        color = scheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(scheme.background, scheme.surfaceContainerHigh)
                        )
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(scheme.primary, scheme.secondary))
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    listOf(14, 25, 18, 31).forEachIndexed { index, barHeight ->
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(barHeight.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (index % 2 == 0) scheme.primary else scheme.tertiary),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun Color.toHexRgb(): String {
    if (red.isNaN() || green.isNaN() || blue.isNaN()) return "6750A4"
    val r = (red.coerceIn(0f, 1f) * 255f).toInt().toString(16).padStart(2, '0')
    val g = (green.coerceIn(0f, 1f) * 255f).toInt().toString(16).padStart(2, '0')
    val b = (blue.coerceIn(0f, 1f) * 255f).toInt().toString(16).padStart(2, '0')
    return "$r$g$b".uppercase()
}

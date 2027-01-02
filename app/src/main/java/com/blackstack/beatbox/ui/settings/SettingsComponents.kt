/*
 * BeatBox Project (C) 2026
 *
 * Metrolist projesinin ayarlar bileşenlerinden (GPL-3.0) uyarlanmıştır.
 * Kaynak: shared/src/commonMain/kotlin/com/metrolist/shared/ui/settings/
 */

package com.blackstack.beatbox.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.theme.ThemeMode

/** Ayar satırları ve kategori grupları için canlı, yüksek kontrastlı rozet renkleri. */
internal object SettingsAccents {
    @Composable
    fun violet(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFB388FF) else Color(0xFF6D28D9)

    @Composable
    fun cyan(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF00E5FF) else Color(0xFF008394)

    @Composable
    fun emerald(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF00E676) else Color(0xFF058A49)

    @Composable
    fun amber(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFFFB300) else Color(0xFFB45309)

    @Composable
    fun magenta(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFFF4081) else Color(0xFFDB2777)

    @Composable
    fun cobalt(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF448AFF) else Color(0xFF1D4ED8)

    @Composable
    fun coral(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFFF6E40) else Color(0xFFD84315)

    @Composable
    fun teal(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFF1DE9B6) else Color(0xFF0F766E)
}

/** Metrolist tarzı, net kenarlıklı ve renkli başlıklı ayar grubu kartı. */
@Composable
fun SettingsGroupCard(
    title: String? = null,
    headerIcon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        if (title != null) {
            Row(
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (headerIcon != null) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 14.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
        ) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 18.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f),
    )
}

/** Tıklanabilir ayar satırı; renkli ikon rozeti ve değer kapsülü içerir. */
@Composable
fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    val tapHaptic = rememberNavigationHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) {
                tapHaptic()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon, enabled, iconTint)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                },
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.92f else 0.45f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconTint.copy(alpha = if (enabled) 0.16f else 0.06f),
                border = BorderStroke(1.dp, iconTint.copy(alpha = if (enabled) 0.30f else 0.10f)),
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = iconTint.copy(alpha = if (enabled) 1f else 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
        if (showChevron) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Anahtarlı ayar satırı. */
@Composable
fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tapHaptic = rememberNavigationHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) {
                tapHaptic()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon, enabled, iconTint)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                },
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.92f else 0.45f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
internal fun SettingsRowIcon(
    icon: ImageVector,
    enabled: Boolean,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(tint.copy(alpha = if (enabled) 0.19f else 0.06f))
            .border(1.dp, tint.copy(alpha = if (enabled) 0.42f else 0.14f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = if (enabled) 1f else 0.42f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Seçimli ayar satırı: başlık ve geçerli değer, dokununca liste açılır.
 * [switchChecked] verilirse satırda aç/kapa anahtarı da gösterilir.
 */
@Composable
fun SettingsSelectRow(
    icon: ImageVector,
    title: String,
    value: String,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    switchChecked: Boolean? = null,
    onSwitchChange: ((Boolean) -> Unit)? = null,
) {
    val tapHaptic = rememberNavigationHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                tapHaptic()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsRowIcon(icon, enabled = true, tint = iconTint)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = iconTint,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (switchChecked != null && onSwitchChange != null) {
            Switch(checked = switchChecked, onCheckedChange = onSwitchChange)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Seçim listesi için tek bir seçenek. */
data class SettingsChoice(
    val id: String,
    val label: String,
    val preview: (@Composable () -> Unit)? = null,
)

/**
 * Metrolist'teki seçim diyaloğunun sade uyarlaması.
 *
 * Seçenekler dikey listede gösterilir; seçili satır vurgulanır.
 */
@Composable
fun SettingsChoiceDialog(
    title: String,
    choices: List<SettingsChoice>,
    selectedId: String,
    strings: Strings,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tapHaptic = rememberNavigationHaptic()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.get("ok")) }
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(choices) { choice ->
                    val selected = choice.id == selectedId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                tapHaptic()
                                onSelect(choice.id)
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            Color.Transparent
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (choice.preview != null) {
                                choice.preview()
                                Spacer(Modifier.width(14.dp))
                            }
                            Text(
                                text = choice.label,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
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

/** Metrolist'teki satır içi kaydırıcı ayar bileşeni (`SettingsInlineSlider`). */
@Composable
fun SettingsSliderRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    value: Float,
    defaultValue: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    resetLabel: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onValueChange: (Float) -> Unit,
) {
    val tapHaptic = rememberNavigationHaptic()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsRowIcon(icon, enabled, iconTint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    },
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.92f else 0.45f),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconTint.copy(alpha = if (enabled) 0.16f else 0.06f),
                border = BorderStroke(1.dp, iconTint.copy(alpha = if (enabled) 0.30f else 0.10f)),
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = iconTint.copy(alpha = if (enabled) 1f else 0.45f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (enabled && kotlin.math.abs(value - defaultValue) > 0.01f) {
                Spacer(Modifier.width(6.dp))
                TextButton(
                    onClick = {
                        tapHaptic()
                        onValueChange(defaultValue)
                    },
                ) {
                    Text(resetLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().padding(start = 52.dp),
        )
    }
}

/** Tema modunun yerelleştirilmiş adı. */
fun themeModeLabel(strings: Strings, mode: ThemeMode): String = when (mode) {
    ThemeMode.AUTO -> strings.get("theme_mode_auto")
    ThemeMode.LIGHT -> strings.get("theme_mode_light")
    ThemeMode.DARK -> strings.get("theme_mode_dark")
    ThemeMode.PURE_BLACK -> strings.get("pure_black")
}

/** Tema modu küçük önizlemesi. */
@Composable
fun ThemeModePreview(mode: ThemeMode) {
    val light = Color(0xFFF6F7FB)
    val dark = Color(0xFF101524)
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .width(64.dp)
            .height(30.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .background(Color.Transparent, shape),
    ) {
        when (mode) {
            ThemeMode.AUTO -> {
                Box(Modifier.weight(1f).fillMaxSize().background(light, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)))
                Box(Modifier.weight(1f).fillMaxSize().background(dark, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)))
            }
            ThemeMode.LIGHT -> Box(Modifier.fillMaxSize().background(light, shape))
            ThemeMode.DARK -> Box(Modifier.fillMaxSize().background(dark, shape))
            ThemeMode.PURE_BLACK -> Box(Modifier.fillMaxSize().background(Color.Black, shape))
        }
    }
}

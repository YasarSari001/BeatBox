package com.blackstack.beatbox.desktop

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/*
 * Masaüstü teması.
 *
 * Android sürümündeki yüksek kontrastlı Neuro Aurora paletini temel alır;
 * ayarlardan mod ve vurgu rengi değiştirilebilir.
 */

enum class DesktopThemeMode { DARK, LIGHT, AMOLED, PURE_BLACK, AUTO, ALBUM_ART }

data class AccentOption(val label: String, val color: Color)

/** Android'deki canlı tohum renklerine karşılık gelen hazır palet. */
val AccentPalette = listOf(
    AccentOption("Cyan", Color(0xFF00E5FF)),
    AccentOption("Aurora", Color(0xFF9D4EDD)),
    AccentOption("Neon", Color(0xFF00F5D4)),
    AccentOption("Pink", Color(0xFFFF2E93)),
    AccentOption("Mint", Color(0xFF00E676)),
    AccentOption("Amber", Color(0xFFFF9E00)),
    AccentOption("Crimson", Color(0xFFFF3D5A)),
    AccentOption("Cobalt", Color(0xFF2979FF)),
)

data class DesktopTheme(
    val mode: DesktopThemeMode = DesktopThemeMode.DARK,
    val accentIndex: Int = 0,
    /** ALBUM_ART modunda çalan parçanın kapak renginden türetilen override. */
    val accentOverride: Color? = null,
    /** Kullanıcının HEX ile tanımladığı özel vurgu rengi. */
    val customAccent: Color? = null,
) {
    val accent: Color get() =
        customAccent ?: accentOverride ?: AccentPalette[accentIndex.coerceIn(0, AccentPalette.lastIndex)].color
}

/** Cam yüzeylerde kullanılan beyaz katman oranları (Android ile aynı). */
const val GlassAlphaLow = 0.08f
const val GlassAlphaMedium = 0.14f
const val GlassAlphaHigh = 0.22f

/** Color'ı ARGB Int'e çevirir (prefs kalıcılığı için). */
fun Color.toArgbInt(): Int =
    ((red * 255).toInt() and 0xFF shl 24) or
        ((green * 255).toInt() and 0xFF shl 16) or
        ((blue * 255).toInt() and 0xFF shl 8) or
        ((alpha * 255).toInt() and 0xFF)

/** ARGB Int'i Color'a çevirir. */
fun Int.toDesktopColor(): Color = Color(this)

private val AuroraCyan = Color(0xFF00E5FF)
private val AuroraMagenta = Color(0xFFFF2E93)

private fun desktopContrastInk(bg: Color): Color =
    if (bg.luminance() > 0.22f) Color(0xFF060913) else Color(0xFFF8FAFF)

@Suppress("FunctionName")
fun DesktopColorScheme(theme: DesktopTheme): ColorScheme {
    val accent = theme.accent
    val secondary = if (accent == AuroraCyan) AuroraMagenta else AuroraCyan
    val onAccent = desktopContrastInk(accent)
    val onSecondary = desktopContrastInk(secondary)
    return when (theme.mode) {
        DesktopThemeMode.LIGHT -> lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.20f),
            onPrimaryContainer = Color(0xFF0B0E17),
            secondary = secondary,
            onSecondary = onSecondary,
            background = Color(0xFFF7F8FC),
            onBackground = Color(0xFF0B0E17),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0B0E17),
            surfaceVariant = Color(0xFFECEFF8),
            onSurfaceVariant = Color(0xFF3E445B),
            outline = Color(0xFFA7B0C9),
            outlineVariant = Color(0xFFD0D6E8),
            error = Color(0xFFD51A48),
            onError = Color.White,
        )

        DesktopThemeMode.AMOLED -> darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.26f),
            onPrimaryContainer = Color(0xFFF8FAFF),
            secondary = secondary,
            onSecondary = onSecondary,
            background = Color(0xFF000000),
            onBackground = Color(0xFFF8FAFF),
            surface = Color(0xFF000000),
            onSurface = Color(0xFFF8FAFF),
            surfaceVariant = Color(0xFF131726),
            onSurfaceVariant = Color(0xFFC2CAE0),
            outline = Color(0xFF434D6B),
            outlineVariant = Color(0xFF282F45),
            error = Color(0xFFFF3D5A),
            onError = Color(0xFF090205),
        )

        DesktopThemeMode.PURE_BLACK -> darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.24f),
            onPrimaryContainer = Color(0xFFFFFFFF),
            secondary = secondary,
            onSecondary = onSecondary,
            background = Color(0xFF000000),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF000000),
            onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF0D0F18),
            onSurfaceVariant = Color(0xFFC6CDE0),
            outline = Color(0xFF353D54),
            outlineVariant = Color(0xFF222838),
            error = Color(0xFFFF4D6D),
            onError = Color(0xFF000000),
        )

        DesktopThemeMode.DARK -> darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.25f),
            onPrimaryContainer = Color(0xFFF8FAFF),
            secondary = secondary,
            onSecondary = onSecondary,
            background = Color(0xFF050711),
            onBackground = Color(0xFFF8FAFF),
            surface = Color(0xFF0C101E),
            onSurface = Color(0xFFF8FAFF),
            surfaceVariant = Color(0xFF171E34),
            onSurfaceVariant = Color(0xFFC2CAE0),
            outline = Color(0xFF475273),
            outlineVariant = Color(0xFF2A324B),
            error = Color(0xFFFF3D5A),
            onError = Color(0xFF090205),
        )
        DesktopThemeMode.AUTO -> {
            val systemDark = !DesktopDynamicColor.isLightTheme()
            if (systemDark) {
                darkColorScheme(
                    primary = accent,
                    onPrimary = onAccent,
                    primaryContainer = accent.copy(alpha = 0.25f),
                    onPrimaryContainer = Color(0xFFF8FAFF),
                    secondary = secondary,
                    onSecondary = onSecondary,
                    background = Color(0xFF050711),
                    onBackground = Color(0xFFF8FAFF),
                    surface = Color(0xFF0C101E),
                    onSurface = Color(0xFFF8FAFF),
                    surfaceVariant = Color(0xFF171E34),
                    onSurfaceVariant = Color(0xFFC2CAE0),
                    outline = Color(0xFF475273),
                    outlineVariant = Color(0xFF2A324B),
                    error = Color(0xFFFF3D5A),
                    onError = Color(0xFF090205),
                )
            } else {
                lightColorScheme(
                    primary = accent,
                    onPrimary = onAccent,
                    primaryContainer = accent.copy(alpha = 0.20f),
                    onPrimaryContainer = Color(0xFF0B0E17),
                    secondary = secondary,
                    onSecondary = onSecondary,
                    background = Color(0xFFF7F8FC),
                    onBackground = Color(0xFF0B0E17),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF0B0E17),
                    surfaceVariant = Color(0xFFECEFF8),
                    onSurfaceVariant = Color(0xFF3E445B),
                    outline = Color(0xFFA7B0C9),
                    outlineVariant = Color(0xFFD0D6E8),
                    error = Color(0xFFD51A48),
                    onError = Color.White,
                )
            }
        }
        DesktopThemeMode.ALBUM_ART -> {
            val systemDark = !DesktopDynamicColor.isLightTheme()
            if (systemDark) {
                darkColorScheme(
                    primary = accent,
                    onPrimary = onAccent,
                    primaryContainer = accent.copy(alpha = 0.25f),
                    onPrimaryContainer = Color(0xFFF8FAFF),
                    secondary = secondary,
                    onSecondary = onSecondary,
                    background = Color(0xFF050711),
                    onBackground = Color(0xFFF8FAFF),
                    surface = Color(0xFF0C101E),
                    onSurface = Color(0xFFF8FAFF),
                    surfaceVariant = Color(0xFF171E34),
                    onSurfaceVariant = Color(0xFFC2CAE0),
                    outline = Color(0xFF475273),
                    outlineVariant = Color(0xFF2A324B),
                    error = Color(0xFFFF3D5A),
                    onError = Color(0xFF090205),
                )
            } else {
                lightColorScheme(
                    primary = accent,
                    onPrimary = onAccent,
                    primaryContainer = accent.copy(alpha = 0.20f),
                    onPrimaryContainer = Color(0xFF0B0E17),
                    secondary = secondary,
                    onSecondary = onSecondary,
                    background = Color(0xFFF7F8FC),
                    onBackground = Color(0xFF0B0E17),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF0B0E17),
                    surfaceVariant = Color(0xFFECEFF8),
                    onSurfaceVariant = Color(0xFF3E445B),
                    outline = Color(0xFFA7B0C9),
                    outlineVariant = Color(0xFFD0D6E8),
                    error = Color(0xFFD51A48),
                    onError = Color.White,
                )
            }
        }
    }
}

/** Pencerenin arka planında kullanılan dikey degrade. */
fun DesktopBackgroundGradient(theme: DesktopTheme): List<Color> = when (theme.mode) {
    DesktopThemeMode.LIGHT -> listOf(Color(0xFFF8F9FD), Color(0xFFEEF1FA), Color(0xFFF7F4FD))
    DesktopThemeMode.AMOLED -> listOf(Color(0xFF000000), Color(0xFF06040C), Color(0xFF000000))
    DesktopThemeMode.PURE_BLACK -> listOf(Color(0xFF000000), Color(0xFF000000), Color(0xFF000000))
    DesktopThemeMode.DARK -> listOf(Color(0xFF050711), Color(0xFF0F1024), Color(0xFF070814))
    DesktopThemeMode.AUTO -> if (DesktopDynamicColor.isLightTheme()) {
        listOf(Color(0xFFF8F9FD), Color(0xFFEEF1FA), Color(0xFFF7F4FD))
    } else {
        listOf(Color(0xFF050711), Color(0xFF0F1024), Color(0xFF070814))
    }
    DesktopThemeMode.ALBUM_ART -> if (DesktopDynamicColor.isLightTheme()) {
        listOf(Color(0xFFF8F9FD), Color(0xFFEEF1FA), Color(0xFFF7F4FD))
    } else {
        listOf(Color(0xFF050711), Color(0xFF0F1024), Color(0xFF070814))
    }
}

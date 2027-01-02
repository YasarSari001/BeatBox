/*
 * BeatBox Project (C) 2026
 *
 * Bu dosyadaki tema modeli Metrolist projesinden (GPL-3.0) uyarlanmıştır.
 * Kaynak: shared/src/commonMain/kotlin/com/metrolist/shared/settings/SettingEnums.kt
 */

package com.blackstack.beatbox.ui.theme

import android.content.SharedPreferences
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit

/** Metrolist'teki `ThemeMode` enum'unun BeatBox uyarlaması. */
enum class ThemeMode {
    AUTO,
    LIGHT,
    DARK,
    PURE_BLACK,
}

/** Metrolist'teki `ThemePaletteStyle` enum'unun BeatBox uyarlaması. */
enum class ThemePaletteStyle {
    TONAL_SPOT,
    VIBRANT,
    EXPRESSIVE,
    RAINBOW,
    FRUIT_SALAD,
    MONOCHROME,
    NEUTRAL,
    CONTENT,
}

/**
 * Kaydırma sırasındaki hareket bulanıklılığının gücü.
 *
 * [baseRadiusDp] kaydırma başlar başlamaz uygulanır; [maxRadiusDp] hızlı
 * kaydırmada ulaşılan en yüksek değerdir.
 */
enum class MotionBlurLevel(val baseRadiusDp: Int, val maxRadiusDp: Int) {
    LOW(1, 3),
    MEDIUM(2, 5),
    HIGH(3, 8),
}

/** Menü ve ekran geçişlerindeki titreşimin gücü. */
enum class HapticLevel {
    LIGHT,
    STRONG,
}

/** Hareket bulanıklılığı açık mı; [BeatBoxTheme] tarafından sağlanır. */
val LocalMotionBlurEnabled = staticCompositionLocalOf { true }

/** Titreşim açık mı; [BeatBoxTheme] tarafından sağlanır. */
val LocalHapticEnabled = staticCompositionLocalOf { true }

/** Aktif titreşim gücü; [BeatBoxTheme] tarafından sağlanır. */
val LocalHapticLevel = staticCompositionLocalOf { HapticLevel.LIGHT }

/** Neuro varsayılan canlı siber camgöbeği tohumu. */
val DefaultThemeSeedColor = Color(0xFF00E5FF)

/** Canlı, doygun hazır renk paleti. */
val ThemeSeedPresets: List<Color> = listOf(
    Color(0xFF00E5FF), // Siber Camgöbeği
    Color(0xFF7C3AED), // Elektrik Mor
    Color(0xFFFF2E93), // Neon Pembe
    Color(0xFFFF3D5A), // Kızıl Nabız
    Color(0xFFFF9E00), // Güneş Kehribarı
    Color(0xFF00E676), // Zümrüt Yeşil
    Color(0xFF2979FF), // Kobalt Mavi
    Color(0xFFFF6E40), // Mercan Turuncu
)

/**
 * Uygulamanın tüm görünüm tercihleri.
 *
 * [materialYou] açıkken duvar kağıdı renkleri, [dynamicTheme] açıkken çalan
 * şarkının albüm kapağı tohum renk olarak kullanılır.
 */
data class ThemeConfig(
    val mode: ThemeMode = ThemeMode.AUTO,
    val materialYou: Boolean = true,
    val dynamicTheme: Boolean = true,
    val selectedThemeColor: Color = DefaultThemeSeedColor,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.VIBRANT,
    val uiEnhancements: Boolean = true,
    /** Kaydırma sırasındaki hareket bulanıklılığı açık mı. */
    val motionBlurEnabled: Boolean = true,
    /** Kaydırma sırasındaki hareket bulanıklılığının gücü. */
    val motionBlurLevel: MotionBlurLevel = MotionBlurLevel.LOW,
    /** Menü geçişlerindeki titreşim açık mı. */
    val hapticEnabled: Boolean = true,
    /** Menü geçişlerindeki titreşimin gücü. */
    val hapticLevel: HapticLevel = HapticLevel.LIGHT,
) {
    fun isDark(systemInDarkTheme: Boolean): Boolean = when (mode) {
        ThemeMode.AUTO -> systemInDarkTheme
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.PURE_BLACK -> true
    }

    fun isPureBlack(systemInDarkTheme: Boolean): Boolean =
        mode == ThemeMode.PURE_BLACK && isDark(systemInDarkTheme)
}

/**
 * Tohum rengi seçimi; Metrolist'in `resolveThemeSeedColor` fonksiyonunun
 * birebir uyarlamasıdır.
 */
fun resolveThemeSeedColor(config: ThemeConfig, artworkSeedColor: Color?): Color = when {
    !config.materialYou -> config.selectedThemeColor
    config.dynamicTheme && artworkSeedColor != null -> artworkSeedColor
    else -> DefaultThemeSeedColor
}

/** Tema tercihlerinin SharedPreferences kalıcılığı ve eski temadan geçiş. */
object ThemePreferences {
    private const val KEY_MODE = "theme_mode"
    private const val KEY_MATERIAL_YOU = "theme_material_you"
    private const val KEY_DYNAMIC = "theme_dynamic"
    private const val KEY_SEED = "theme_seed_color"
    private const val KEY_PALETTE = "theme_palette_style"
    private const val KEY_UI = "theme_ui_enhancements"
    private const val KEY_MOTION_BLUR = "theme_motion_blur"
    private const val KEY_MOTION_BLUR_LEVEL = "theme_motion_blur_level"
    private const val KEY_MOTION_BLUR_ENABLED = "theme_motion_blur_enabled"
    private const val KEY_HAPTIC_LEVEL = "theme_haptic_level"
    private const val KEY_HAPTIC_ENABLED = "theme_haptic_enabled"

    fun load(prefs: SharedPreferences): ThemeConfig {
        if (!prefs.contains(KEY_MODE)) {
            return migrateLegacy(prefs)
        }
        return ThemeConfig(
            mode = enumValue(prefs.getString(KEY_MODE, null), ThemeMode.AUTO),
            materialYou = prefs.getBoolean(KEY_MATERIAL_YOU, true),
            dynamicTheme = prefs.getBoolean(KEY_DYNAMIC, true),
            selectedThemeColor = Color(prefs.getInt(KEY_SEED, DefaultThemeSeedColor.toArgb())),
            paletteStyle = enumValue(prefs.getString(KEY_PALETTE, null), ThemePaletteStyle.TONAL_SPOT),
            uiEnhancements = prefs.getBoolean(KEY_UI, true),
            motionBlurEnabled = loadMotionBlurEnabled(prefs),
            motionBlurLevel = loadMotionBlurLevel(prefs),
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
            hapticLevel = enumValue(prefs.getString(KEY_HAPTIC_LEVEL, null), HapticLevel.LIGHT),
        )
    }

    fun save(prefs: SharedPreferences, config: ThemeConfig) {
        prefs.edit {
            putString(KEY_MODE, config.mode.name)
            putBoolean(KEY_MATERIAL_YOU, config.materialYou)
            putBoolean(KEY_DYNAMIC, config.dynamicTheme)
            putInt(KEY_SEED, config.selectedThemeColor.toArgb())
            putString(KEY_PALETTE, config.paletteStyle.name)
            putBoolean(KEY_UI, config.uiEnhancements)
            putBoolean(KEY_MOTION_BLUR_ENABLED, config.motionBlurEnabled)
            putString(KEY_MOTION_BLUR_LEVEL, config.motionBlurLevel.name)
            putBoolean(KEY_HAPTIC_ENABLED, config.hapticEnabled)
            putString(KEY_HAPTIC_LEVEL, config.hapticLevel.name)
            remove(KEY_MOTION_BLUR)
        }
    }

    /**
     * Eski `AppTheme` tercihini yeni modele taşır. DYNAMIC eski tema artık
     * Material You + albüm kapağı renkleri olarak devam eder.
     */
    private fun migrateLegacy(prefs: SharedPreferences): ThemeConfig {
        val legacy = prefs.getString("app_theme", null)
        val migrated = when (legacy) {
            "AMOLED" -> ThemeConfig(
                mode = ThemeMode.PURE_BLACK,
                materialYou = false,
                dynamicTheme = false,
            )
            "DARK" -> ThemeConfig(
                mode = ThemeMode.DARK,
                materialYou = false,
                dynamicTheme = false,
                selectedThemeColor = Color(0xFF9C27B0),
            )
            "NEON_CYBER" -> ThemeConfig(
                mode = ThemeMode.DARK,
                materialYou = false,
                dynamicTheme = false,
                selectedThemeColor = Color(0xFF00F5D4),
            )
            "ROSE_GOLD" -> ThemeConfig(
                mode = ThemeMode.DARK,
                materialYou = false,
                dynamicTheme = false,
                selectedThemeColor = Color(0xFFF2CC8F),
            )
            else -> ThemeConfig()
        }
        save(prefs, migrated)
        return migrated
    }

    /**
     * Bulanıklığın açık olup olmadığını okur. Eski sürümlerden gelen iki ayrı
     * biçim desteklenir: 3.9.21'deki aç/kapa anahtarı ve 3.9.22'de güç
     * listesindeki "OFF" seçeneği.
     */
    private fun loadMotionBlurEnabled(prefs: SharedPreferences): Boolean {
        if (prefs.contains(KEY_MOTION_BLUR_ENABLED)) {
            return prefs.getBoolean(KEY_MOTION_BLUR_ENABLED, true)
        }
        if (prefs.contains(KEY_MOTION_BLUR_LEVEL)) {
            return prefs.getString(KEY_MOTION_BLUR_LEVEL, null) != "OFF"
        }
        return prefs.getBoolean(KEY_MOTION_BLUR, true)
    }

    /**
     * Bulanıklık gücünü okur. 3.9.22'de güç listesinde duran "OFF" değeri artık
     * ayrı bir anahtarda tutulur; güç olarak en hafif değere düşer.
     */
    private fun loadMotionBlurLevel(prefs: SharedPreferences): MotionBlurLevel {
        val name = prefs.getString(KEY_MOTION_BLUR_LEVEL, null)
        if (name == "OFF") return MotionBlurLevel.LOW
        return enumValue(name, MotionBlurLevel.LOW)
    }

    private inline fun <reified T : Enum<T>> enumValue(name: String?, fallback: T): T =
        name?.let { value -> runCatching { enumValueOf<T>(value) }.getOrNull() } ?: fallback
}

/*
 * BeatBox Project (C) 2026
 *
 * Tema üretimi Metrolist projesinden (GPL-3.0) uyarlanmıştır.
 * Kaynak: shared/src/commonMain/kotlin/com/metrolist/shared/ui/theme/CommonTheme.kt
 */

package com.blackstack.beatbox.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import me.tatarka.google.material.dynamiccolor.DynamicScheme
import me.tatarka.google.material.hct.Hct
import me.tatarka.google.material.scheme.SchemeContent
import me.tatarka.google.material.scheme.SchemeExpressive
import me.tatarka.google.material.scheme.SchemeFruitSalad
import me.tatarka.google.material.scheme.SchemeMonochrome
import me.tatarka.google.material.scheme.SchemeNeutral
import me.tatarka.google.material.scheme.SchemeRainbow
import me.tatarka.google.material.scheme.SchemeTonalSpot
import me.tatarka.google.material.scheme.SchemeVibrant

/**
 * BeatBox'in tek tema giriş noktası.
 *
 * Renk şeması [ThemeConfig]'e göre üretilir. Material You açıkken sistem
 * duvar kağıdı renkleri, albüm kapağı renkleri açıkken çalan şarkının kapağı
 * tohum renk olarak kullanılır. [ThemeMode.PURE_BLACK] seçildiğinde tüm
 * yüzeyler saf siyaha çekilir.
 */
@Composable
fun BeatBoxTheme(
    config: ThemeConfig,
    artworkSeedColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = config.isDark(systemDark)
    val pureBlack = config.isPureBlack(systemDark)

    // Renk şeması animasyonu her karede 48 rengi harmanlayıp tüm ağacı
    // yeniden compose eder; zayıf cihazda şarkı değişiminde belirgin takılma
    // yapar. Performans modunda doğrudan yeni şema uygulanır.
    val performanceMode = rememberPerformanceMode()
    val baseScheme = remember(config, artworkSeedColor, darkTheme, context) {
        buildBeatBoxColorScheme(config, artworkSeedColor, darkTheme, context)
    }
    val colorScheme = remember(baseScheme, pureBlack) {
        val base = if (pureBlack) baseScheme.pureBlack() else baseScheme
        // Tüm ekranlarda metin ve zemin ayrımı güçlendirilir; vurgu renkleri
        // soluk pastel tonlardan canlı tonlara çekilir.
        base.withHigherContrast().withVividAccents()
    }
    val animatedScheme = animateColorScheme(
        colorScheme = colorScheme,
        enabled = config.uiEnhancements && !performanceMode
    )

    // Performans modu aynı zamanda "hareketi azalt" olarak yayınlanır; iskelet,
    // boş durum, şarkı sözü yükleme ve liste geçişleri gibi tüm bileşenler
    // animasyonlarını tek tek kontrol etmek zorunda kalmadan durur.
    CompositionLocalProvider(
        LocalReducedMotion provides (rememberReducedMotion() || performanceMode),
        LocalMotionBlurEnabled provides config.motionBlurEnabled,
        LocalMotionBlurLevel provides config.motionBlurLevel,
        LocalHapticEnabled provides config.hapticEnabled,
        LocalHapticLevel provides config.hapticLevel,
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = BeatBoxTypography,
            shapes = BeatBoxShapes,
            content = content,
        )
    }
}

/**
 * Saf fonksiyon: tema yapılandırması + isteğe bağlı albüm rengi -> renk şeması.
 *
 * Material You açıkken ve TONAL_SPOT paletinde sistemin dinamik renkleri
 * kullanılır. Diğer palet stillerinde duvar kağıdı vurgu renginden şema
 * üretilir. Material You kapalıyken seçilen tohum renk kullanılır.
 */
fun buildBeatBoxColorScheme(
    config: ThemeConfig,
    artworkSeedColor: Color?,
    darkTheme: Boolean,
    context: Context? = null,
): ColorScheme {
    val useSystemDynamic = config.materialYou &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        artworkSeedColor == null

    if (useSystemDynamic && context != null) {
        if (config.paletteStyle == ThemePaletteStyle.TONAL_SPOT) {
            return if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
        }
        val wallpaperSeed = wallpaperSeedColor(context)
        return generateColorScheme(wallpaperSeed, darkTheme, config.paletteStyle)
    }

    val seed = resolveThemeSeedColor(config, artworkSeedColor)
    return generateColorScheme(seed, darkTheme, config.paletteStyle)
}

/** Material Color Utilities ile seçilen stilde renk şeması üretir. */
fun generateColorScheme(
    seedColor: Color,
    darkTheme: Boolean,
    paletteStyle: ThemePaletteStyle,
    contrastLevel: Double = BaseContrastLevel,
): ColorScheme {
    val seed = seedColor.toArgb()
    // HCT şema üretimi ucuz değildir; ayarlar ekranındaki palet önizlemeleri ve
    // aynı tohumun tekrar kullanımı için sonuçlar kısa süreliğine saklanır.
    val cacheKey = "$seed|$darkTheme|${paletteStyle.name}|$contrastLevel"
    schemeCache.get(cacheKey)?.let { return it }
    val hct = Hct.fromInt(seed)
    val scheme: DynamicScheme = when (paletteStyle) {
        ThemePaletteStyle.TONAL_SPOT -> SchemeTonalSpot(hct, darkTheme, contrastLevel)
        ThemePaletteStyle.VIBRANT -> SchemeVibrant(hct, darkTheme, contrastLevel)
        ThemePaletteStyle.EXPRESSIVE -> SchemeExpressive(hct, darkTheme, contrastLevel)
        ThemePaletteStyle.RAINBOW -> SchemeRainbow(hct, darkTheme, contrastLevel)
        ThemePaletteStyle.FRUIT_SALAD -> SchemeFruitSalad(hct, darkTheme, contrastLevel)
        ThemePaletteStyle.MONOCHROME -> SchemeMonochrome(hct, darkTheme, contrastLevel)
        ThemePaletteStyle.NEUTRAL -> SchemeNeutral(hct, darkTheme, contrastLevel)
        ThemePaletteStyle.CONTENT -> SchemeContent(hct, darkTheme, contrastLevel)
    }
    return scheme.toColorScheme().also { schemeCache.put(cacheKey, it) }
}

private val schemeCache = object : android.util.LruCache<String, ColorScheme>(16) {}

/** Üretilen şemalarda kullanılan taban kontrast. 0 varsayılan, 1 en yüksek. */
private const val BaseContrastLevel = 0.4

/** [this] rengi [other] rengine [fraction] oranında yaklaştırır. */
private fun Color.blendWith(other: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * f,
        green = green + (other.green - green) * f,
        blue = blue + (other.blue - blue) * f,
        alpha = alpha,
    )
}

/**
 * Arayüz genelinde kontrastı artırır.
 *
 * Zeminler koyulaşır (açık temada açar), metin ve çizgiler hedef renge
 * yaklaşır, kartlar zeminden ayrışır. Böylece her ekranda yazı daha okunur
 * olur; tek tek bileşenleri değiştirmek gerekmez.
 */
fun ColorScheme.withHigherContrast(): ColorScheme {
    val dark = surface.luminance() < 0.5f
    val ground = if (dark) Color.Black else Color.White
    val ink = if (dark) Color.White else Color.Black
    val panel = if (dark) Color.White else Color.Black

    fun darker(color: Color, amount: Float) = color.blendWith(ground, amount)
    fun stronger(color: Color, amount: Float) = color.blendWith(ink, amount)
    fun lifted(color: Color, amount: Float) = color.blendWith(panel, amount)

    return copy(
        background = darker(background, 0.18f),
        surface = darker(surface, 0.18f),
        surfaceDim = darker(surfaceDim, 0.20f),
        surfaceContainerLowest = darker(surfaceContainerLowest, 0.22f),
        surfaceContainerLow = darker(surfaceContainerLow, 0.14f),
        surfaceContainer = darker(surfaceContainer, 0.10f),
        // Kartlar zeminden ayrışsın diye hafifçe yukarı çekilir.
        surfaceContainerHigh = lifted(surfaceContainerHigh, 0.05f),
        surfaceContainerHighest = lifted(surfaceContainerHighest, 0.08f),
        surfaceVariant = lifted(surfaceVariant, 0.06f),
        // Metin ve çizgiler daha güçlü.
        onBackground = stronger(onBackground, 0.45f),
        onSurface = stronger(onSurface, 0.45f),
        onSurfaceVariant = stronger(onSurfaceVariant, 0.40f),
        outline = stronger(outline, 0.40f),
        outlineVariant = stronger(outlineVariant, 0.30f),
    )
}

/** Vurgu renklerinin doygunluk çarpanı; koyu zeminde daha fazla açılır. */
private const val AccentChromaBoostDark = 1.6f
private const val AccentChromaBoostLight = 1.4f

/** HCT renk uzayındaki en yüksek doygunluk sınırı. */
private const val MaxHctChroma = 130.0

/**
 * Vurgu renklerinin doygunluğunu artırır.
 *
 * Material şeması koyu temada soluk pastel tonlar üretir. Burada yalnızca
 * doygunluk (chroma) yükseltilir; açıklık (tone) korunur, böylece metin
 * okunabilirliği bozulmaz. Renkler daha canlı ve daha "neon" görünür.
 */
fun ColorScheme.withVividAccents(): ColorScheme {
    val dark = surface.luminance() < 0.5f
    val factor = if (dark) AccentChromaBoostDark else AccentChromaBoostLight

    fun vivid(color: Color) = color.withBoostedChroma(factor)

    return copy(
        primary = vivid(primary),
        primaryContainer = vivid(primaryContainer),
        inversePrimary = vivid(inversePrimary),
        secondary = vivid(secondary),
        secondaryContainer = vivid(secondaryContainer),
        tertiary = vivid(tertiary),
        tertiaryContainer = vivid(tertiaryContainer),
        error = vivid(error),
        errorContainer = vivid(errorContainer),
    )
}

/** Renk doygunluğunu [factor] katına çıkarır; açıklık aynı kalır. */
private fun Color.withBoostedChroma(factor: Float): Color {
    if (alpha < 1f) return this
    return runCatching {
        val hct = Hct.fromInt(toArgb())
        val chroma = (hct.chroma * factor).coerceAtMost(MaxHctChroma)
        Color(Hct.from(hct.hue, chroma, hct.tone).toInt())
    }.getOrDefault(this)
}

/** Saf siyah modu; Metrolist'in `pureBlack` uzantısıyla aynıdır. */
fun ColorScheme.pureBlack(): ColorScheme = copy(
    surface = Color.Black,
    background = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = Color.Black,
    surfaceContainerHigh = Color.Black,
    surfaceContainerHighest = Color.Black,
    surfaceVariant = Color.Black,
)

private fun DynamicScheme.toColorScheme(): ColorScheme {
    // Tüm rolleri açıkça verdiğimiz için lightColorScheme ile darkColorScheme
    // aynı nesneyi üretir; tek çağrı yeterlidir.
    return lightColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        inversePrimary = Color(inversePrimary),
        secondary = Color(secondary),
        onSecondary = Color(onSecondary),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(tertiary),
        onTertiary = Color(onTertiary),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiaryContainer = Color(onTertiaryContainer),
        background = Color(background),
        onBackground = Color(onBackground),
        surface = Color(surface),
        onSurface = Color(onSurface),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(onSurfaceVariant),
        surfaceTint = Color(surfaceTint),
        inverseSurface = Color(inverseSurface),
        inverseOnSurface = Color(inverseOnSurface),
        error = Color(error),
        onError = Color(onError),
        errorContainer = Color(errorContainer),
        onErrorContainer = Color(onErrorContainer),
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
        scrim = Color(scrim),
        surfaceBright = Color(surfaceBright),
        surfaceDim = Color(surfaceDim),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceContainerHigh),
        surfaceContainerHighest = Color(surfaceContainerHighest),
        surfaceContainerLow = Color(surfaceContainerLow),
        surfaceContainerLowest = Color(surfaceContainerLowest),
        primaryFixed = Color(primaryFixed),
        primaryFixedDim = Color(primaryFixedDim),
        onPrimaryFixed = Color(onPrimaryFixed),
        onPrimaryFixedVariant = Color(onPrimaryFixedVariant),
        secondaryFixed = Color(secondaryFixed),
        secondaryFixedDim = Color(secondaryFixedDim),
        onSecondaryFixed = Color(onSecondaryFixed),
        onSecondaryFixedVariant = Color(onSecondaryFixedVariant),
        tertiaryFixed = Color(tertiaryFixed),
        tertiaryFixedDim = Color(tertiaryFixedDim),
        onTertiaryFixed = Color(onTertiaryFixed),
        onTertiaryFixedVariant = Color(onTertiaryFixedVariant),
    )
}

private fun wallpaperSeedColor(context: Context): Color {
    val id = context.resources.getIdentifier("system_accent1_500", "color", "android")
    return if (id != 0) {
        Color(ContextCompat.getColor(context, id))
    } else {
        DefaultThemeSeedColor
    }
}

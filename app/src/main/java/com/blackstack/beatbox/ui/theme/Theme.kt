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
    val preserveGrayscale = config.paletteStyle == ThemePaletteStyle.MONOCHROME ||
        config.paletteStyle == ThemePaletteStyle.NEUTRAL
    val baseScheme = remember(config, artworkSeedColor, darkTheme, context) {
        buildBeatBoxColorScheme(config, artworkSeedColor, darkTheme, context)
    }
    val colorScheme = remember(baseScheme, pureBlack, preserveGrayscale) {
        baseScheme.withBeatBoxPolish(pureBlack = pureBlack, preserveGrayscale = preserveGrayscale)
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
    synchronized(schemeCache) { schemeCache[cacheKey] }?.let { return it }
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
    return scheme.toColorScheme().also { created ->
        synchronized(schemeCache) { schemeCache[cacheKey] = created }
    }
}

private val schemeCache = object : LinkedHashMap<String, ColorScheme>(24, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ColorScheme>?): Boolean =
        size > 16
}

/** Üretilen şemalarda kullanılan taban kontrast. 0 varsayılan, 1 en yüksek. */
private const val BaseContrastLevel = 0.55

/** Tüm Neuro yüzey ve vurgu cilasını tek adımda uygular. */
fun ColorScheme.withBeatBoxPolish(
    pureBlack: Boolean = false,
    preserveGrayscale: Boolean = false,
): ColorScheme {
    val styled = withHigherContrast().withVividAccents(preserveGrayscale = preserveGrayscale)
    return if (pureBlack) styled.pureBlack() else styled
}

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
 * Arayüz genelinde kontrastı ve yüzey derinliğini güçlendirir.
 *
 * Koyu temada puslu gri yüzeyler derin obsidyene çekilir, kartlar net sınırlarla
 * ayrışır ve metinler yüksek okunurluğa çıkar. Açık temada ise tuval temizlenip
 * mürekkep koyulaştırılır.
 */
fun ColorScheme.withHigherContrast(): ColorScheme {
    val dark = surface.luminance() < 0.5f
    val ground = if (dark) Color(0xFF04060D) else Color(0xFFFAFBFD)
    val ink = if (dark) Color(0xFFF6F8FF) else Color(0xFF0B0E17)
    val panel = if (dark) Color(0xFFE6ECFF) else Color(0xFF101522)

    fun towardGround(color: Color, amount: Float) = color.blendWith(ground, amount)
    fun towardInk(color: Color, amount: Float) = color.blendWith(ink, amount)
    fun lifted(color: Color, amount: Float) = color.blendWith(panel, amount)

    return if (dark) {
        copy(
            background = towardGround(background, 0.56f),
            surface = towardGround(surface, 0.50f),
            surfaceDim = towardGround(surfaceDim, 0.62f),
            surfaceContainerLowest = towardGround(surfaceContainerLowest, 0.65f),
            surfaceContainerLow = towardGround(surfaceContainerLow, 0.40f),
            surfaceContainer = towardGround(surfaceContainer, 0.24f),
            surfaceContainerHigh = lifted(towardGround(surfaceContainerHigh, 0.12f), 0.08f),
            surfaceContainerHighest = lifted(towardGround(surfaceContainerHighest, 0.06f), 0.13f),
            surfaceVariant = lifted(towardGround(surfaceVariant, 0.14f), 0.09f),
            onBackground = towardInk(onBackground, 0.80f),
            onSurface = towardInk(onSurface, 0.80f),
            onSurfaceVariant = towardInk(onSurfaceVariant, 0.52f),
            outline = towardInk(outline, 0.48f),
            outlineVariant = towardInk(outlineVariant, 0.36f),
        )
    } else {
        copy(
            background = towardGround(background, 0.42f),
            surface = towardGround(surface, 0.45f),
            surfaceDim = towardGround(surfaceDim, 0.25f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = towardGround(surfaceContainerLow, 0.30f),
            surfaceContainer = towardGround(surfaceContainer, 0.18f),
            surfaceContainerHigh = lifted(surfaceContainerHigh, 0.04f),
            surfaceContainerHighest = lifted(surfaceContainerHighest, 0.07f),
            surfaceVariant = lifted(surfaceVariant, 0.05f),
            onBackground = towardInk(onBackground, 0.72f),
            onSurface = towardInk(onSurface, 0.72f),
            onSurfaceVariant = towardInk(onSurfaceVariant, 0.48f),
            outline = towardInk(outline, 0.46f),
            outlineVariant = towardInk(outlineVariant, 0.36f),
        )
    }
}

/** Vurgu renklerinin doygunluk çarpanı; koyu zeminde daha güçlü açılır. */
private const val AccentChromaBoostDark = 2.15f
private const val AccentChromaBoostLight = 1.80f

/** HCT renk uzayındaki en yüksek doygunluk sınırı. */
private const val MaxHctChroma = 142.0

/**
 * Vurgu renklerini soluk pastel tonlardan canlı ve yüksek kontrastlı tonlara taşır.
 *
 * Tek renk / nötr paletlerde (`preserveGrayscale = true`) renk doygunluğu zorlanmaz;
 * tüm diğer stillerde taban chroma garanti edilir ve ön plan metinleri okunaklı
 * kontrasta sabitlenir.
 */
fun ColorScheme.withVividAccents(preserveGrayscale: Boolean = false): ColorScheme {
    if (preserveGrayscale) return this
    val dark = surface.luminance() < 0.5f
    val factor = if (dark) AccentChromaBoostDark else AccentChromaBoostLight

    fun vivid(
        color: Color,
        minChroma: Double,
        minTone: Double,
        maxTone: Double,
    ) = color.withBoostedChroma(
        factor = factor,
        minChroma = minChroma,
        minTone = minTone,
        maxTone = maxTone,
        dark = dark,
    )

    val newPrimary = vivid(primary, if (dark) 68.0 else 64.0, if (dark) 62.0 else 36.0, if (dark) 84.0 else 48.0)
    val newSecondary = vivid(secondary, if (dark) 56.0 else 48.0, if (dark) 60.0 else 34.0, if (dark) 82.0 else 46.0)
    val newTertiary = vivid(tertiary, if (dark) 64.0 else 52.0, if (dark) 62.0 else 36.0, if (dark) 84.0 else 48.0)
    val newPrimaryContainer = vivid(primaryContainer, if (dark) 54.0 else 42.0, if (dark) 26.0 else 86.0, if (dark) 36.0 else 93.0)
    val newSecondaryContainer = vivid(secondaryContainer, if (dark) 44.0 else 36.0, if (dark) 24.0 else 86.0, if (dark) 34.0 else 93.0)
    val newTertiaryContainer = vivid(tertiaryContainer, if (dark) 48.0 else 38.0, if (dark) 26.0 else 86.0, if (dark) 36.0 else 93.0)
    val newError = vivid(error, if (dark) 72.0 else 64.0, if (dark) 60.0 else 38.0, if (dark) 76.0 else 48.0)
    val newErrorContainer = vivid(errorContainer, if (dark) 52.0 else 42.0, if (dark) 24.0 else 86.0, if (dark) 34.0 else 93.0)

    return copy(
        primary = newPrimary,
        onPrimary = contrastingInk(newPrimary),
        primaryContainer = newPrimaryContainer,
        onPrimaryContainer = contrastingInk(newPrimaryContainer),
        inversePrimary = vivid(inversePrimary, 64.0, if (dark) 40.0 else 76.0, if (dark) 52.0 else 86.0),
        secondary = newSecondary,
        onSecondary = contrastingInk(newSecondary),
        secondaryContainer = newSecondaryContainer,
        onSecondaryContainer = contrastingInk(newSecondaryContainer),
        tertiary = newTertiary,
        onTertiary = contrastingInk(newTertiary),
        tertiaryContainer = newTertiaryContainer,
        onTertiaryContainer = contrastingInk(newTertiaryContainer),
        error = newError,
        onError = contrastingInk(newError),
        errorContainer = newErrorContainer,
        onErrorContainer = contrastingInk(newErrorContainer),
    )
}

private fun contrastingInk(background: Color): Color =
    if (background.luminance() > 0.22f) Color(0xFF060913) else Color(0xFFF8FAFF)

/**
 * Renk doygunluğunu yükseltir ve sRGB gamutu yüksek tonlarda doygunluğu
 * kısıyorsa (ör. mor/pembe/kırmızı) koyu temada tonu canlı aralığa çeker.
 */
private fun Color.withBoostedChroma(
    factor: Float,
    minChroma: Double,
    minTone: Double,
    maxTone: Double,
    dark: Boolean,
): Color {
    if (alpha < 1f) return this
    return runCatching {
        val hct = Hct.fromInt(toArgb())
        val desiredChroma = (hct.chroma * factor).coerceAtLeast(minChroma).coerceAtMost(MaxHctChroma)
        val clampedTone = hct.tone.coerceIn(minTone, maxTone)
        var best = Hct.from(hct.hue, desiredChroma, clampedTone)
        if (dark && minTone >= 58.0 && best.chroma < desiredChroma * 0.78) {
            for (candidateTone in listOf(70.0, 64.0, 58.0)) {
                if (candidateTone >= clampedTone) continue
                val candidate = Hct.from(hct.hue, desiredChroma, candidateTone)
                if (candidate.chroma > best.chroma) {
                    best = candidate
                }
                if (best.chroma >= desiredChroma * 0.90) break
            }
        }
        Color(best.toInt())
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

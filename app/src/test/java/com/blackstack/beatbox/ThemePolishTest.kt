package com.blackstack.beatbox

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.blackstack.beatbox.ui.theme.DefaultThemeSeedColor
import com.blackstack.beatbox.ui.theme.ThemeConfig
import com.blackstack.beatbox.ui.theme.ThemeMode
import com.blackstack.beatbox.ui.theme.ThemePaletteStyle
import com.blackstack.beatbox.ui.theme.ThemeSeedPresets
import com.blackstack.beatbox.ui.theme.buildBeatBoxColorScheme
import com.blackstack.beatbox.ui.theme.withBeatBoxPolish
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeGreaterThan as shouldFloatBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan as shouldFloatBeLessThan
import io.kotest.matchers.shouldBe
import me.tatarka.google.material.hct.Hct

class ThemePolishTest : StringSpec({

    "varsayilan tema tohumu ve hazir paletler yuksek doygunluklu" {
        ThemeSeedPresets shouldHaveSize 8
        ThemeSeedPresets.first() shouldBe DefaultThemeSeedColor
        ThemeSeedPresets.forEach { preset ->
            Hct.fromInt(preset.toArgb()).chroma shouldBeGreaterThan 45.0
        }
    }

    "koyu temada derin zemin, canli vurgu ve guclu metin kontrasti uretilir" {
        val raw = buildBeatBoxColorScheme(
            config = ThemeConfig(mode = ThemeMode.DARK, materialYou = false),
            artworkSeedColor = null,
            darkTheme = true,
        )
        val polished = raw.withBeatBoxPolish()

        polished.background.luminance() shouldFloatBeLessThan 0.03f
        polished.onSurface.luminance() shouldFloatBeGreaterThan 0.70f
        Hct.fromInt(polished.primary.toArgb()).chroma shouldBeGreaterThanOrEqual
            Hct.fromInt(raw.primary.toArgb()).chroma
        Hct.fromInt(polished.secondary.toArgb()).chroma shouldBeGreaterThan 40.0

        val magentaPolished = buildBeatBoxColorScheme(
            config = ThemeConfig(
                mode = ThemeMode.DARK,
                materialYou = false,
                selectedThemeColor = Color(0xFFFF2E93),
            ),
            artworkSeedColor = null,
            darkTheme = true,
        ).withBeatBoxPolish()
        Hct.fromInt(magentaPolished.primary.toArgb()).chroma shouldBeGreaterThan 60.0
    }

    "saf siyah ve monokrom tercihleri korunur" {
        val scheme = buildBeatBoxColorScheme(
            config = ThemeConfig(
                mode = ThemeMode.PURE_BLACK,
                materialYou = false,
                paletteStyle = ThemePaletteStyle.MONOCHROME,
            ),
            artworkSeedColor = null,
            darkTheme = true,
        ).withBeatBoxPolish(pureBlack = true, preserveGrayscale = true)

        scheme.background shouldBe Color.Black
        scheme.surface shouldBe Color.Black
        scheme.onSurface.luminance() shouldFloatBeGreaterThan 0.70f
        Hct.fromInt(scheme.primary.toArgb()).chroma shouldBeLessThan 15.0
    }
})

package com.blackstack.beatbox.desktop

import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopThemeTest {

    @Test
    fun `masaustu vurgu paleti sekiz canli renk icerir ve koyu tema kontrastlidir`() {
        assertEquals(8, AccentPalette.size)
        val scheme = DesktopColorScheme(DesktopTheme(mode = DesktopThemeMode.DARK))
        assertTrue(scheme.background.luminance() < 0.02f)
        assertTrue(scheme.onSurface.luminance() > 0.75f)
        assertTrue(scheme.primary.red > 0.1f || scheme.primary.green > 0.5f || scheme.primary.blue > 0.5f)
    }

    @Test
    fun `masaustu acik tema acik zemin ve koyu metin uretir`() {
        val scheme = DesktopColorScheme(DesktopTheme(mode = DesktopThemeMode.LIGHT))
        assertTrue(scheme.background.luminance() > 0.85f)
        assertTrue(scheme.onSurface.luminance() < 0.05f)
    }
}

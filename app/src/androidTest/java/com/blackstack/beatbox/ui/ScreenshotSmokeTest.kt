package com.blackstack.beatbox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.SwipeDemo
import com.blackstack.beatbox.ui.components.ThemeDemo
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Ekran görüntüsü duman testleri.
 *
 * Cihazda çalışır; onboarding demolarının çizildiğini ve ekran görüntüsünün
 * alınabildiğini doğrular. Cihaz matrisi (360×640, 411×891, 800×1280) ve
 * altın görüntü karşılaştırması bu testin üzerine eklenebilir.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun swipeDemo_capture() {
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.size(320.dp).background(Color(0xFF0B0C10))) {
                    SwipeDemo(accent = Color(0xFF9C27B0), hint = "kaydır")
                }
            }
        }
        composeRule.waitForIdle()
        val image = composeRule.onRoot().captureToImage().asAndroidBitmap()
        assertTrue("Ekran görüntüsü boş olmamalı", image.width > 0 && image.height > 0)
    }

    @Test
    fun themeDemo_capture() {
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.size(320.dp).background(Color(0xFF0B0C10))) {
                    ThemeDemo(
                        strings = Strings(AppLanguage.TR),
                        hint = "Bir renk seç",
                        onAccentChange = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val image = composeRule.onRoot().captureToImage().asAndroidBitmap()
        assertTrue("Ekran görüntüsü boş olmamalı", image.width > 0 && image.height > 0)
    }
}

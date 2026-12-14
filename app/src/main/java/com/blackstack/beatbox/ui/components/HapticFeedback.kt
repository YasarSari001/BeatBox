package com.blackstack.beatbox.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.blackstack.beatbox.ui.theme.HapticLevel
import com.blackstack.beatbox.ui.theme.LocalHapticLevel

/**
 * Ekran geçişlerinde kullanılacak titreşim eylemini döndürür.
 *
 * Güç, ayarlardaki [ThemeConfig.hapticLevel] değerinden gelir: kapalı, hafif
 * veya güçlü. Sistem "dokunma titreşimi" ayarına saygı duyulur; kullanıcı
 * ayarı kapattıysa cihaz titreşmez.
 */
@Composable
fun rememberNavigationHaptic(): () -> Unit {
    val view = LocalView.current
    val level = LocalHapticLevel.current
    return remember(view, level) {
        val constant = when (level) {
            HapticLevel.OFF -> -1
            HapticLevel.LIGHT -> HapticFeedbackConstants.CONTEXT_CLICK
            HapticLevel.STRONG -> HapticFeedbackConstants.LONG_PRESS
        }
        {
            if (constant >= 0) view.performHapticFeedback(constant)
        }
    }
}

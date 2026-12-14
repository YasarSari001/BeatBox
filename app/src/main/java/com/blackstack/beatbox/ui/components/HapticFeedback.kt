package com.blackstack.beatbox.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.blackstack.beatbox.ui.theme.HapticLevel
import com.blackstack.beatbox.ui.theme.LocalHapticEnabled
import com.blackstack.beatbox.ui.theme.LocalHapticLevel

/**
 * Ekran geçişlerinde kullanılacak titreşim eylemini döndürür.
 *
 * Güç, ayarlardaki `ThemeConfig.hapticLevel` değerinden gelir: hafif veya
 * güçlü. Titreşim ayarlardan kapatılabilir. Sistem "dokunma titreşimi" ayarına
 * saygı duyulur; kullanıcı ayarı kapattıysa cihaz titreşmez.
 */
@Composable
fun rememberNavigationHaptic(): () -> Unit {
    val view = LocalView.current
    val level = LocalHapticLevel.current
    val enabled = LocalHapticEnabled.current
    return remember(view, level, enabled) {
        val constant = when {
            !enabled -> -1
            level == HapticLevel.LIGHT -> HapticFeedbackConstants.CONTEXT_CLICK
            else -> HapticFeedbackConstants.LONG_PRESS
        }
        {
            if (constant >= 0) view.performHapticFeedback(constant)
        }
    }
}

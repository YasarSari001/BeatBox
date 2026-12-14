package com.blackstack.beatbox.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Titreşimin gücü. */
enum class HapticStyle {
    /** Menü ve sekme geçişleri için kısa dokunma. */
    Light,

    /** Tam ekran açılışı için daha belirgin titreşim. */
    Strong,
}

/**
 * Ekran geçişlerinde kullanılacak titreşim eylemini döndürür.
 *
 * Sistem "dokunma titreşimi" ayarına saygı duyar; kullanıcı ayarı kapattıysa
 * cihaz titreşmez.
 */
@Composable
fun rememberNavigationHaptic(
    style: HapticStyle = HapticStyle.Light,
): () -> Unit {
    val view = LocalView.current
    return remember(view, style) {
        {
            val constant = when (style) {
                HapticStyle.Light -> HapticFeedbackConstants.CONTEXT_CLICK
                HapticStyle.Strong -> HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(constant)
        }
    }
}

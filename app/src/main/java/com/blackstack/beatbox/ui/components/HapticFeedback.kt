package com.blackstack.beatbox.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import com.blackstack.beatbox.ui.theme.HapticLevel
import com.blackstack.beatbox.ui.theme.LocalHapticEnabled
import com.blackstack.beatbox.ui.theme.LocalHapticLevel
import com.blackstack.beatbox.ui.theme.LocalReducedMotion

/**
 * Ekran geçişlerinde ve dokunuşlarda kullanılacak titreşim eylemini döndürür.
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

/**
 * Basış yayı: dokunulan yüzey hafifçe küçülür, bırakınca yayla yerine döner.
 *
 * Ölçek yalnızca `graphicsLayer` içinde değiştiği için yeniden düzenleme
 * yapılmaz. Hareket azaltma açıkken ölçek uygulanmaz.
 */
@Composable
fun Modifier.pressSpring(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f,
    enabled: Boolean = true
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = if (reducedMotion) snap() else BeatBoxMotion.Snappy,
        label = "press_spring"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

package com.blackstack.beatbox.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * Kısa, yüzen geri bildirim balonu.
 *
 * Favori, listeye ekleme gibi küçük işlemlerden sonra ekranın altında kısa bir
 * süre görünür. İkon değişimi küçük bir büyüme animasyonuyla yapılır.
 */
@Composable
fun MicroToastHost(
    state: BeatBoxOverlayState,
    modifier: Modifier = Modifier
) {
    val message = state.toastMessage
    val icon = state.toastIcon
    val toastId = state.toastId
    val reducedMotion = LocalReducedMotion.current

    // Kapanırken yazı ve ikon bir anda boşalmasın; son değerler korunur.
    var lastMessage by remember { mutableStateOf("") }
    var lastIcon by remember { mutableStateOf<ImageVector?>(null) }
    if (message != null) {
        lastMessage = message
        lastIcon = icon
    }

    LaunchedEffect(toastId) {
        if (message != null) {
            delay(1500)
            if (state.toastId == toastId) state.toastMessage = null
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = if (reducedMotion) {
            fadeIn(tween(0))
        } else {
            fadeIn(tween(160)) +
                slideInVertically(tween(220)) { it / 2 } +
                scaleIn(tween(200), initialScale = 0.9f)
        },
        exit = if (reducedMotion) {
            fadeOut(tween(0))
        } else {
            fadeOut(tween(160)) +
                slideOutVertically(tween(180)) { it / 2 } +
                scaleOut(tween(180), targetScale = 0.92f)
        },
        modifier = modifier
    ) {
        val shape = RoundedCornerShape(24.dp)
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
            tonalElevation = 2.dp,
            modifier = Modifier.border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lastIcon != null) {
                    AnimatedContent(
                        targetState = lastIcon,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (fadeIn(tween(160)) + scaleIn(tween(180), initialScale = 0.6f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.7f))
                            }
                        },
                        label = "micro_toast_icon"
                    ) { vector ->
                        if (vector != null) {
                            Icon(
                                imageVector = vector,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = lastMessage,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

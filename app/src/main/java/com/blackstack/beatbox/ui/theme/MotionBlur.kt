package com.blackstack.beatbox.ui.theme

import android.os.Build
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.flow.collectLatest

/**
 * Kullanıcının "hareket bulanıklılığı" tercihi.
 *
 * [BeatBoxTheme] tarafından [ThemeConfig.motionBlur] değerinden beslenir.
 */
val LocalMotionBlur = staticCompositionLocalOf { true }

/** Bulanıklığın başladığı kaydırma hızı (piksel/saniye). */
private const val BlurStartSpeed = 900f

/** En yüksek bulanıklığa ulaşılan kaydırma hızı (piksel/saniye). */
private const val BlurFullSpeed = 5_000f

/** Hız düştüğünde yarıçapın kare başına azalma oranı. */
private const val BlurDecayPerFrame = 0.85f

/** En yüksek bulanıklık yarıçapı. */
private const val MaxBlurRadiusDp = 6f

/** Yarıçapın artış adımı; her karede yeni katman kurulmasını önler. */
private const val BlurStepDp = 2f

/**
 * Kaydırma hızına göre bulanıklık yarıçapını döndürür.
 *
 * Yalnızca liste kayarken çalışır. Hız yükseldikçe yarıçap artar, kaydırma
 * durunca sıfıra döner. Değer adımlı tutulur; böylece Compose her karede
 * yeni bir görüntü katmanı kurmaz.
 */
@Composable
fun rememberScrollBlurRadius(
    listState: LazyListState,
    enabled: Boolean = true,
): Dp {
    var radiusDp by remember(listState) { mutableFloatStateOf(0f) }
    LaunchedEffect(listState, enabled) {
        if (!enabled) {
            radiusDp = 0f
            return@LaunchedEffect
        }
        snapshotFlow { listState.isScrollInProgress }.collectLatest { scrolling ->
            if (!scrolling) {
                radiusDp = 0f
                return@collectLatest
            }
            var lastIndex = listState.firstVisibleItemIndex
            var lastOffset = listState.firstVisibleItemScrollOffset
            var lastNanos = 0L
            var peak = 0f
            while (true) {
                val nanos = withFrameNanos { it }
                val frameMs = if (lastNanos == 0L) {
                    16f
                } else {
                    ((nanos - lastNanos) / 1_000_000f).coerceIn(4f, 48f)
                }
                lastNanos = nanos
                val index = listState.firstVisibleItemIndex
                val offset = listState.firstVisibleItemScrollOffset
                // Öğe sınırı geçildiğinde endeks değişir; ortalama bir satır
                // yüksekliğiyle piksel karşılığına çevrilir.
                val deltaPx = (index - lastIndex) * 80f + (offset - lastOffset)
                lastIndex = index
                lastOffset = offset
                val speed = abs(deltaPx) / frameMs * 1000f
                peak = if (speed > peak) speed else peak * BlurDecayPerFrame
                if (peak < BlurStartSpeed * 0.5f) break
                val target = ((peak - BlurStartSpeed) / (BlurFullSpeed - BlurStartSpeed))
                    .coerceIn(0f, 1f)
                val stepped = (target * MaxBlurRadiusDp / BlurStepDp).toInt() * BlurStepDp
                if (stepped != radiusDp) radiusDp = stepped
            }
            radiusDp = 0f
        }
    }
    return radiusDp.dp
}

/**
 * Liste kayarken içeriğe kısa süreli hareket bulanıklılığı ekler.
 *
 * Hızlı kaydırma bulanık, yavaş kaydırma net görünür. Efekt; Android 12
 * öncesinde, performans modunda ve sistemde hareket kapalıyken uygulanmaz.
 */
@Composable
fun Modifier.scrollMotionBlur(
    listState: LazyListState,
    enabled: Boolean = true,
): Modifier {
    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val active = enabled &&
        LocalMotionBlur.current &&
        !reducedMotion &&
        !performanceMode &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val radius = rememberScrollBlurRadius(listState, enabled = active)
    return if (radius > 0.dp) blur(radius, BlurredEdgeTreatment.Unbounded) else this
}

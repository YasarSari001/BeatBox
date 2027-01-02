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
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

/**
 * Kullanıcının hareket bulanıklılığı gücü.
 *
 * [BeatBoxTheme] tarafından [ThemeConfig.motionBlurLevel] değerinden beslenir.
 */
val LocalMotionBlurLevel = staticCompositionLocalOf { MotionBlurLevel.MEDIUM }

/** Bulanıklığın en yüksek değere doğru artmaya başladığı hız (piksel/saniye). */
private const val BlurStartSpeed = 600f

/** En yüksek bulanıklığa ulaşılan kaydırma hızı (piksel/saniye). */
private const val BlurFullSpeed = 4_500f

/** Hız düştüğünde yarıçapın kare başına azalma oranı. */
private const val BlurDecayPerFrame = 0.85f

/**
 * Kaydırma boyunca uygulanan bulanıklık yarıçapını döndürür.
 *
 * Liste kaymaya başladığı anda [MotionBlurLevel.baseRadiusDp] kadar bulanıklık
 * uygulanır; kaydırma hızlandıkça [MotionBlurLevel.maxRadiusDp] değerine kadar
 * artar, kaydırma durunca sıfıra döner. Değer tam piksel adımlarına yuvarlanır;
 * böylece Compose her karede yeni bir görüntü katmanı kurmaz.
 */
@Composable
fun rememberScrollBlurRadius(
    listState: LazyListState,
    level: MotionBlurLevel = LocalMotionBlurLevel.current,
    enabled: Boolean = true,
): Dp {
    var radiusDp by remember(listState) { mutableFloatStateOf(0f) }
    LaunchedEffect(listState, enabled, level) {
        if (!enabled) {
            radiusDp = 0f
            return@LaunchedEffect
        }
        val base = level.baseRadiusDp
        val max = level.maxRadiusDp
        snapshotFlow { listState.isScrollInProgress }.collectLatest { scrolling ->
            if (!scrolling) {
                radiusDp = 0f
                return@collectLatest
            }
            // Kaydırma başlar başlamaz taban bulanıklık görünür.
            radiusDp = base.toFloat()
            var lastIndex = listState.firstVisibleItemIndex
            var lastOffset = listState.firstVisibleItemScrollOffset
            var lastNanos = 0L
            var peak = 0f
            while (true) {
                val nanos = withFrameNanos { it }
                val frameMs = if (lastNanos == 0L) {
                    16f
                } else {
                    ((nanos - lastNanos) / 1_000_000f).coerceIn(2f, 48f)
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
                val decay = BlurDecayPerFrame.pow(frameMs / 16.667f)
                peak = if (speed > peak) speed else peak * decay
                val factor = ((peak - BlurStartSpeed) / (BlurFullSpeed - BlurStartSpeed))
                    .coerceIn(0f, 1f)
                val target = base + (max - base) * factor
                val stepped = target.roundToInt().coerceIn(base, max).toFloat()
                if (stepped != radiusDp) radiusDp = stepped
            }
        }
    }
    return radiusDp.dp
}

/**
 * Liste kayarken içeriğe hareket bulanıklılığı ekler.
 *
 * Bulanıklık, kaydırma boyunca görünür kalır ve hız arttıkça güçlenir.
 * Efekt; kapalıyken, performans modunda, sistemde hareket kapalıyken ve
 * Android 12 öncesinde uygulanmaz.
 */
@Composable
fun Modifier.scrollMotionBlur(
    listState: LazyListState,
    enabled: Boolean = true,
): Modifier {
    val level = LocalMotionBlurLevel.current
    val blurEnabled = LocalMotionBlurEnabled.current
    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val active = enabled &&
        blurEnabled &&
        !reducedMotion &&
        !performanceMode &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val radius = rememberScrollBlurRadius(listState, level, enabled = active)
    return if (radius >= 1.dp) blur(radius, BlurredEdgeTreatment.Unbounded) else this
}

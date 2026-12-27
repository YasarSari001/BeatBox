package com.blackstack.beatbox.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blackstack.beatbox.R
import com.blackstack.beatbox.ui.theme.rememberReducedMotion
import java.util.Random
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/** İkon içindeki ışık çizgilerinin paleti; logonun renkleriyle aynı ailede. */
private val BeamPalette = listOf(
    Color(0xFF22D3EE),
    Color(0xFFA855F7),
    Color(0xFFF472B6),
    Color(0xFF34D399),
    Color(0xFF60A5FA)
)

/**
 * Tek bir ışık çizgisi: hangi kenardan geldiği, şerit konumu, gecikmesi,
 * hızı, rengi ve kalınlığı önceden sabitlenir. Böylece her karede rastgelelik
 * değişmez, animasyon kararlı kalır.
 *
 * side: 0 = sol, 1 = sağ, 2 = üst, 3 = alt.
 */
private data class IconBeam(
    val side: Int,
    val lane: Float,
    val phase: Float,
    val speed: Float,
    val color: Color,
    val width: Float
)

private fun buildBeams(): List<IconBeam> {
    val random = Random(4609L)
    return List(26) {
        IconBeam(
            side = random.nextInt(4),
            lane = (random.nextFloat() - 0.5f) * 0.66f,
            phase = random.nextFloat(),
            speed = 0.85f + random.nextFloat() * 0.4f,
            color = BeamPalette[random.nextInt(BeamPalette.size)],
            width = 0.022f + random.nextFloat() * 0.016f
        )
    }
}

/** Önbelleğe alınmış çizgi geometrisi; kare başına yalnızca ilerleme uygulanır. */
private class CachedIconBeam(
    val beam: IconBeam,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val ux: Float,
    val uy: Float
)

/**
 * Uygulama simgesi: koyu yuvarlatılmış zemin üzerinde gerçek başlatıcı
 * simgesi. Animasyon açıkken dört yönden (sol, sağ, üst, alt, rastgele)
 * gelen ışık çizgileri ortada birleşir. Hareket azaltma açıksa ya da
 * [animate] false ise yalnızca statik simge görünür.
 */
@Composable
fun AnimatedBeatBoxIcon(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    corner: Dp = 24.dp
) {
    // Yalnızca sistemin "animasyonları kaldır" ayarına bakılır. Performans
    // modu bu kısa simge animasyonunu kapatmaz; aksi hâlde zayıf ve orta
    // seviye cihazlarda çizgiler hiç görünmüyordu.
    val reducedMotion = rememberReducedMotion()
    val active = animate && !reducedMotion

    val progress: State<Float> = if (active) {
        val transition = rememberInfiniteTransition(label = "beatbox_icon")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_800, easing = LinearEasing)
            ),
            label = "beatbox_icon_progress"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val beams = remember { buildBeams() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(Color(0xFF05060B)),
        contentAlignment = Alignment.Center
    ) {
        // Uygulamanın gerçek başlatıcı simgesi (önalan katmanı).
        Image(
            painter = painterResource(id = R.mipmap.ic_launcher_foreground),
            contentDescription = "BeatBox",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (active) {
                        // Çizgiler ortada buluşurken simge hafifçe nabız atar.
                        val pulse = 1f + 0.035f * sin(progress.value * 2f * PI.toFloat())
                        scaleX = pulse
                        scaleY = pulse
                    }
                },
            contentScale = ContentScale.Crop
        )

        if (active) {
            // Çizgi geometrisi yalnızca boyut değişince bir kez hesaplanır;
            // her karede yalnızca konum, kuyruk ve saydamlık güncellenir.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        val cy = h / 2f
                        val minDim = size.minDimension
                        val cached = beams.mapNotNull { beam ->
                            val lane = beam.lane
                            val startX: Float
                            val startY: Float
                            val endX: Float
                            val endY: Float
                            when (beam.side) {
                                0 -> { // sol
                                    startX = -0.08f * w
                                    startY = cy + lane * 0.55f * h
                                    endX = cx + lane * 0.08f * w
                                    endY = cy + lane * 0.08f * h
                                }
                                1 -> { // sağ
                                    startX = 1.08f * w
                                    startY = cy + lane * 0.55f * h
                                    endX = cx + lane * 0.08f * w
                                    endY = cy + lane * 0.08f * h
                                }
                                2 -> { // üst
                                    startX = cx + lane * 0.55f * w
                                    startY = -0.08f * h
                                    endX = cx + lane * 0.08f * w
                                    endY = cy + lane * 0.08f * h
                                }
                                else -> { // alt
                                    startX = cx + lane * 0.55f * w
                                    startY = 1.08f * h
                                    endX = cx + lane * 0.08f * w
                                    endY = cy + lane * 0.08f * h
                                }
                            }
                            val dx = endX - startX
                            val dy = endY - startY
                            val length = hypot(dx, dy)
                            if (length <= 0f) null
                            else CachedIconBeam(
                                beam = beam,
                                startX = startX,
                                startY = startY,
                                endX = endX,
                                endY = endY,
                                ux = dx / length,
                                uy = dy / length
                            )
                        }
                        onDrawBehind {
                            val value = progress.value
                            cached.forEach { item ->
                                val beam = item.beam
                                val p = (value * beam.speed + beam.phase) % 1f
                                // Hızlı çıkış, yumuşak varış.
                                val eased = 1f - (1f - p) * (1f - p)
                                val x = item.startX + (item.endX - item.startX) * eased
                                val y = item.startY + (item.endY - item.startY) * eased

                                // Kuyruk, çizginin arkasında kalır; çizgi merkeze yaklaştıkça kısalır.
                                val tail = minDim * (0.20f + 0.14f * (1f - p))
                                val alpha = sin(PI * p).toFloat().coerceIn(0f, 1f)

                                drawLine(
                                    color = beam.color.copy(alpha = alpha),
                                    start = Offset(x - item.ux * tail, y - item.uy * tail),
                                    end = Offset(x, y),
                                    strokeWidth = beam.width * minDim,
                                    cap = StrokeCap.Round
                                )
                                // Parlak uç: çizginin nereye gittiği net görünsün.
                                drawCircle(
                                    color = Color.White.copy(alpha = alpha * 0.85f),
                                    radius = beam.width * minDim * 0.62f,
                                    center = Offset(x, y)
                                )
                            }

                            // Çizgiler ortada buluştuğunda oluşan yumuşak ışıma.
                            val glow = 0.18f + 0.14f * sin(value * 2f * PI.toFloat())
                            drawCircle(
                                color = Color(0xFF67E8F9).copy(alpha = glow.coerceIn(0f, 1f)),
                                radius = minDim * 0.13f,
                                center = Offset(cx, cy)
                            )
                        }
                    }
            )
        }
    }
}

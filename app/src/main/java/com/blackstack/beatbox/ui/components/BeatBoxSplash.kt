package com.blackstack.beatbox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import java.util.Random
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private val SplashCyan = Color(0xFF22D3EE)
private val SplashViolet = Color(0xFFA855F7)
private val SplashPink = Color(0xFFF472B6)
private val SplashBackdrop = Color(0xFF07080F)

/** Çizgi paleti; simgenin renk ailesiyle uyumlu. */
private val SplashBeamPalette = listOf(
    SplashCyan,
    SplashViolet,
    SplashPink,
    Color(0xFF34D399),
    Color(0xFF60A5FA)
)

/**
 * Ekranın dışından gelen tek bir ışık çizgisi.
 *
 * side: 0 = sol, 1 = sağ, 2 = üst, 3 = alt.
 * lane: kenar üzerindeki şerit konumu (-1..1).
 * delay: hareketin başlama anı (0..1 arası zaman).
 * duration: uçuş süresi (0..1 arası zaman).
 */
private data class SplashBeam(
    val side: Int,
    val lane: Float,
    val delay: Float,
    val duration: Float,
    val color: Color,
    val width: Float,
    val endX: Float,
    val endY: Float
)

private fun buildSplashBeams(): List<SplashBeam> {
    val random = Random(4708L)
    return List(34) {
        SplashBeam(
            side = random.nextInt(4),
            lane = (random.nextFloat() - 0.5f) * 1.7f,
            delay = random.nextFloat() * 0.46f,
            duration = 0.30f + random.nextFloat() * 0.16f,
            color = SplashBeamPalette[random.nextInt(SplashBeamPalette.size)],
            width = 0.0035f + random.nextFloat() * 0.0035f,
            endX = (random.nextFloat() - 0.5f) * 0.04f,
            endY = (random.nextFloat() - 0.5f) * 0.04f
        )
    }
}

/** Hafif taşan yumuşak çıkış eğrisi; simge oluşurken kısa bir yay verir. */
private fun backOut(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
}

/**
 * Açılış ekranı.
 *
 * Tek zaman çizelgesi: ekranın dört kenarının dışından rastgele gelen ışık
 * çizgileri ortada toplanır; çizgiler birleşirken merkezde uygulama simgesi
 * belirir, ardından BeatBox adı ve sloganı gelir.
 *
 * Sistemin hareket azaltma ayarı açıksa çizgiler çizilmez; yalnızca statik
 * simge kısa süre gösterilir.
 */
@Composable
fun SplashScreen(
    strings: Strings,
    onFinish: () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val time = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val beams = remember { buildSplashBeams() }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            // 0..1 arası tek zaman çizelgesi; tüm hareket buna göre hesaplanır.
            time.animateTo(1f, tween(2_300, easing = LinearEasing))
        }
        delay(if (reducedMotion) 600 else 250)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackdrop),
        contentAlignment = Alignment.Center
    ) {
        if (!reducedMotion) {
            // Tam ekran: ekran dışından gelen çizgiler ortada birleşir.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val minDim = size.minDimension
                val t = time.value

                // Arkadaki yumuşak ışıma; çizgiler yaklaştıkça büyür.
                val halo = ((t - 0.10f) / 0.42f).coerceIn(0f, 1f)
                if (halo > 0f) {
                    val radius = minDim * (0.18f + 0.42f * halo)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SplashCyan.copy(alpha = 0.22f * halo),
                                SplashViolet.copy(alpha = 0.14f * halo),
                                SplashPink.copy(alpha = 0.06f * halo),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(cx, cy)
                    )
                }

                beams.forEach { beam ->
                    val raw = (t - beam.delay) / beam.duration
                    if (raw <= 0f) return@forEach
                    val p = raw.coerceIn(0f, 1f)
                    // Hızlı çıkış, yumuşak varış.
                    val eased = 1f - (1f - p).pow(2.2f)
                    val lane = beam.lane

                    // Başlangıç ekranın dışında; bitiş ekranın merkezinde.
                    val startX: Float
                    val startY: Float
                    when (beam.side) {
                        0 -> { // sol
                            startX = -0.08f * w
                            startY = cy + lane * 0.60f * h
                        }
                        1 -> { // sağ
                            startX = 1.08f * w
                            startY = cy + lane * 0.60f * h
                        }
                        2 -> { // üst
                            startX = cx + lane * 0.60f * w
                            startY = -0.08f * h
                        }
                        else -> { // alt
                            startX = cx + lane * 0.60f * w
                            startY = 1.08f * h
                        }
                    }
                    val endX = cx + beam.endX * w
                    val endY = cy + beam.endY * h

                    val x = startX + (endX - startX) * eased
                    val y = startY + (endY - startY) * eased
                    val dx = endX - startX
                    val dy = endY - startY
                    val length = hypot(dx, dy)
                    if (length <= 0f) return@forEach
                    val ux = dx / length
                    val uy = dy / length

                    // Kuyruk, çizginin arkasında kalır; merkeze yaklaştıkça kısalır.
                    val tail = minDim * (0.10f + 0.16f * (1f - eased))
                    // Başlangıçta hızla parlar, merkeze varınca söner.
                    val fadeIn = (p / 0.12f).coerceIn(0f, 1f)
                    val fadeOut = ((1f - p) / 0.10f).coerceIn(0f, 1f)
                    val alpha = (fadeIn * fadeOut).coerceIn(0f, 1f)

                    drawLine(
                        color = beam.color.copy(alpha = alpha),
                        start = Offset(x - ux * tail, y - uy * tail),
                        end = Offset(x, y),
                        strokeWidth = beam.width * minDim,
                        cap = StrokeCap.Round
                    )
                    // Parlak uç.
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.9f),
                        radius = beam.width * minDim * 0.62f,
                        center = Offset(x, y)
                    )
                }

                // Çizgiler ortada buluştuğunda yayılan halka.
                val ring = ((t - 0.52f) / 0.24f).coerceIn(0f, 1f)
                if (ring > 0f && ring < 1f) {
                    val ringRadius = minDim * (0.06f + 0.34f * ring)
                    drawCircle(
                        color = SplashCyan.copy(alpha = (1f - ring) * 0.55f),
                        radius = ringRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.006f * minDim)
                    )
                }

                // Simge oluşurken merkezdeki kısa parlama.
                val flash = sin(PI * ((t - 0.44f) / 0.28f).coerceIn(0f, 1f)).toFloat()
                if (flash > 0f) {
                    drawCircle(
                        color = Color.White.copy(alpha = flash * 0.35f),
                        radius = minDim * 0.11f * (0.5f + 0.5f * flash),
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val iconT = if (reducedMotion) 1f else ((time.value - 0.40f) / 0.26f).coerceIn(0f, 1f)
                alpha = iconT.coerceIn(0f, 1f)
                val scale = 0.55f + 0.45f * backOut(iconT)
                scaleX = scale
                scaleY = scale
            }
        ) {
            // Simgenin arkasındaki yumuşak hale.
            Box(
                modifier = Modifier
                    .size(170.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                SplashCyan.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedBeatBoxIcon(
                    modifier = Modifier.size(126.dp),
                    animate = false,
                    corner = 34.dp
                )
            }

            Spacer(Modifier.height(26.dp))

            Text(
                text = "BeatBox",
                style = TextStyle(
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.onBackground,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.onBackground
                        )
                    ),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.graphicsLayer {
                    val titleT = if (reducedMotion) 1f else ((time.value - 0.64f) / 0.16f).coerceIn(0f, 1f)
                    alpha = titleT
                    translationY = (1f - titleT) * 18.dp.toPx()
                }
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = strings.get("splash_tagline"),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                letterSpacing = 2.4.sp,
                modifier = Modifier.graphicsLayer {
                    val subT = if (reducedMotion) 1f else ((time.value - 0.70f) / 0.16f).coerceIn(0f, 1f)
                    alpha = subT
                }
            )
        }
    }
}

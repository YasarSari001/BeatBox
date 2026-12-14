package com.blackstack.beatbox.desktop

import androidx.compose.ui.graphics.Color
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import java.io.ByteArrayInputStream

/**
 * Görüntüden dominates (baskın) renkleri çıkarır.
 *
 * Basit kutuplama: pikselleri renk kümelerine ayırır, en çok geçen kümenin
 * ortalamasını dominates reng olarak döner. Albüm kapağından tema rengi
 * üretmek için yeterlidir.
 */
object DesktopColorExtractor {

    /**
     * [image] içinden baskın renkleri döner.
     *
     * @param maxColors döndürülecek maksimum renk sayısı
     * @return sıralı liste (en baskından başlayarak), her biri [Color] ve oranı
     */
    fun dominantColors(image: BufferedImage, maxColors: Int = 5): List<ColorSwatch> {
        if (image.width <= 0 || image.height <= 0) return emptyList()

        val rgb = IntArray(image.width * image.height)
        image.getRGB(0, 0, image.width, image.height, rgb, 0, image.width)

        // Her pikseli 8-bit kuantize et: (r>>4, g>>4, b>>4) -> 4096 küme
        val buckets = IntArray(4096)
        var index = 0
        while (index < rgb.size) {
            val p = rgb[index]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            buckets[((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)]++
            index++
        }

        val total = rgb.size
        val swatches = mutableListOf<ColorSwatch>()
        for (i in buckets.indices) {
            val count = buckets[i]
            if (count == 0) continue
            val r = ((i shr 8) and 0xF) * 17 + 8
            val g = ((i shr 4) and 0xF) * 17 + 8
            val b = (i and 0xF) * 17 + 8
            swatches += ColorSwatch(Color(r / 255f, g / 255f, b / 255f), count / total.toFloat())
        }
        return swatches.sortedByDescending { it.ratio }.take(maxColors)
    }

    /** Renk ve oranı. */
    data class ColorSwatch(val color: Color, val ratio: Float)

    /**
     * En baskın renkten başlayan, okunabilir (kontrastlı) bir ikili renk çifti üretir:
     * [primary] ve [onPrimary].
     */
    fun themeFromDominant(image: BufferedImage): Pair<Color, Color> {
        val swatches = dominantColors(image, 8)
        if (swatches.isEmpty()) return Color(0xFFA855F7) to Color.White
        val primary = swatches.first().color
        val onPrimary = if (luminance(primary) > 0.5f) Color(0xFF0A0A0A) else Color.White
        return primary to onPrimary
    }

    /** Görüntü bytes'ından tema rengi çifti üretir. */
    fun themeFromBytes(bytes: ByteArray): Pair<Color, Color> =
        runCatching {
            val image = ImageIO.read(ByteArrayInputStream(bytes)) ?: return@runCatching Color(0xFFA855F7) to Color.White
            themeFromDominant(image)
        }.getOrDefault(Color(0xFFA855F7) to Color.White)

    private fun luminance(color: Color): Float {
        val r = color.red
        val g = color.green
        val b = color.blue
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }
}

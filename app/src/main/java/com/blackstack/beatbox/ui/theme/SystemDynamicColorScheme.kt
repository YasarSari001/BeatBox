package com.blackstack.beatbox.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Metin/rengin okunabilirliğini kontrol eder; gerekirse renk swap yapar.
 */
fun Color.isReadableOn(background: Color): Boolean {
    val thisLum = calculateLuminance(this)
    val bgLum = calculateLuminance(background)
    val contrast = (Math.max(thisLum, bgLum) + 0.05) / (Math.min(thisLum, bgLum) + 0.05)
    return contrast >= 4.5
}

/**
 * Renklerin parlaklık (luminance) değerini hesaplar.
 * Relative luminance formülü: 0.299*R + 0.587*G + 0.114*B
 */
fun calculateLuminance(color: Color): Float {
    val r = color.red
    val g = color.green
    val b = color.blue
    return 0.299f * r + 0.587f * g + 0.114f * b
}

/**
 * Renkleri iki renk arasında interpolasyon yapar.
 */
fun Color.lerp(other: Color, t: Float): Color {
    val r = (red + (other.red - red) * t).coerceIn(0f, 1f)
    val g = (green + (other.green - green) * t).coerceIn(0f, 1f)
    val b = (blue + (other.blue - blue) * t).coerceIn(0f, 1f)
    val a = (alpha + (other.alpha - alpha) * t).coerceIn(0f, 1f)
    return Color(r, g, b, a)
}

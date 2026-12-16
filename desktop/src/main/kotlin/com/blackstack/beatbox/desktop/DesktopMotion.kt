package com.blackstack.beatbox.desktop

/**
 * Sayfa geçişlerinde uygulanan hareket bulanıklılığının gücü.
 *
 * Değer, geçiş sırasında içeriğe uygulanan en yüksek bulanıklık yarıçapıdır (dp).
 */
enum class DesktopMotionBlurLevel(val blurDp: Int) {
    LOW(2),
    MEDIUM(4),
    HIGH(7);

    val labelKey: String
        get() = when (this) {
            LOW -> "motion_blur_low"
            MEDIUM -> "motion_blur_medium"
            HIGH -> "motion_blur_high"
        }
}

/**
 * Sayfa geçişlerindeki kısa sarsıntının (masaüstü titreşim karşılığı) gücü.
 */
enum class DesktopHapticLevel(val amplitudeDp: Int, val durationMs: Int) {
    LIGHT(3, 180),
    STRONG(7, 280);

    val labelKey: String
        get() = when (this) {
            LIGHT -> "haptic_light"
            STRONG -> "haptic_strong"
        }
}

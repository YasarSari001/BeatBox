package com.blackstack.beatbox.desktop

import kotlin.math.abs

/**
 * Pencereyi hızlıca ileri geri sürükleme (sarsma) hareketini algılar.
 *
 * Masaüstünde ivmeölçer yoktur; APK'daki "sarsınca karıştır" özelliğinin
 * karşılığı olarak pencere sürüklenirken konum örnekleri (dp) beslenir.
 * Kısa bir süre içinde yeterince yön değişimi olursa `true` döner ve sezgi
 * sıfırlanır. Saf sınıftır; zaman dışarıdan verildiği için birim testi kolaydır.
 */
class ShakeDetector(
    private val thresholdDp: Float = 24f,
    private val windowMs: Long = 900L,
    private val requiredReversals: Int = 4,
    private val cooldownMs: Long = 1500L,
) {
    private var anchorX = 0f
    private var anchorY = 0f
    private var hasAnchor = false
    private var axis = 0 // 0 = yok, 1 = yatay, 2 = dikey
    private var direction = 0 // -1 / +1
    private val reversals = ArrayDeque<Long>()
    private var lastTriggerAt: Long? = null

    /** Birikmiş örnekleri ve yön durumunu temizler. */
    fun reset() {
        hasAnchor = false
        axis = 0
        direction = 0
        reversals.clear()
    }

    /**
     * Yeni pencere konumunu işler. Sarsma algılanırsa `true` döner.
     *
     * Küçük titreşimler birikmez: yalnızca son çapa noktasından en az
     * [thresholdDp] uzaklaşan hareketler "anlamlı" sayılır.
     */
    fun onPosition(x: Float, y: Float, timeMs: Long): Boolean {
        if (!hasAnchor) {
            anchorX = x
            anchorY = y
            hasAnchor = true
            return false
        }
        val dx = x - anchorX
        val dy = y - anchorY
        val adx = abs(dx)
        val ady = abs(dy)
        if (adx < thresholdDp && ady < thresholdDp) return false

        val dominantAxis: Int
        val dominantDelta: Float
        if (adx >= ady) {
            dominantAxis = 1
            dominantDelta = dx
        } else {
            dominantAxis = 2
            dominantDelta = dy
        }
        // Yeni anlamlı hareketten sonra çapa buraya taşınır.
        anchorX = x
        anchorY = y
        val sign = if (dominantDelta > 0f) 1 else -1

        if (dominantAxis != axis) {
            // Eksen değişti: yeni eksenin ilk yönü başlangıç kabul edilir.
            axis = dominantAxis
            direction = sign
            return false
        }
        if (sign != direction) {
            direction = sign
            reversals.addLast(timeMs)
            while (reversals.isNotEmpty() && timeMs - reversals.first() > windowMs) {
                reversals.removeFirst()
            }
            val last = lastTriggerAt
            if (reversals.size >= requiredReversals && (last == null || timeMs - last > cooldownMs)) {
                lastTriggerAt = timeMs
                reversals.clear()
                axis = 0
                direction = 0
                return true
            }
        }
        return false
    }
}

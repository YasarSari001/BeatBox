package com.blackstack.beatbox.desktop

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopShakeTest {

    @Test
    fun horizontalBackAndForthTriggersAfterEnoughReversals() {
        val detector = ShakeDetector()
        // İlk örnek yalnızca çapayı belirler.
        assertFalse(detector.onPosition(0f, 0f, 0L))
        // İlk anlamlı hareket yönü belirler, geri dönüş sayılmaz.
        assertFalse(detector.onPosition(40f, 0f, 100L))
        // Dört yön değişimi penceresi içinde tamamlanınca tetiklenir.
        assertFalse(detector.onPosition(0f, 0f, 200L))
        assertFalse(detector.onPosition(40f, 0f, 300L))
        assertFalse(detector.onPosition(0f, 0f, 400L))
        assertTrue(detector.onPosition(40f, 0f, 500L))
    }

    @Test
    fun slowReversalsOutsideWindowDoNotTrigger() {
        val detector = ShakeDetector()
        detector.onPosition(0f, 0f, 0L)
        detector.onPosition(40f, 0f, 100L)
        assertFalse(detector.onPosition(0f, 0f, 1_500L))
        assertFalse(detector.onPosition(40f, 0f, 3_000L))
        assertFalse(detector.onPosition(0f, 0f, 4_500L))
        assertFalse(detector.onPosition(40f, 0f, 6_000L))
    }

    @Test
    fun tinyJitterNeverTriggers() {
        val detector = ShakeDetector()
        detector.onPosition(100f, 100f, 0L)
        var time = 100L
        repeat(20) { index ->
            val offset = if (index % 2 == 0) 5f else -5f
            assertFalse(detector.onPosition(100f + offset, 100f, time))
            time += 50
        }
    }

    @Test
    fun cooldownSuppressesImmediateRetrigger() {
        val detector = ShakeDetector()
        detector.onPosition(0f, 0f, 0L)
        detector.onPosition(50f, 0f, 100L)
        detector.onPosition(0f, 0f, 200L)
        detector.onPosition(50f, 0f, 300L)
        detector.onPosition(0f, 0f, 400L)
        assertTrue(detector.onPosition(50f, 0f, 500L))
        // Bekleme süresi dolmadan yeni sarsma tetiklemez.
        detector.onPosition(0f, 0f, 600L)
        detector.onPosition(50f, 0f, 700L)
        detector.onPosition(0f, 0f, 800L)
        detector.onPosition(50f, 0f, 900L)
        assertFalse(detector.onPosition(0f, 0f, 1_000L))
        // Bekleme süresi dolduktan sonra yeniden tetiklenir.
        detector.onPosition(50f, 0f, 3_000L)
        detector.onPosition(0f, 0f, 3_100L)
        detector.onPosition(50f, 0f, 3_200L)
        assertTrue(detector.onPosition(0f, 0f, 3_300L))
        // Yeni bekleme süresi içinde hemen ikinci kez tetiklenmez.
        detector.onPosition(50f, 0f, 3_400L)
        assertFalse(detector.onPosition(0f, 0f, 3_500L))
    }

    @Test
    fun verticalShakeAlsoTriggersAndResetClearsState() {
        val detector = ShakeDetector()
        detector.onPosition(0f, 0f, 0L)
        detector.onPosition(0f, 40f, 100L)
        detector.onPosition(0f, 0f, 200L)
        detector.onPosition(0f, 40f, 300L)
        detector.onPosition(0f, 0f, 400L)
        assertTrue(detector.onPosition(0f, 40f, 500L))

        // Sıfırlama sonrası ilk örnek yeniden çapa olur.
        detector.reset()
        assertFalse(detector.onPosition(0f, 0f, 600L))
        assertFalse(detector.onPosition(40f, 0f, 700L))
    }
}

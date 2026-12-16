package com.blackstack.beatbox.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopPowerTest {

    @Test
    fun helperStartsOnlyWhenStateChanges() {
        val original = DesktopKeepAwake.starter
        var starts = 0
        DesktopKeepAwake.starter = {
            starts++
            null
        }
        try {
            DesktopKeepAwake.release()
            assertFalse(DesktopKeepAwake.enabled)

            DesktopKeepAwake.setEnabled(true)
            assertEquals(1, starts)
            assertTrue(DesktopKeepAwake.enabled)

            // Aynı istek tekrar gelince yeni süreç başlatılmaz.
            DesktopKeepAwake.setEnabled(true)
            assertEquals(1, starts)

            DesktopKeepAwake.setEnabled(false)
            assertFalse(DesktopKeepAwake.enabled)
            assertEquals(1, starts)

            DesktopKeepAwake.setEnabled(true)
            assertEquals(2, starts)
            assertTrue(DesktopKeepAwake.enabled)
        } finally {
            DesktopKeepAwake.release()
            DesktopKeepAwake.starter = original
        }
    }

    @Test
    fun releaseResetsEnabledState() {
        val original = DesktopKeepAwake.starter
        DesktopKeepAwake.starter = { null }
        try {
            DesktopKeepAwake.setEnabled(true)
            assertTrue(DesktopKeepAwake.enabled)
            DesktopKeepAwake.release()
            assertFalse(DesktopKeepAwake.enabled)
        } finally {
            DesktopKeepAwake.release()
            DesktopKeepAwake.starter = original
        }
    }
}

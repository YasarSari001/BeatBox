package com.blackstack.beatbox.desktop

import javax.sound.sampled.Mixer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopAudioFocusTest {

    private class TestMixerInfo(name: String) : Mixer.Info(name, "BeatBox", name, "1.0")

    private fun device(id: String, name: String = id): AudioDevice =
        AudioDevice(id = id, name = name, info = TestMixerInfo(name))

    @Test
    fun selectedDeviceLostWhilePlayingAndRestoredLater() {
        val focus = DesktopAudioFocus()
        val a = device("a", "Speakers")
        val b = device("b", "USB DAC")

        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(a, b), "a", playing = true))
        assertEquals(DesktopAudioFocus.Event.LOST, focus.onDevices(listOf(b), "a", playing = true))
        // Duraklatıldıktan sonra cihaz hâlâ yokken yeni olay üretilmez.
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(b), "a", playing = false))
        assertEquals(DesktopAudioFocus.Event.RESTORED, focus.onDevices(listOf(a, b), "a", playing = false))
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(a, b), "a", playing = true))
    }

    @Test
    fun defaultOutputPausesWhenHeadphonesAreUnplugged() {
        val focus = DesktopAudioFocus()
        val speakers = device("spk", "Speakers (Realtek(R) Audio)")
        val headphones = device("hp", "Headphones (Jabra Evolve2)")

        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(speakers, headphones), "", playing = true))
        assertEquals(DesktopAudioFocus.Event.LOST, focus.onDevices(listOf(speakers), "", playing = true))
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(speakers), "", playing = false))
        // Aynı kulaklık geri takılınca sürdürülür.
        assertEquals(DesktopAudioFocus.Event.RESTORED, focus.onDevices(listOf(speakers, headphones), "", playing = false))
    }

    @Test
    fun defaultOutputWithoutHeadphonesNeverTriggers() {
        val focus = DesktopAudioFocus()
        val speakers = device("spk", "Speakers (Realtek(R) Audio)")
        val monitor = device("mon", "LG UltraFine")

        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(speakers, monitor), "", playing = true))
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(speakers), "", playing = true))
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(speakers, monitor), "", playing = true))
    }

    @Test
    fun lossWhilePausedDoesNotPauseOrArmRestore() {
        val focus = DesktopAudioFocus()
        val a = device("a", "Speakers")
        focus.onDevices(listOf(a), "a", playing = false)
        // Duraklatılmışken cihaz kaybolur: olay yok, taban güncellenir.
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(emptyList(), "a", playing = false))
        // Cihaz geri geldiğinde çalma yoksa "kaldığı yerden devam" üretilmez.
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(a), "a", playing = false))
    }

    @Test
    fun changingSelectedDeviceRebaselines() {
        val focus = DesktopAudioFocus()
        val a = device("a", "Speakers")
        val b = device("b", "USB DAC")
        focus.onDevices(listOf(a), "a", playing = true)
        // Seçim değişince yeni cihazın ilk durumu temel kabul edilir;
        // eksik olan yeni cihaz kayıp sayılmaz.
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(a), "b", playing = true))
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(listOf(a, b), "b", playing = true))
        // Taban artık "b var"; sonraki kayıp olay üretir.
        assertEquals(DesktopAudioFocus.Event.LOST, focus.onDevices(listOf(a), "b", playing = true))
    }

    @Test
    fun resetMakesNextSnapshotBaseline() {
        val focus = DesktopAudioFocus()
        val a = device("a", "Speakers")
        focus.onDevices(listOf(a), "a", playing = true)
        focus.onDevices(emptyList(), "a", playing = true)
        focus.reset()
        // Sıfırlama sonrası cihaz hâlâ yokken bile yeni başlangıç yapılmaz.
        assertEquals(DesktopAudioFocus.Event.NONE, focus.onDevices(emptyList(), "a", playing = true))
        focus.onDevices(listOf(a), "a", playing = true)
        assertEquals(DesktopAudioFocus.Event.LOST, focus.onDevices(emptyList(), "a", playing = true))
    }

    @Test
    fun headphoneNamesAreRecognised() {
        assertTrue(DesktopAudioFocus.looksLikeHeadphones("Headphones (Realtek(R) Audio)"))
        assertTrue(DesktopAudioFocus.looksLikeHeadphones("Kulaklıklar (JBL Tune760NC)"))
        assertTrue(DesktopAudioFocus.looksLikeHeadphones("WH-1000XM5 Headset"))
        assertTrue(DesktopAudioFocus.looksLikeHeadphones("AirPods Pro"))
        assertFalse(DesktopAudioFocus.looksLikeHeadphones("Speakers (Realtek(R) Audio)"))
        assertFalse(DesktopAudioFocus.looksLikeHeadphones("HDMI Output"))
    }
}

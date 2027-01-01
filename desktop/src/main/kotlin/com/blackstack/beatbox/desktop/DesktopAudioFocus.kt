package com.blackstack.beatbox.desktop

/**
 * Masaüstü ses odağı ve çıkış kaybı koruması.
 *
 * Android'de `AudioManager` ses odağı ve `ACTION_AUDIO_BECOMING_NOISY` yayını
 * kulaklık çıkınca çalmayı duraklatır, cihaz geri gelince kaldığı yerden
 * sürdürür. Windows'ta Java Sound böyle bir olay yayınlamadığından çıkış
 * cihaz listesi belirli aralıklarla yoklanır; bu sınıf yalnızca karar
 * mantığını tutar (saf, birim testine uygun):
 *
 * - Belirli bir çıkış cihazı seçiliyse o cihazın kaybolması "odak kaybı",
 *   listeye geri dönmesi "odak kazancı" sayılır.
 * - Sistem varsayılanı seçiliyse kulaklık benzeri bir cihazın kaybolması
 *   (kulaklık çıkarma) odak kaybı, geri gelmesi odak kazancı sayılır.
 */
class DesktopAudioFocus {

    enum class Event { NONE, LOST, RESTORED }

    private var lastSelectedId: String? = null
    private var present = false
    private var baselineReady = false
    private var waitingForRestore = false

    /** Temel durumu sıfırlar; sonraki anlık görüntü yeni başlangıç kabul edilir. */
    fun reset() {
        lastSelectedId = null
        present = false
        baselineReady = false
        waitingForRestore = false
    }

    /**
     * Cihaz listesinin yeni anlık görüntüsünü işler.
     *
     * [playing] yalnızca çalma sırasındaki kayıpların duraklatma üretmesini
     * sağlar; zaten duraklatılmışken cihaz kaybı olay üretmez.
     */
    fun onDevices(devices: List<AudioDevice>, selectedId: String, playing: Boolean): Event {
        val nowPresent = if (selectedId.isBlank()) {
            devices.any { looksLikeHeadphones(it.name) }
        } else {
            devices.any { it.id == selectedId }
        }

        if (waitingForRestore) {
            if (!nowPresent) return Event.NONE
            waitingForRestore = false
            present = true
            lastSelectedId = selectedId
            baselineReady = true
            return Event.RESTORED
        }

        if (!baselineReady || lastSelectedId != selectedId) {
            lastSelectedId = selectedId
            present = nowPresent
            baselineReady = true
            return Event.NONE
        }

        val lost = present && !nowPresent
        present = nowPresent
        if (lost && playing) {
            waitingForRestore = true
            return Event.LOST
        }
        return Event.NONE
    }

    companion object {
        private val HEADPHONE_KEYWORDS = listOf(
            "headphone", "headset", "earphone", "earbud", "airpod",
            "kulaklik", "kulaklık",
        )

        /** Cihaz adı kulaklık benzeri bir çıkışı işaret ediyor mu? */
        fun looksLikeHeadphones(name: String): Boolean {
            val lower = name.lowercase()
            return HEADPHONE_KEYWORDS.any { lower.contains(it) }
        }
    }
}

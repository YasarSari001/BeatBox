package com.blackstack.beatbox.desktop

import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Mixer

/** Java Sound üzerinden seçilebilen bir ses çıkış cihazı. */
data class AudioDevice(
    val id: String,
    val name: String,
    internal val info: Mixer.Info,
)

/**
 * Sistemdeki ses çıkışlarını listeler ve kalıcı cihaz kimliğini çözer.
 *
 * Kimlik cihazın Mixer bilgilerinden üretilir; uygulama yeniden başlatıldığında
 * aynı cihaz bulunamazsa sistem varsayılanına güvenli biçimde dönülür.
 */
object AudioDevices {
    const val DEFAULT_ID = ""

    fun available(): List<AudioDevice> = AudioSystem.getMixerInfo().mapNotNull { info ->
        val supportsPlayback = runCatching {
            val mixer = AudioSystem.getMixer(info)
            mixer.sourceLineInfo.isNotEmpty()
        }.getOrDefault(false)
        if (!supportsPlayback) return@mapNotNull null
        AudioDevice(
            id = deviceId(info),
            name = info.name.ifBlank { info.description },
            info = info,
        )
    }.distinctBy { it.id }.sortedBy { it.name.lowercase() }

    fun resolve(id: String?): Mixer.Info? {
        if (id.isNullOrBlank()) return null
        return available().firstOrNull { it.id == id }?.info
    }

    fun deviceId(info: Mixer.Info): String = listOf(
        info.name,
        info.vendor,
        info.description,
        info.version,
    ).joinToString("\u001F")
}

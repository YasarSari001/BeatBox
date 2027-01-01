package com.blackstack.beatbox.playlist

import java.util.Locale

/**
 * Tek bir M3U / M3U8 çalma listesi satırı.
 *
 * [location] platforma göre tam dosya yolu ya da yalnızca dosya adı olabilir;
 * [matchLocation] iki platform arasında (Windows ↔ Android) eşleştirmeyi sağlar.
 */
data class M3uEntry(
    val location: String,
    val title: String? = null,
    val artist: String? = null,
    val durationSeconds: Int = -1,
)

/**
 * Android ve masaüstü için ortak M3U / M3U8 okuyucu ve yazıcı.
 *
 * Saf Kotlin'dir; dış bağımlılık içermez.
 */
object M3uPlaylist {

    private const val HEADER = "#EXTM3U"
    private const val EXTINF = "#EXTINF:"

    /** Girdileri UTF-8 uyumlu `#EXTM3U` metnine dönüştürür. */
    fun format(entries: List<M3uEntry>): String = buildString {
        appendLine(HEADER)
        for (entry in entries) {
            val location = sanitizeLine(entry.location)
            if (location.isBlank()) continue
            val display = buildDisplay(entry.artist, entry.title)
            if (display.isNotBlank()) {
                val dur = if (entry.durationSeconds >= 0) entry.durationSeconds else -1
                append(EXTINF).append(dur).append(',').appendLine(display)
            }
            appendLine(location)
        }
    }

    /** M3U / M3U8 metnini girdilere ayrıştırır; yorum ve boş satırları atlar. */
    fun parse(content: String): List<M3uEntry> {
        val cleaned = content.removePrefix("\uFEFF")
        val result = mutableListOf<M3uEntry>()
        var pendingDuration = -1
        var pendingArtist: String? = null
        var pendingTitle: String? = null

        for (rawLine in cleaned.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith(EXTINF, ignoreCase = true)) {
                val meta = line.substring(EXTINF.length)
                val comma = meta.indexOf(',')
                if (comma >= 0) {
                    pendingDuration = meta.substring(0, comma).trim().toDoubleOrNull()?.toInt() ?: -1
                    val display = meta.substring(comma + 1).trim()
                    val dash = display.indexOf(" - ")
                    if (dash > 0) {
                        pendingArtist = display.substring(0, dash).trim().ifBlank { null }
                        pendingTitle = display.substring(dash + 3).trim().ifBlank { null }
                    } else {
                        pendingArtist = null
                        pendingTitle = display.ifBlank { null }
                    }
                }
                continue
            }
            if (line.startsWith("#")) continue
            result.add(
                M3uEntry(
                    location = line,
                    title = pendingTitle,
                    artist = pendingArtist,
                    durationSeconds = pendingDuration,
                )
            )
            pendingDuration = -1
            pendingArtist = null
            pendingTitle = null
        }
        return result
    }

    /**
     * Bir M3U girdisini yerel kitaplık listesinde eşleştirir.
     *
     * Sırasıyla dosya adı gövdesi, `sanatçı + başlık` ve yalnızca (tekil) `başlık`
     * üzerinden eşleştirme denenir. Böylece masaüstünde oluşturulan `.m3u8`
     * dosyası telefonda farklı klasör yolunda olsa bile şarkıyı bulabilir.
     */
    fun <T> matchLocation(
        entry: M3uEntry,
        candidates: List<T>,
        fileNameOf: (T) -> String,
        titleOf: (T) -> String,
        artistOf: (T) -> String,
    ): T? {
        if (candidates.isEmpty()) return null
        val targetStem = normalizeStem(entry.location)
        if (targetStem.isNotEmpty()) {
            val byFile = candidates.firstOrNull { normalizeStem(fileNameOf(it)) == targetStem }
            if (byFile != null) return byFile
        }
        val targetTitle = normalizeText(entry.title.orEmpty())
        val targetArtist = normalizeText(entry.artist.orEmpty())
        if (targetTitle.isNotEmpty() && targetArtist.isNotEmpty()) {
            val byArtistTitle = candidates.firstOrNull {
                normalizeText(titleOf(it)) == targetTitle &&
                    normalizeText(artistOf(it)) == targetArtist
            }
            if (byArtistTitle != null) return byArtistTitle
        }
        if (targetTitle.isNotEmpty()) {
            val matches = candidates.filter { normalizeText(titleOf(it)) == targetTitle }
            if (matches.size == 1) return matches.first()
        }
        return null
    }

    /** Windows/Unix yolundan uzantısız, normalize edilmiş dosya adını çıkarır. */
    fun normalizeStem(pathOrName: String): String {
        val afterSlash = pathOrName.substringAfterLast('/').substringAfterLast('\\')
        val decoded = afterSlash.replace("%20", " ")
        val withoutExt = decoded.substringBeforeLast('.', decoded)
        return normalizeText(withoutExt)
    }

    /** Karşılaştırma için boşlukları sadeleştirip küçük harfe çevirir. */
    fun normalizeText(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(WHITESPACE, " ")

    private fun buildDisplay(artist: String?, title: String?): String {
        val cleanArtist = sanitizeLine(artist.orEmpty())
        val cleanTitle = sanitizeLine(title.orEmpty())
        return when {
            cleanArtist.isNotBlank() && cleanTitle.isNotBlank() -> "$cleanArtist - $cleanTitle"
            cleanTitle.isNotBlank() -> cleanTitle
            else -> ""
        }
    }

    private fun sanitizeLine(value: String): String =
        value.replace(WHITESPACE, " ").trim()

    private val WHITESPACE = Regex("""\s+""")
}

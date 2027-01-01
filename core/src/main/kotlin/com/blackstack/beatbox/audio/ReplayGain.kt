package com.blackstack.beatbox.audio

import kotlin.math.pow

/**
 * Android ve masaüstü için ortak ReplayGain ayrıştırma ve kazanç hesabı.
 *
 * Saf Kotlin'dir; dış bağımlılık olmadan ID3v2/Vorbis/MP4 başlık baytlarından
 * `REPLAYGAIN_TRACK_GAIN` ve `REPLAYGAIN_ALBUM_GAIN` etiketlerini okuyabilir.
 */
object ReplayGain {

    private const val MIN_DB = -18f
    private const val MAX_DB = 12f
    private val DB_REGEX = Regex("""(-?\d+(?:[.,]\d+)?)\s*(?:db)?""", RegexOption.IGNORE_CASE)

    /** Metin halindeki dB değerini (`"-6.42 dB"`, `"+2,1 dB"`) sayıya çevirir. */
    fun parseGainDb(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        val value = DB_REGEX.find(raw.trim())?.groupValues?.get(1)
            ?.replace(',', '.')
            ?.toFloatOrNull()
            ?: return null
        return value.takeIf { it.isFinite() }?.coerceIn(MIN_DB, MAX_DB)
    }

    /** dB kazancını doğrusal PCM çarpanına (0,25× – 4×) dönüştürür. */
    fun gainMultiplier(db: Float?): Float =
        if (db == null) 1f else (10.0.pow(db / 20.0)).toFloat().coerceIn(0.25f, 4f)

    /**
     * Dosya başlığı baytlarında ReplayGain etiketi arar.
     *
     * Önce parça kazancı (`REPLAYGAIN_TRACK_GAIN`), yoksa albüm kazancı
     * (`REPLAYGAIN_ALBUM_GAIN`) kullanılır. Hem `KEY=value` (Vorbis/FLAC/OGG)
     * hem de `KEY\0value` (ID3v2 `TXXX`) düzenlerini destekler.
     */
    fun extractGainDbFromHeader(bytes: ByteArray): Float? {
        if (bytes.isEmpty()) return null
        val text = String(bytes, Charsets.ISO_8859_1)
        return findTagDb(text, "REPLAYGAIN_TRACK_GAIN")
            ?: findTagDb(text, "replaygain_track_gain")
            ?: findTagDb(text, "REPLAYGAIN_ALBUM_GAIN")
            ?: findTagDb(text, "replaygain_album_gain")
    }

    private fun findTagDb(haystack: String, key: String): Float? {
        var from = 0
        while (true) {
            val idx = haystack.indexOf(key, startIndex = from, ignoreCase = true)
            if (idx < 0) return null
            val after = idx + key.length
            // Değer aynı satırda '=' veya NUL/boşluk sonrasında bulunur.
            var cursor = after
            val limit = minOf(haystack.length, after + 48)
            while (cursor < limit) {
                val c = haystack[cursor]
                if (c == '=' || c == '\u0000' || c == ' ' || c == '\t' || c == '\u0003') {
                    cursor++
                } else {
                    break
                }
            }
            if (cursor < limit) {
                val slice = haystack.substring(cursor, limit)
                    .takeWhile { it != '\u0000' && it != '\n' && it != '\r' }
                val parsed = parseGainDb(slice)
                if (parsed != null) return parsed
            }
            from = after
        }
    }
}

package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.metadata.SongMetadataCandidate
import com.blackstack.beatbox.metadata.SongMetadataCoreMatcher
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Masaüstü etiket düzenleyicisi için Deezer (öncelikli) ve iTunes (yedek)
 * üzerinden şarkı bilgisi arar; eşleşme `:core` içindeki
 * [SongMetadataCoreMatcher] ile doğrulanır.
 */
object DesktopMetadataFetcher {

    fun searchBest(
        title: String,
        artist: String?,
        durationSeconds: Double,
    ): SongMetadataCandidate? {
        val query = SongMetadataCoreMatcher.buildCleanQuery(title, artist)
        if (query.isBlank()) return null
        val durationMs = (durationSeconds * 1000.0).toLong().coerceAtLeast(0L)

        val deezer = runCatching { searchDeezer(query) }.getOrDefault(emptyList())
        SongMetadataCoreMatcher.pickBest(title, artist, durationMs, deezer)?.let { return it }

        val itunes = runCatching { searchItunes(query) }.getOrDefault(emptyList())
        return SongMetadataCoreMatcher.pickBest(title, artist, durationMs, itunes)
    }

    private fun searchDeezer(query: String): List<SongMetadataCandidate> {
        val url = "https://api.deezer.com/search?q=${URLEncoder.encode(query, "UTF-8")}&limit=8"
        val body = httpGet(url) ?: return emptyList()
        return parseDeezerCandidates(body)
    }

    private fun searchItunes(query: String): List<SongMetadataCandidate> {
        val url = "https://itunes.apple.com/search?term=${URLEncoder.encode(query, "UTF-8")}&entity=song&limit=8"
        val body = httpGet(url) ?: return emptyList()
        return parseItunesCandidates(body)
    }

    internal fun parseDeezerCandidates(json: String): List<SongMetadataCandidate> {
        val root = MiniJson.parseObject(json) ?: return emptyList()
        val data = root["data"] as? List<*> ?: return emptyList()
        return data.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val title = obj["title"]?.toString()?.trim().orEmpty()
            val artistMap = obj["artist"] as? Map<*, *>
            val artist = artistMap?.get("name")?.toString()?.trim().orEmpty()
            if (title.isBlank() || artist.isBlank()) return@mapNotNull null
            val albumMap = obj["album"] as? Map<*, *>
            val album = albumMap?.get("title")?.toString()?.trim()?.ifBlank { null }
            val cover = listOf("cover_big", "cover_medium", "cover_xl")
                .firstNotNullOfOrNull { albumMap?.get(it)?.toString()?.trim()?.ifBlank { null } }
            val trackPos = (obj["track_position"] as? Number)?.toInt()?.takeIf { it > 0 }?.toString()
            SongMetadataCandidate(
                title = title,
                artist = artist,
                durationSeconds = (obj["duration"] as? Number)?.toInt() ?: 0,
                artworkUrl = cover,
                source = "deezer",
                album = album,
                year = obj["release_date"]?.toString()?.take(4)?.ifBlank { null },
                trackNumber = trackPos,
                albumArtist = artist,
                isrc = obj["isrc"]?.toString()?.trim()?.ifBlank { null },
            )
        }
    }

    internal fun parseItunesCandidates(json: String): List<SongMetadataCandidate> {
        val root = MiniJson.parseObject(json) ?: return emptyList()
        val results = root["results"] as? List<*> ?: return emptyList()
        return results.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val title = obj["trackName"]?.toString()?.trim().orEmpty()
            val artist = obj["artistName"]?.toString()?.trim().orEmpty()
            if (title.isBlank() || artist.isBlank()) return@mapNotNull null
            val artwork = obj["artworkUrl100"]?.toString()
                ?.replace("100x100bb", "600x600bb")
                ?.ifBlank { null }
            val durationSec = (((obj["trackTimeMillis"] as? Number)?.toLong() ?: 0L) / 1000L).toInt()
            val trackNo = (obj["trackNumber"] as? Number)?.toInt()?.takeIf { it > 0 }?.toString()
            SongMetadataCandidate(
                title = title,
                artist = artist,
                durationSeconds = durationSec,
                artworkUrl = artwork,
                source = "itunes",
                album = obj["collectionName"]?.toString()?.trim()?.ifBlank { null },
                year = obj["releaseDate"]?.toString()?.take(4)?.ifBlank { null },
                genre = obj["primaryGenreName"]?.toString()?.trim()?.ifBlank { null },
                trackNumber = trackNo,
                albumArtist = artist,
            )
        }
    }

    private fun httpGet(url: String): String? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "BeatBox-Desktop")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

/** Dış bağımlılıksız, özyinelemeli regex kullanmayan küçük JSON ayrıştırıcı. */
private class MiniJson(private val src: String) {
    private var i = 0

    companion object {
        fun parseObject(json: String): Map<String, Any?>? = runCatching {
            val parser = MiniJson(json)
            parser.skipWs()
            parser.readObject()
        }.getOrNull()
    }

    private fun skipWs() {
        while (i < src.length && src[i].isWhitespace()) i++
    }

    private fun readValue(): Any? {
        skipWs()
        if (i >= src.length) return null
        return when (src[i]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't' -> { i += 4; true }
            'f' -> { i += 5; false }
            'n' -> { i += 4; null }
            else -> readNumber()
        }
    }

    private fun readObject(): Map<String, Any?> {
        val map = linkedMapOf<String, Any?>()
        if (src.getOrNull(i) != '{') return map
        i++
        skipWs()
        if (src.getOrNull(i) == '}') { i++; return map }
        while (i < src.length) {
            skipWs()
            val key = readString()
            skipWs()
            if (src.getOrNull(i) == ':') i++
            map[key] = readValue()
            skipWs()
            when (src.getOrNull(i)) {
                ',' -> i++
                '}' -> { i++; return map }
                else -> return map
            }
        }
        return map
    }

    private fun readArray(): List<Any?> {
        val list = mutableListOf<Any?>()
        if (src.getOrNull(i) != '[') return list
        i++
        skipWs()
        if (src.getOrNull(i) == ']') { i++; return list }
        while (i < src.length) {
            list += readValue()
            skipWs()
            when (src.getOrNull(i)) {
                ',' -> i++
                ']' -> { i++; return list }
                else -> return list
            }
        }
        return list
    }

    private fun readString(): String {
        if (src.getOrNull(i) != '"') return ""
        i++
        val sb = StringBuilder()
        while (i < src.length) {
            val c = src[i++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> if (i < src.length) {
                    val esc = src[i++]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> if (i + 4 <= src.length) {
                            val hex = src.substring(i, i + 4)
                            hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                            i += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun readNumber(): Number? {
        val start = i
        while (i < src.length && (src[i].isDigit() || src[i] in "-+.eE")) i++
        val raw = src.substring(start, i)
        return raw.toLongOrNull() ?: raw.toDoubleOrNull()
    }
}

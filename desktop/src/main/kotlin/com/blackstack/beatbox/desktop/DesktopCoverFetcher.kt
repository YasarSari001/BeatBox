package com.blackstack.beatbox.desktop

import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

/**
 * Gömülü kapağı olmayan parçalar için iTunes Search API'den albüm kapağı indirir.
 *
 * İndirilen görüntüler `~/.beatbox/covers/<hash>.jpg` olarak önbelleğe alınır;
 * böylece aynı albüm kapağı bir daha indirilmez. Başarısız denemeler oturum
 * boyunca yeniden denenmez.
 */
object DesktopCoverFetcher {
    private val cacheDir = File(System.getProperty("user.home"), ".beatbox/covers").apply {
        mkdirs()
    }
    private val failed = ConcurrentHashMap.newKeySet<String>()

    /** İndirilen (veya önbellekten okunan) kapak baytları; bulunamazsa null. */
    fun fetch(track: Track): ByteArray? {
        val title = track.title.trim()
        if (title.isEmpty()) return null
        val key = cacheKey(title, track.artist)
        if (key in failed) return null

        val cached = File(cacheDir, "$key.jpg")
        if (cached.isFile && cached.length() > 0L) {
            val bytes = runCatching { cached.readBytes() }.getOrNull()
            if (bytes != null) return bytes
        }

        val bytes = runCatching { download(track, title) }.getOrNull()
        if (bytes == null) {
            failed += key
            return null
        }
        runCatching { cached.writeBytes(bytes) }
        return bytes
    }

    /** Testler için: başarısız deneme kayıtlarını temizler. */
    internal fun resetFailures() {
        failed.clear()
    }

    private fun download(track: Track, title: String): ByteArray? {
        val query = listOf(title, track.artist.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        val searchUrl = "https://itunes.apple.com/search?term=" +
            URLEncoder.encode(query, "UTF-8") +
            "&entity=song&media=music&limit=1"
        val json = httpGet(searchUrl)?.toString(Charsets.UTF_8) ?: return null
        val artworkUrl = parseArtworkUrl(json) ?: return null
        val bytes = httpGet(artworkUrl) ?: return null
        // Bozuk/HTML yanıtları önbelleğe almamak için görüntüyü doğrula.
        val image = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull() ?: return null
        return if (image.width > 0 && image.height > 0) bytes else null
    }

    private fun httpGet(url: String): ByteArray? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "BeatBox-Desktop")
            setRequestProperty("Accept", "*/*")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    /** Başlık + sanatçıdan kararlı önbellek dosya adı üretir. */
    internal fun cacheKey(title: String, artist: String): String {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest("${title.trim().lowercase()}|${artist.trim().lowercase()}".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * iTunes arama yanıtındaki `artworkUrl100` adresini 600×600 sürümüne çevirir.
     *
     * Yanıtta kapak yoksa veya adres beklenen biçimde değilse null döner.
     */
    internal fun parseArtworkUrl(json: String): String? {
        val match = Regex("\"artworkUrl100\"\\s*:\\s*\"([^\"]+)\"").find(json) ?: return null
        val raw = match.groupValues[1]
            .replace("\\/", "/")
            .replace("\\u0026", "&")
        if (!raw.startsWith("http")) return null
        return raw.replace("100x100bb", "600x600bb")
    }
}

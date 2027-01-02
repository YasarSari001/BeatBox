package com.blackstack.beatbox.metadata

import java.net.URI
import java.text.Normalizer
import java.util.Base64
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

/**
 * Arka plan video klibinin kaynağı.
 */
enum class CanvasSourceKind {
    LOCAL_FILE,
    SPOTIFY_CANVAS,
    APPLE_MUSIC_MOTION,
}

/**
 * Çevrim içi Apple Music / iTunes arama sonucu adayı (saf Kotlin modeli).
 */
data class CanvasTrackCandidate(
    val collectionId: Long,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
    val explicit: Boolean? = null,
)

/**
 * Anonim Spotify katalog aramasından gelen parça adayı (saf Kotlin modeli).
 */
data class SpotifyTrackCandidate(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long = 0L,
)

/**
 * Canvas video çözümleme, URL güvenlik doğrulaması ve HLS varyant seçimi için
 * Android ve ağ bağımlılığı olmayan saf Kotlin yardımcıları.
 */
object CanvasCore {

    private val SPOTIFY_TRACK_REGEX = Regex(
        """(?:spotify:track:|open\.spotify\.com/(?:intl-[a-z]{2}/)?track/)([A-Za-z0-9]{22})""",
    )
    private val SPOTIFY_ID_ONLY_REGEX = Regex("""^[A-Za-z0-9]{22}$""")
    private const val SPOTIFY_TOTP_SECRET = ",7/*F(\"rLJ2oxaKL^f+E1xvP@N"
    const val SPOTIFY_TOTP_VERSION = 61
    private val JWT_REGEX = Regex("""eyJ[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""")
    private val AMP_ISS_REGEX = Regex(""""iss"\s*:\s*"AMPWebPlay"""")
    private val AMP_EXP_REGEX = Regex(""""exp"\s*:\s*(\d+)""")
    private val RESOLUTION_REGEX = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val BANDWIDTH_REGEX = Regex("""(?:^|,)BANDWIDTH=(\d+)""")
    private val CODECS_REGEX = Regex("""CODECS="([^"]+)"""")

    private val TRUSTED_CANVAS_DOMAINS = setOf(
        "scdn.co",
        "apple.com",
        "mzstatic.com",
        "akamaized.net",
    )

    private val VERSION_GUARD_WORDS = setOf(
        "acoustic",
        "cover",
        "demo",
        "instrumental",
        "karaoke",
        "live",
        "nightcore",
        "remix",
        "slowed",
        "sped",
    )

    /**
     * Anonim Spotify Web Player belirteci için 6 haneli TOTP kodu üretir.
     */
    fun generateSpotifyTotp(nowEpochMillis: Long = System.currentTimeMillis()): String {
        val raw = buildString(SPOTIFY_TOTP_SECRET.length * 2) {
            SPOTIFY_TOTP_SECRET.forEachIndexed { index, ch ->
                append(ch.code xor (index % 33 + 9))
            }
        }
        val key = raw.toByteArray(Charsets.UTF_8)
        val counter = (nowEpochMillis / 1000L) / 30L
        val data = ByteArray(8)
        for (i in 0 until 8) {
            data[7 - i] = ((counter ushr (8 * i)) and 0xFFL).toByte()
        }
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(key, "HmacSHA1"))
        val digest = mac.doFinal(data)
        val offset = digest.last().toInt() and 0x0F
        val binary = ((digest[offset].toInt() and 0x7F) shl 24) or
            ((digest[offset + 1].toInt() and 0xFF) shl 16) or
            ((digest[offset + 2].toInt() and 0xFF) shl 8) or
            (digest[offset + 3].toInt() and 0xFF)
        return (binary % 1_000_000).toString().padStart(6, '0')
    }

    /**
     * Spotify arama adaylarını başlık, sanatçı, süre ve sürüm korumalarıyla sıralar.
     */
    fun rankSpotifyTrackIds(
        rawTitle: String,
        rawArtist: String?,
        rawAlbum: String?,
        durationMs: Long,
        candidates: List<SpotifyTrackCandidate>,
        maxCandidates: Int = 3,
    ): List<String> {
        if (candidates.isEmpty() || maxCandidates <= 0) return emptyList()
        val (cleanTitle, cleanArtist) = SongMetadataCoreMatcher.cleanQueryPair(rawTitle, rawArtist)
        val effectiveTitle = cleanTitle.ifBlank { rawTitle }
        val effectiveArtist = cleanArtist ?: rawArtist
        val queryVersions = versionTokens(effectiveTitle)
        val normalizedAlbum = rawAlbum?.let(SongMetadataCoreMatcher::normalize).orEmpty()

        return candidates.mapNotNull { candidate ->
            if (!SPOTIFY_ID_ONLY_REGEX.matches(candidate.id)) return@mapNotNull null
            if (versionTokens(candidate.title) != queryVersions) return@mapNotNull null

            val metadataCandidate = SongMetadataCandidate(
                title = candidate.title,
                artist = candidate.artist,
                durationSeconds = (candidate.durationMs / 1000L).toInt(),
                album = candidate.album,
            )
            val picked = SongMetadataCoreMatcher.pickBest(
                queryTitle = effectiveTitle,
                queryArtist = effectiveArtist,
                queryDurationMs = durationMs,
                candidates = listOf(metadataCandidate),
            ) ?: return@mapNotNull null

            var totalScore = SongMetadataCoreMatcher.score(
                queryTitle = effectiveTitle,
                queryArtist = effectiveArtist,
                queryDurationMs = durationMs,
                candidate = picked,
            )
            if (normalizedAlbum.isNotBlank() && !candidate.album.isNullOrBlank()) {
                val candAlbum = SongMetadataCoreMatcher.normalize(candidate.album)
                if (candAlbum == normalizedAlbum) {
                    totalScore += 0.20
                } else if (candAlbum.contains(normalizedAlbum) || normalizedAlbum.contains(candAlbum)) {
                    totalScore += 0.10
                }
            }
            if (durationMs > 0L && candidate.durationMs > 0L && abs(durationMs - candidate.durationMs) > 15_000L) {
                totalScore -= 0.15
            }
            candidate.id to totalScore
        }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(maxCandidates)
    }

    /**
     * Yerel ses dosyası üstbilgisi veya yorum metninden 22 karakterlik Spotify parça
     * kimliğini ayıklar.
     */
    fun extractSpotifyTrackId(text: String?): String? {
        if (text.isNullOrBlank()) return null
        return SPOTIFY_TRACK_REGEX.find(text)?.groupValues?.getOrNull(1)
    }

    /**
     * Yalnızca güvenilir HTTPS medya CDN adreslerine izin verir. Kullanıcı adı/şifre
     * içeren veya farklı portlu URL'leri reddeder.
     */
    fun isTrustedRemoteCanvasUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val parsed = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        if (!parsed.scheme.equals("https", ignoreCase = true)) return false
        if (!parsed.userInfo.isNullOrEmpty()) return false
        if (parsed.port != -1 && parsed.port != 443) return false
        val host = parsed.host?.lowercase(Locale.ROOT) ?: return false
        return TRUSTED_CANVAS_DOMAINS.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    /**
     * Apple Music web oynatıcısının JS paketinden geçerli `AMPWebPlay` JWT belirtecini ayıklar.
     *
     * @return `(token, expiresAtSeconds)` çifti veya geçerli belirteç yoksa `null`.
     */
    fun extractAmpTokenFromJs(
        js: String,
        nowSeconds: Long,
        base64UrlDecode: (String) -> ByteArray? = { encoded ->
            runCatching { Base64.getUrlDecoder().decode(encoded) }.getOrNull()
        },
    ): Pair<String, Long>? {
        var bestToken: String? = null
        var bestExp = 0L

        for (match in JWT_REGEX.findAll(js)) {
            val token = match.value
            val parts = token.split('.')
            if (parts.size != 3) continue
            val payloadBytes = base64UrlDecode(parts[1]) ?: continue
            val payload = payloadBytes.toString(Charsets.UTF_8)
            if (!AMP_ISS_REGEX.containsMatchIn(payload)) continue
            val exp = AMP_EXP_REGEX.find(payload)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: continue
            if (exp <= nowSeconds + 300L) continue
            if (exp > bestExp) {
                bestExp = exp
                bestToken = token
            }
        }
        return bestToken?.let { it to bestExp }
    }

    /**
     * iTunes arama adaylarını BeatBox eşleştirme motoru ve sürüm korumalarıyla sıralar,
     * en iyi albüm kimliklerini (`collectionId`) en fazla [maxCandidates] adet döndürür.
     */
    fun rankAppleMusicCollections(
        rawTitle: String,
        rawArtist: String?,
        rawAlbum: String?,
        durationMs: Long,
        candidates: List<CanvasTrackCandidate>,
        maxCandidates: Int = 5,
    ): List<Long> {
        if (candidates.isEmpty() || maxCandidates <= 0) return emptyList()
        val (cleanTitle, cleanArtist) = SongMetadataCoreMatcher.cleanQueryPair(rawTitle, rawArtist)
        val effectiveTitle = cleanTitle.ifBlank { rawTitle }
        val effectiveArtist = cleanArtist ?: rawArtist
        val queryVersions = versionTokens(effectiveTitle)
        val normalizedQueryAlbum = rawAlbum?.let(SongMetadataCoreMatcher::normalize).orEmpty()

        val scored = candidates.mapNotNull { candidate ->
            if (candidate.collectionId <= 0L) return@mapNotNull null
            val candidateVersions = versionTokens(candidate.title)
            if (queryVersions != candidateVersions) return@mapNotNull null

            val metadataCandidate = SongMetadataCandidate(
                title = candidate.title,
                artist = candidate.artist,
                durationSeconds = (candidate.durationMs / 1000L).toInt(),
                album = candidate.album,
            )
            // Temel başlık / sanatçı / süre uyumunu koru.
            val picked = SongMetadataCoreMatcher.pickBest(
                queryTitle = effectiveTitle,
                queryArtist = effectiveArtist,
                queryDurationMs = durationMs,
                candidates = listOf(metadataCandidate),
            ) ?: return@mapNotNull null

            var totalScore = SongMetadataCoreMatcher.score(
                queryTitle = effectiveTitle,
                queryArtist = effectiveArtist,
                queryDurationMs = durationMs,
                candidate = picked,
            )
            if (normalizedQueryAlbum.isNotBlank() && !candidate.album.isNullOrBlank()) {
                val candAlbum = SongMetadataCoreMatcher.normalize(candidate.album)
                if (candAlbum == normalizedQueryAlbum) {
                    totalScore += 0.25
                } else if (candAlbum.contains(normalizedQueryAlbum) || normalizedQueryAlbum.contains(candAlbum)) {
                    totalScore += 0.12
                }
            }
            if (durationMs > 0L && candidate.durationMs > 0L && abs(durationMs - candidate.durationMs) > 15_000L) {
                totalScore -= 0.15
            }
            candidate.collectionId to totalScore
        }

        return scored
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(maxCandidates)
    }

    /**
     * HLS ana oynatma listesi (`.m3u8`) içinden mobil donanım çözücülerle uyumlu,
     * en dengeli çözünürlükteki alt akış URL'sini seçer.
     */
    fun selectBestHlsVariant(
        masterUrl: String,
        playlistBody: String,
        maxShortEdgePx: Int = 720,
    ): String? {
        if (!isTrustedRemoteCanvasUrl(masterUrl)) return null
        val masterUri = runCatching { URI(masterUrl) }.getOrNull() ?: return null
        val lines = playlistBody.lineSequence().map { it.trim() }.toList()

        data class VariantScore(
            val url: String,
            val pixels: Long,
            val shortEdge: Int,
            val bandwidth: Long,
            val isAvc: Boolean,
        )

        val variants = mutableListOf<VariantScore>()
        var currentInf: String? = null

        for (line in lines) {
            if (line.startsWith("#EXT-X-STREAM-INF:")) {
                currentInf = line
                continue
            }
            if (line.isBlank() || line.startsWith("#")) continue
            val inf = currentInf
            currentInf = null
            if (inf == null) continue

            val resolved = resolveVariantUrl(masterUri, line) ?: continue
            if (!isTrustedRemoteCanvasUrl(resolved)) continue

            val resMatch = RESOLUTION_REGEX.find(inf)
            val width = resMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val height = resMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            val pixels = width.toLong() * height.toLong()
            val shortEdge = minOf(width, height)
            val bandwidth = BANDWIDTH_REGEX.find(inf)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
            val codecs = CODECS_REGEX.find(inf)?.groupValues?.getOrNull(1).orEmpty().lowercase(Locale.ROOT)
            val isAvc = codecs.contains("avc1") || codecs.isBlank()

            variants += VariantScore(
                url = resolved,
                pixels = pixels,
                shortEdge = shortEdge,
                bandwidth = bandwidth,
                isAvc = isAvc,
            )
        }

        if (variants.isEmpty()) return null

        val withinCap = variants.filter { it.shortEdge in 1..maxShortEdgePx }
        val pool = withinCap.ifEmpty { variants }
        val best = if (withinCap.isNotEmpty()) {
            pool.maxWithOrNull(
                compareBy<VariantScore> { it.isAvc }
                    .thenBy { it.pixels }
                    .thenBy { it.bandwidth },
            )
        } else {
            pool.minWithOrNull(
                compareBy<VariantScore> { !it.isAvc }
                    .thenBy { if (it.pixels > 0L) it.pixels else Long.MAX_VALUE }
                    .thenBy { it.bandwidth },
            )
        }
        return best?.url
    }

    private fun resolveVariantUrl(masterUri: URI, relativeOrAbsolute: String): String? =
        runCatching {
            val candidate = if (relativeOrAbsolute.startsWith("https://", ignoreCase = true)) {
                relativeOrAbsolute
            } else {
                masterUri.resolve(relativeOrAbsolute).toString()
            }
            candidate
        }.getOrNull()

    private fun versionTokens(title: String): Set<String> =
        Normalizer.normalize(title.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .split(Regex("[^a-z0-9]+"))
            .filter { it in VERSION_GUARD_WORDS }
            .toSet()
}

package com.blackstack.beatbox.metadata

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Çevrim içi arama sonucundan yerel şarkıya en uygun eşleşmeyi temsil eder.
 * Android ve masaüstü aynı modeli kullanır.
 */
data class SongMetadataCandidate(
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val artworkUrl: String? = null,
    val source: String = "",
    /** Adayın albüm adı; bilinmiyorsa null. */
    val album: String? = null,
    val year: String? = null,
    val genre: String? = null,
    val trackNumber: String? = null,
    val albumArtist: String? = null,
    val isrc: String? = null,
)

/**
 * Dosya adı / başlık temizliği ve güvenli şarkı eşleştirme kuralları.
 *
 * Saf Kotlin'dir; Android ve ağ bağımlılığı yoktur.
 */
object SongMetadataCoreMatcher {

    private val BITRATE_OR_FORMAT_TAG = Regex(
        """(?i)[\(\[\{]\s*(\d{2,4}\s*k(bps)?|flac|mp3|m4a|wav|aac|320|256|192|128|lossless|remaster(ed)?(\s+\d{4})?)\s*[\)\]\}]"""
    )
    private val FILE_EXTENSION = Regex("""(?i)\.(mp3|flac|m4a|aac|ogg|opus|wav|wma|aiff)$""")
    private val UNDERSCORES = Regex("""_+""")
    private val WHITESPACE = Regex("""\s+""")

    private val unknownArtists = setOf(
        "", "unknown", "unknown artist", "<unknown>", "<unknown artist>",
        "bilinmeyen", "bilinmeyen sanatçı", "<bilinmeyen sanatçı>", "artiste inconnu",
        "unbekannter künstler", "artista desconocido", "artista sconosciuto",
        "неизвестный исполнитель", "不明なアーティスト", "未知艺术家",
        "فنان غير معروف", "알 수 없는 아티스트",
        "various", "various artists", "netd muzik", "netd müzik", "youtube",
        "none", "null", "-", "artist",
    )

    private val genericFolderAlbums = setOf(
        "download", "downloads", "music", "mp3", "audio", "whatsapp audio",
        "telegram audio", "snaptube audio", "snaptube", "muzik", "müzik",
        "muzikler", "müzikler", "songs", "media", "unknown album",
        "bilinmeyen albüm", "bilinmeyen album", "0", "records", "recordings",
        "internal storage", "sd card", "sdcard", "sound", "sounds",
    )

    private val stopwords = setOf("ve", "the", "and", "with", "ile", "feat", "ft", "featuring")
    private val versionWords = setOf(
        "live", "remix", "acoustic", "version", "session", "edit",
        "instrumental", "karaoke", "demo", "radio", "extended",
    )

    fun isUnknownArtist(artist: String?): Boolean {
        if (artist == null) return true
        return unknownArtists.contains(artist.trim().lowercase(Locale.ROOT))
    }

    /**
     * Albüm adı boş, bilinmeyen veya Android `MediaStore`'un klasör adından
     * türettiği genel bir ad (`Download`, `Music`, `SnapTube Audio`, vb.) ise true döner.
     */
    fun isMissingAlbum(album: String?, folderName: String? = null): Boolean {
        if (isUnknownArtist(album)) return true
        val norm = album.orEmpty().trim().lowercase(Locale.ROOT).replace(WHITESPACE, " ")
        if (norm in genericFolderAlbums) return true
        val folderNorm = folderName?.trim()?.lowercase(Locale.ROOT)?.replace(WHITESPACE, " ")
        return !folderNorm.isNullOrBlank() && norm == folderNorm
    }

    /**
     * Başlıkta `(Official Video)`, `[320kbps]`, `.mp3`, `_`, parça numarası öneki
     * veya sanatçı eksikken gömülü `"Sanatçı - Başlık"` biçimi varsa true döner.
     */
    fun needsTitleCleanup(rawTitle: String, rawArtist: String? = null): Boolean {
        val trimmed = rawTitle.trim()
        if (trimmed.isEmpty()) return false
        val cleaned = cleanQueryPair(trimmed, rawArtist).first
        return cleaned.isNotBlank() && cleaned != trimmed
    }

    /**
     * Arama sorgusu üretmeden önce dosya adı / ham başlık içindeki çöp ekleri
     * (`(Official Video)`, `[320kbps]`, `_`, uzantı, `01 - `) temizler ve
     * sanatçı bilinmiyorsa `"Sanatçı - Başlık"` yapısını ayırır.
     */
    fun cleanQueryPair(rawTitle: String, rawArtist: String?): Pair<String, String?> {
        var title = FILE_EXTENSION.replace(rawTitle.trim(), "")
            .replace(UNDERSCORES, " ")
            .replace(WHITESPACE, " ")
            .trim()
        title = BITRATE_OR_FORMAT_TAG.replace(title, " ")
        title = cleanDisplayTitle(title)

        var artist = rawArtist?.trim()?.takeIf { !isUnknownArtist(it) }
        if (artist == null) {
            parseFilenameMetadata(title)?.let { parsed ->
                if (!parsed.artist.isNullOrBlank()) {
                    artist = parsed.artist
                    title = cleanDisplayTitle(parsed.title)
                } else {
                    title = cleanDisplayTitle(parsed.title)
                }
            }
        }
        return title.trim() to artist?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Deezer / iTunes araması için temiz sorgu dizgesi üretir. */
    fun buildCleanQuery(rawTitle: String, rawArtist: String?): String {
        val (cleanTitle, cleanArtist) = cleanQueryPair(rawTitle, rawArtist)
        if (cleanTitle.isBlank()) return cleanArtist.orEmpty()
        if (cleanArtist.isNullOrBlank()) return cleanTitle
        return if (cleanTitle.lowercase(Locale.ROOT).contains(cleanArtist.lowercase(Locale.ROOT))) {
            cleanTitle
        } else {
            "$cleanArtist $cleanTitle"
        }
    }

    fun normalize(text: String): String {
        var value = text.lowercase(Locale.ROOT)
        value = value
            .replace('ı', 'i')
            .replace('ş', 's')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace('â', 'a')
            .replace('î', 'i')
            .replace('û', 'u')
        value = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        value = value
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^]]*]"), " ")
            .replace(Regex("\\b(feat|ft|featuring)\\b.*$"), " ")
            .replace(Regex("^\\d{1,3}[\\s._-]+"), " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(WHITESPACE, " ")
        return value
    }

    private fun tokens(normalized: String): Set<String> =
        normalized.split(' ').filter { it.isNotBlank() }.toSet()

    private fun compact(normalized: String): String = normalized.replace(" ", "")

    private fun jaccard(first: Set<String>, second: Set<String>): Double {
        if (first.isEmpty() || second.isEmpty()) return 0.0
        val intersection = first.intersect(second).size
        val union = first.union(second).size
        return if (union == 0) 0.0 else intersection.toDouble() / union
    }

    private fun titleSimilarity(
        queryTitle: String,
        candidateTitle: String,
        candidateArtist: String,
    ): Double {
        val query = normalize(queryTitle)
        val candidate = normalize(candidateTitle)
        if (query.isBlank() || candidate.isBlank()) return 0.0
        if (query == candidate) return 1.0

        val queryTokens = tokens(query)
        val candidateTokens = tokens(candidate)
        if (queryTokens.isEmpty() || candidateTokens.isEmpty()) return 0.0

        val artistTokens = tokens(normalize(candidateArtist))
        val artistCompact = compact(normalize(candidateArtist))

        if (candidateTokens.all { it in queryTokens }) {
            val remainderTokens = queryTokens - candidateTokens - artistTokens - stopwords
            val remainderCompact = compact(query).replaceFirst(compact(candidate), "")
            val afterArtist = if (artistCompact.isNotBlank()) {
                remainderCompact.replaceFirst(artistCompact, "")
            } else {
                remainderCompact
            }
            val explained = remainderTokens.isEmpty() || afterArtist.isBlank()
            return if (candidateTokens.size >= 2 || explained) 1.0 else jaccard(queryTokens, candidateTokens)
        }

        if (queryTokens.all { it in candidateTokens }) {
            if (queryTokens.size >= 2) return 1.0
            val extra = tokens(compact(candidate).replaceFirst(compact(query), ""))
            return if (extra.all { it in versionWords }) 1.0 else jaccard(queryTokens, candidateTokens)
        }

        return jaccard(queryTokens, candidateTokens)
    }

    private fun artistSimilarity(
        queryArtist: String?,
        queryTitle: String,
        candidateArtist: String,
    ): Double {
        val candidate = normalize(candidateArtist)
        if (candidate.isBlank()) return 0.35

        if (!isUnknownArtist(queryArtist)) {
            val query = normalize(queryArtist.orEmpty())
            if (query == candidate) return 1.0
            val queryTokens = tokens(query)
            val candidateTokens = tokens(candidate)
            if (queryTokens.isEmpty() || candidateTokens.isEmpty()) return 0.0
            if (candidateTokens.all { it in queryTokens } || queryTokens.all { it in candidateTokens }) {
                return 1.0
            }
            val intersection = queryTokens.intersect(candidateTokens).size
            val union = queryTokens.union(candidateTokens).size
            return if (union == 0) 0.0 else intersection.toDouble() / union
        }

        val title = normalize(queryTitle)
        val titleTokens = tokens(title)
        val candidateTokens = tokens(candidate)
        if (candidateTokens.isNotEmpty() && candidateTokens.all { it in titleTokens }) {
            return 1.0
        }
        val compactCandidate = compact(candidate)
        if (compactCandidate.isNotBlank() && compact(title).contains(compactCandidate)) {
            return 1.0
        }
        return 0.35
    }

    private fun durationSimilarity(queryDurationMs: Long, candidateSeconds: Int): Double {
        if (queryDurationMs <= 0 || candidateSeconds <= 0) return 0.5
        val difference = abs(queryDurationMs / 1000.0 - candidateSeconds)
        return when {
            difference <= 3.0 -> 1.0
            difference >= 45.0 -> 0.0
            else -> 1.0 - (difference - 3.0) / 42.0
        }
    }

    fun score(
        queryTitle: String,
        queryArtist: String?,
        queryDurationMs: Long,
        candidate: SongMetadataCandidate,
    ): Double {
        val title = titleSimilarity(queryTitle, candidate.title, candidate.artist)
        val artist = artistSimilarity(queryArtist, queryTitle, candidate.artist)
        val duration = durationSimilarity(queryDurationMs, candidate.durationSeconds)
        return 0.50 * title + 0.35 * artist + 0.15 * duration
    }

    fun pickBest(
        queryTitle: String,
        queryArtist: String?,
        queryDurationMs: Long,
        candidates: List<SongMetadataCandidate>,
    ): SongMetadataCandidate? {
        if (candidates.isEmpty()) return null
        val (cleanTitle, cleanArtist) = cleanQueryPair(queryTitle, queryArtist)
        val effectiveTitle = cleanTitle.ifBlank { queryTitle }
        val effectiveArtist = cleanArtist ?: queryArtist

        val best = candidates.maxByOrNull {
            score(effectiveTitle, effectiveArtist, queryDurationMs, it)
        } ?: return null

        val title = titleSimilarity(effectiveTitle, best.title, best.artist)
        val artist = artistSimilarity(effectiveArtist, effectiveTitle, best.artist)
        val duration = durationSimilarity(queryDurationMs, best.durationSeconds)

        val accepted = when {
            title >= 0.95 && artist >= 0.80 -> true
            title >= 0.95 && artist >= 0.30 && duration >= 0.65 -> true
            title >= 0.75 && artist >= 0.80 && duration >= 0.55 -> true
            else -> false
        }
        return if (accepted) best else null
    }
}

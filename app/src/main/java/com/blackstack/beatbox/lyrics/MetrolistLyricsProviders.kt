/*
 * BeatBox (Neuro)
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 */
package com.blackstack.beatbox.lyrics

import android.util.Log
import com.blackstack.beatbox.metadata.stripParentheticals
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.Base64
import java.util.Locale
import kotlin.math.abs

/*
 * Every Gson DTO field below carries @SerializedName so R8 minification in
 * release APKs never breaks JSON deserialization.
 */

// ---------------------------------------------------------------------------
// 1. BetterLyrics API (https://lyrics-api.boidu.dev/) - TTML word-synced
// ---------------------------------------------------------------------------

data class BetterLyricsResponse(
    @SerializedName("ttml") val ttml: String? = null,
)

interface BetterLyricsApi {
    @GET("getLyrics")
    suspend fun getLyrics(
        @Query("s") title: String,
        @Query("a") artist: String,
        @Query("d") durationSec: Long? = null,
        @Query("al") album: String? = null,
    ): BetterLyricsResponse
}

// ---------------------------------------------------------------------------
// 2. KuGou API (https://lyrics.kugou.com/) - Line-synced LRC (great Asian/pop)
// ---------------------------------------------------------------------------

data class KuGouSearchResponse(
    @SerializedName("candidates") val candidates: List<KuGouCandidate>? = null,
)

data class KuGouCandidate(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("accesskey") val accesskey: String? = null,
    @SerializedName("duration") val duration: Long? = null,
    @SerializedName("song") val song: String? = null,
    @SerializedName("singer") val singer: String? = null,
)

data class KuGouDownloadResponse(
    @SerializedName("content") val content: String? = null,
)

interface KuGouApi {
    @GET("search")
    suspend fun search(
        @Query("ver") ver: Int = 1,
        @Query("man") man: String = "yes",
        @Query("client") client: String = "pc",
        @Query("keyword") keyword: String,
        @Query("duration") durationMs: Long? = null,
    ): KuGouSearchResponse

    @GET("download")
    suspend fun download(
        @Query("fmt") fmt: String = "lrc",
        @Query("charset") charset: String = "utf8",
        @Query("client") client: String = "pc",
        @Query("ver") ver: Int = 1,
        @Query("id") id: Long,
        @Query("accesskey") accessKey: String,
    ): KuGouDownloadResponse
}

// ---------------------------------------------------------------------------
// 3. Paxsenix (Apple Music TTML/ELRC word-synced lyrics via Paxsenix)
// ---------------------------------------------------------------------------

data class PaxsenixLyricsResponse(
    @SerializedName("type") val type: String? = null,
    @SerializedName("content") val content: List<PaxsenixLyricsContent>? = null,
    @SerializedName("elrc") val elrc: String? = null,
    @SerializedName("elrcMultiPerson") val elrcMultiPerson: String? = null,
    @SerializedName("ttmlContent") val ttmlContent: String? = null,
    @SerializedName("plain") val plain: String? = null,
)

data class PaxsenixLyricsContent(
    @SerializedName("timestamp") val timestamp: Long = 0L,
    @SerializedName("endtime") val endtime: Long = 0L,
    @SerializedName("duration") val duration: Long = 0L,
    @SerializedName("structure") val structure: String? = null,
    @SerializedName("text") val text: List<PaxsenixLyricText>? = null,
    @SerializedName("background") val background: Boolean = false,
    @SerializedName("backgroundText") val backgroundText: List<PaxsenixLyricText>? = null,
    @SerializedName("oppositeTurn") val oppositeTurn: Boolean = false,
)

data class PaxsenixLyricText(
    @SerializedName("text") val text: String? = null,
    @SerializedName("timestamp") val timestamp: Long = 0L,
    @SerializedName("endtime") val endtime: Long = 0L,
    @SerializedName("duration") val duration: Long = 0L,
    @SerializedName("part") val part: Boolean = false,
)

private data class AppleMusicSearchResponse(
    @SerializedName("results") val results: AppleMusicResults? = null,
    @SerializedName("resources") val resources: AppleMusicResources? = null,
)

private data class AppleMusicResults(
    @SerializedName("songs") val songs: AppleMusicSongsResult? = null,
)

private data class AppleMusicSongsResult(
    @SerializedName("data") val data: List<AppleMusicSongData>? = null,
)

private data class AppleMusicSongData(
    @SerializedName("id") val id: String? = null,
)

private data class AppleMusicResources(
    @SerializedName("songs") val songs: Map<String, AppleMusicSongDetail>? = null,
)

private data class AppleMusicSongDetail(
    @SerializedName("attributes") val attributes: AppleMusicSongAttributes? = null,
)

private data class AppleMusicSongAttributes(
    @SerializedName("name") val name: String? = null,
    @SerializedName("artistName") val artistName: String? = null,
    @SerializedName("albumName") val albumName: String? = null,
    @SerializedName("durationInMillis") val durationInMillis: Long? = null,
)

internal object MetrolistLyricsHelpers {
    private val CREDIT_LINE_REGEX = Regex(
        """^(?:作词|作曲|词|曲|编曲|制作人|词曲|填词|混音|录音|监制|Lyrics|Composer|Composed by|Written by|Arranger|Producer)\s*[:：]""",
        RegexOption.IGNORE_CASE,
    )
    private val TIMESTAMP_REGEX = Regex("""\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]""")
    private val ELRC_LINE_REGEX = Regex("""^\[(\d{1,3}:\d{2}[.:]\d{2,3})](?:(v\d+):\s*)?(.*)$""")
    private val ELRC_BG_REGEX = Regex("""^\[bg:\s*(.*)]$""")
    private val WORD_TS_REGEX = Regex("""<(\d{1,3}:\d{2}[.:]\d{2,3})>""")
    private val PACKED_WORD_REGEX = Regex("""<([^:|<>]+):([0-9.]+):([0-9.]+)>""")
    private val APPLE_INDEX_JS_REGEX = Regex("""/assets/index~[^/"']+\.js""")
    private val APPLE_JWT_REGEX = Regex("""eyJ[A-Za-z0-9\-_=]+\.[A-Za-z0-9\-_=]+\.[A-Za-z0-9\-_=]+""")

    private const val KUGOU_DURATION_TOLERANCE_SEC = 8.0
    private const val APPLE_MUSIC_API_BASE = "https://amp-api.music.apple.com/v1/catalog/us/search"
    private const val APPLE_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:95.0) Gecko/20100101 Firefox/95.0"

    private val gson = Gson()
    private val tokenMutex = Mutex()
    @Volatile private var cachedAppleToken: String? = null

    /** Fetches synced TTML lyrics from BetterLyrics (tries with album first, then without). */
    suspend fun fetchBetterLyrics(
        api: BetterLyricsApi,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
        preferredLang: String? = null,
    ): SyncedLyrics? {
        if (title.isBlank()) return null
        val durationSec = (durationMs / 1000L).takeIf { it > 0L }
        val cleanAlbum = album?.trim()?.takeIf { it.isNotEmpty() }

        val first = try {
            api.getLyrics(title = title, artist = artist, durationSec = durationSec, album = cleanAlbum)
        } catch (e: Exception) {
            LyricsProviderSupport.rethrowIfCancelled(e)
            null
        }
        first?.ttml?.takeIf { it.isNotBlank() }?.let { ttml ->
            TTMLParser.parseToSyncedLyrics(ttml, source = "BetterLyrics", title = title, artist = artist, preferredLang = preferredLang)
                ?.let { return it }
        }

        if (cleanAlbum != null) {
            val second = try {
                api.getLyrics(title = title, artist = artist, durationSec = durationSec, album = null)
            } catch (e: Exception) {
                LyricsProviderSupport.rethrowIfCancelled(e)
                null
            }
            second?.ttml?.takeIf { it.isNotBlank() }?.let { ttml ->
                TTMLParser.parseToSyncedLyrics(ttml, source = "BetterLyrics", title = title, artist = artist, preferredLang = preferredLang)
                    ?.let { return it }
            }
        }
        return null
    }

    /** Filters KuGou credit lines and keeps timestamped rows. */
    fun cleanKuGouLrc(rawLrc: String): String =
        rawLrc.lineSequence()
            .filter { it.contains(TIMESTAMP_REGEX) }
            .filterNot { line ->
                val stripped = line.replace(TIMESTAMP_REGEX, "").trim()
                CREDIT_LINE_REGEX.containsMatchIn(stripped)
            }
            .joinToString("\n")

    /** Searches and downloads synced LRC lyrics from KuGou. */
    suspend fun fetchKuGouLyrics(
        api: KuGouApi,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
    ): SyncedLyrics? {
        if (title.isBlank()) return null
        val keyword = buildString {
            append(stripParentheticals(title).trim())
            val cleanArt = stripParentheticals(artist).trim()
            if (cleanArt.isNotEmpty()) append(" - ").append(cleanArt)
            val cleanAl = album?.trim().orEmpty()
            if (cleanAl.isNotEmpty()) append(' ').append(cleanAl)
        }.trim()
        if (keyword.isEmpty()) return null

        val targetSec = (durationMs / 1000L).toInt()
        val searchResp = try {
            api.search(keyword = keyword, durationMs = durationMs.takeIf { it > 0L })
        } catch (e: Exception) {
            LyricsProviderSupport.rethrowIfCancelled(e)
            return null
        }

        val candidates = searchResp.candidates.orEmpty()
            .filter { it.id != null && !it.accesskey.isNullOrBlank() && it.duration != null }
        if (candidates.isEmpty()) return null

        val chosen = if (targetSec > 0) {
            candidates.minByOrNull { c ->
                val d = c.duration ?: 0L
                val secDiff = abs(d - targetSec).toDouble()
                val msDiff = abs(d - targetSec * 1000L) / 1000.0
                minOf(secDiff, msDiff)
            }?.takeIf { c ->
                val d = c.duration ?: 0L
                minOf(abs(d - targetSec).toDouble(), abs(d - targetSec * 1000L) / 1000.0) <= KUGOU_DURATION_TOLERANCE_SEC
            }
        } else {
            candidates.firstOrNull()
        } ?: return null

        val dlResp = try {
            api.download(id = chosen.id!!, accessKey = chosen.accesskey!!)
        } catch (e: Exception) {
            LyricsProviderSupport.rethrowIfCancelled(e)
            return null
        }
        val b64 = dlResp.content?.takeIf { it.isNotBlank() } ?: return null
        val decoded = runCatching {
            String(Base64.getMimeDecoder().decode(b64), Charsets.UTF_8)
        }.getOrNull() ?: return null

        val cleaned = cleanKuGouLrc(decoded)
        if (cleaned.isBlank()) return null
        return LRCParser.parse(cleaned).getOrNull()?.let { parsed ->
            parsed.copy(
                metadata = parsed.metadata.copy(
                    title = parsed.metadata.title ?: title,
                    artist = parsed.metadata.artist ?: artist,
                    source = "KuGou",
                ),
            )
        }
    }

    private fun getAppleToken(client: OkHttpClient): String? {
        cachedAppleToken?.let { return it }
        return try {
            val mainReq = Request.Builder()
                .url("https://beta.music.apple.com")
                .header("User-Agent", APPLE_USER_AGENT)
                .build()
            val mainHtml = client.newCall(mainReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            } ?: return null
            val indexJs = APPLE_INDEX_JS_REGEX.find(mainHtml)?.value ?: return null
            val jsReq = Request.Builder()
                .url("https://beta.music.apple.com$indexJs")
                .header("User-Agent", APPLE_USER_AGENT)
                .build()
            val js = client.newCall(jsReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                val src = body.source()
                src.request(8L * 1024L * 1024L)
                body.string()
            }
            val token = APPLE_JWT_REGEX.find(js)?.value ?: return null
            cachedAppleToken = token
            token
        } catch (e: Exception) {
            Log.d("Paxsenix", "Apple token fetch failed: ${e.message}")
            null
        }
    }

    private data class AppleCandidate(
        val id: String,
        val name: String,
        val artist: String,
        val album: String?,
        val durationMs: Long?,
    )

    private fun searchAppleMusic(
        client: OkHttpClient,
        token: String,
        query: String,
    ): Pair<Int, List<AppleCandidate>> {
        val url = APPLE_MUSIC_API_BASE.toHttpUrl().newBuilder()
            .addQueryParameter("term", query)
            .addQueryParameter("types", "songs")
            .addQueryParameter("limit", "15")
            .addQueryParameter("platform", "web")
            .addQueryParameter("format[resources]", "map")
            .build()
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Origin", "https://music.apple.com")
            .header("Referer", "https://music.apple.com/")
            .header("User-Agent", APPLE_USER_AGENT)
            .header("Accept", "application/json")
            .header("x-apple-renewal", "true")
            .build()
        return client.newCall(req).execute().use { resp ->
            val code = resp.code
            if (!resp.isSuccessful) return code to emptyList()
            val body = resp.body?.string().orEmpty()
            val parsed = runCatching { gson.fromJson(body, AppleMusicSearchResponse::class.java) }.getOrNull()
                ?: return code to emptyList()
            val songsMap = parsed.resources?.songs.orEmpty()
            val list = parsed.results?.songs?.data.orEmpty().mapNotNull { data ->
                val id = data.id ?: return@mapNotNull null
                val attr = songsMap[id]?.attributes ?: return@mapNotNull null
                AppleCandidate(
                    id = id,
                    name = attr.name.orEmpty(),
                    artist = attr.artistName.orEmpty(),
                    album = attr.albumName,
                    durationMs = attr.durationInMillis,
                )
            }
            code to list
        }
    }

    private fun scoreAppleCandidate(
        candidate: AppleCandidate,
        title: String,
        artist: String,
        durationMs: Long,
        album: String?,
    ): Double {
        val targetTitle = LyricsProviderSupport.normalizeMatchText(LyricsProviderSupport.stripFeatAndDecorators(title))
        val candTitle = LyricsProviderSupport.normalizeMatchText(LyricsProviderSupport.stripFeatAndDecorators(candidate.name))
        val titleSim = similarity(targetTitle, candTitle)
        var score = when {
            candTitle.isNotEmpty() && candTitle == targetTitle -> 90.0
            targetTitle.isNotEmpty() && (candTitle.contains(targetTitle) || targetTitle.contains(candTitle)) -> 60.0 + titleSim * 20.0
            titleSim >= 0.75 -> titleSim * 70.0
            else -> titleSim * 30.0
        }

        if (durationMs > 0L && candidate.durationMs != null && candidate.durationMs > 0L) {
            val delta = abs(candidate.durationMs - durationMs)
            score += when {
                delta <= 2_000L -> 30.0
                delta <= 5_000L -> 20.0
                delta <= 10_000L -> 5.0
                else -> -30.0
            }
        }

        val targetArtist = LyricsProviderSupport.normalizeMatchText(artist)
        val candArtist = LyricsProviderSupport.normalizeMatchText(candidate.artist)
        if (targetArtist.isNotEmpty() && candArtist.isNotEmpty()) {
            score += when {
                targetArtist == candArtist -> 60.0
                candArtist.contains(targetArtist) || targetArtist.contains(candArtist) -> 45.0
                else -> -35.0
            }
        }

        val targetAlbum = LyricsProviderSupport.normalizeMatchText(album)
        val candAlbum = LyricsProviderSupport.normalizeMatchText(candidate.album)
        if (targetAlbum.isNotEmpty() && candAlbum.isNotEmpty() && similarity(targetAlbum, candAlbum) >= 0.8) {
            score += 15.0
        }
        return score
    }

    /** Fetches word-synced Apple Music lyrics via Paxsenix. */
    suspend fun fetchPaxsenixLyrics(
        client: OkHttpClient,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
        preferredLang: String? = null,
    ): SyncedLyrics? {
        if (title.isBlank()) return null
        val cleanT = stripParentheticals(title).trim()
        val cleanA = stripParentheticals(artist).trim()
        val query = if (cleanA.isNotEmpty()) "$cleanT $cleanA" else cleanT

        val token = tokenMutex.withLock { getAppleToken(client) } ?: return null
        var (status, candidates) = searchAppleMusic(client, token, query)
        if (status == 401) {
            val refreshed = tokenMutex.withLock {
                cachedAppleToken = null
                getAppleToken(client)
            } ?: return null
            val retry = searchAppleMusic(client, refreshed, query)
            candidates = retry.second
        }
        if (candidates.isEmpty()) return null

        val ranked = candidates
            .map { it to scoreAppleCandidate(it, cleanT, cleanA, durationMs, album) }
            .filter { it.second >= 40.0 }
            .sortedByDescending { it.second }
            .take(4)

        var bestLyrics: SyncedLyrics? = null
        var bestKind = LyricsTimingKind.UNSYNCED

        for ((cand, _) in ranked) {
            val lyricsUrl = "https://lyrics.paxsenix.org/apple-music/lyrics".toHttpUrl().newBuilder()
                .addQueryParameter("id", cand.id)
                .build()
            val req = Request.Builder()
                .url(lyricsUrl)
                .header("User-Agent", "Metrolist")
                .build()
            val body = runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.string()
                }
            }.getOrNull() ?: continue

            val parsed = parsePaxsenixJson(body, title, artist, preferredLang) ?: continue
            val kind = parsed.timingKind()
            if (bestLyrics == null || kind > bestKind) {
                bestLyrics = parsed
                bestKind = kind
            }
            if (bestKind == LyricsTimingKind.WORD_SYNCED) break
        }
        return bestLyrics
    }

    /** Parses Paxsenix JSON payload into rich [SyncedLyrics]. Exposed for unit testing. */
    fun parsePaxsenixJson(
        jsonText: String,
        title: String,
        artist: String,
        preferredLang: String? = null,
    ): SyncedLyrics? {
        val resp = runCatching { gson.fromJson(jsonText, PaxsenixLyricsResponse::class.java) }.getOrNull() ?: return null

        resp.ttmlContent?.takeIf { it.isNotBlank() }?.let { ttml ->
            TTMLParser.parseToSyncedLyrics(ttml, source = "Paxsenix", title = title, artist = artist, preferredLang = preferredLang)
                ?.let { return it }
        }

        resp.elrcMultiPerson?.takeIf { it.isNotBlank() }?.let { elrc ->
            parseEnhancedLrc(elrc, title, artist, "Paxsenix")?.let { return it }
        }

        resp.elrc?.takeIf { it.isNotBlank() }?.let { elrc ->
            LRCParser.parse(elrc).getOrNull()?.let {
                return it.copy(metadata = it.metadata.copy(title = title, artist = artist, source = "Paxsenix"))
            }
        }

        val content = resp.content.orEmpty()
        if (content.isNotEmpty()) {
            parsePaxsenixContent(content, title, artist)?.let { return it }
        }

        resp.plain?.takeIf { it.isNotBlank() }?.let { plain ->
            val lines = plain.lines().map { it.trim() }.filter { it.isNotEmpty() }
                .mapIndexed { idx, txt -> SyncedLyricsLine(idx * 3000L, txt) }
            if (lines.isNotEmpty()) {
                return SyncedLyrics(lines, LyricsMetadata(title = title, artist = artist, source = "Paxsenix"))
            }
        }
        return null
    }

    private fun parsePaxsenixContent(
        content: List<PaxsenixLyricsContent>,
        title: String,
        artist: String,
    ): SyncedLyrics? {
        val lines = mutableListOf<SyncedLyricsLine>()
        val agents = mutableMapOf<String, String>()

        content.forEach { item ->
            val mainWords = item.text.orEmpty().mapNotNull { w ->
                val txt = w.text ?: return@mapNotNull null
                if (txt.isEmpty()) return@mapNotNull null
                LyricsWord(
                    text = txt,
                    startMs = w.timestamp.coerceAtLeast(0L),
                    endMs = w.endtime.coerceAtLeast(w.timestamp.coerceAtLeast(0L)),
                    isBackground = item.background,
                )
            }
            val bgWords = item.backgroundText.orEmpty().mapNotNull { w ->
                val txt = w.text ?: return@mapNotNull null
                if (txt.isEmpty()) return@mapNotNull null
                LyricsWord(
                    text = txt,
                    startMs = w.timestamp.coerceAtLeast(0L),
                    endMs = w.endtime.coerceAtLeast(w.timestamp.coerceAtLeast(0L)),
                    isBackground = true,
                )
            }
            val text = mainWords.joinToString("") { it.text }.trim()
            if (text.isEmpty() && bgWords.isEmpty()) return@forEach

            val bgText = bgWords.joinToString("") { it.text }.trim().takeIf { it.isNotEmpty() }
            val endMs = item.endtime.takeIf { it > item.timestamp }
                ?: (item.timestamp + item.duration).takeIf { it > item.timestamp }
                ?: mainWords.maxOfOrNull { it.endMs }
            val agentId = if (item.oppositeTurn) "v2" else "v1"
            agents[agentId] = "person"

            lines += SyncedLyricsLine(
                timestampMs = item.timestamp.coerceAtLeast(0L),
                text = text,
                words = mainWords,
                endTimeMs = endMs,
                agent = agentId,
                isBackground = item.background,
                backgroundText = bgText,
                backgroundWords = bgWords,
                songPart = item.structure?.takeIf { it.isNotBlank() },
            )
        }
        if (lines.isEmpty()) return null
        val multiAgent = agents.size > 1
        return SyncedLyrics(
            lines = if (multiAgent) lines else lines.map { it.copy(agent = null) },
            metadata = LyricsMetadata(
                title = title,
                artist = artist,
                source = "Paxsenix",
                agents = if (multiAgent) agents else emptyMap(),
            ),
        )
    }

    private fun parseEnhancedLrc(
        elrc: String,
        title: String,
        artist: String,
        source: String,
    ): SyncedLyrics? {
        val rawLines = elrc.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (rawLines.isEmpty()) return null

        val result = mutableListOf<SyncedLyricsLine>()
        val agents = mutableMapOf<String, String>()
        var pendingMatch: MatchResult? = null
        var pendingBg: String? = null

        fun flush(nextStartMs: Long?) {
            val match = pendingMatch ?: return
            val startMs = parseTs(match.groupValues[1])
            val agent = match.groupValues[2].takeIf { it.isNotBlank() }
            val body = match.groupValues[3]
            val words = parseElrcWords(body, nextStartMs, isBg = false)
            val bgWords = pendingBg?.let { parseElrcWords(it, nextStartMs, isBg = true) }.orEmpty()
            val text = if (words.isNotEmpty()) words.joinToString("") { it.text }.trim() else body.trim()
            val bgText = bgWords.joinToString("") { it.text }.trim().takeIf { it.isNotEmpty() }
            val endMs = (words.maxOfOrNull { it.endMs } ?: nextStartMs)?.takeIf { it >= startMs }
            if (agent != null) agents[agent] = "person"
            if (text.isNotEmpty() || bgText != null) {
                result += SyncedLyricsLine(
                    timestampMs = startMs,
                    text = text,
                    words = words,
                    endTimeMs = endMs,
                    agent = agent,
                    backgroundText = bgText,
                    backgroundWords = bgWords,
                )
            }
            pendingMatch = null
            pendingBg = null
        }

        for (line in rawLines) {
            val bgMatch = ELRC_BG_REGEX.matchEntire(line)
            if (bgMatch != null) {
                pendingBg = bgMatch.groupValues[1]
            } else {
                val match = ELRC_LINE_REGEX.matchEntire(line) ?: continue
                flush(parseTs(match.groupValues[1]))
                pendingMatch = match
            }
        }
        flush(null)
        if (result.isEmpty()) return null
        val multiAgent = agents.size > 1
        return SyncedLyrics(
            lines = if (multiAgent) result else result.map { it.copy(agent = null) },
            metadata = LyricsMetadata(
                title = title,
                artist = artist,
                source = source,
                agents = if (multiAgent) agents else emptyMap(),
            ),
        )
    }

    private fun parseElrcWords(content: String, nextStartMs: Long?, isBg: Boolean): List<LyricsWord> {
        val tsMatches = WORD_TS_REGEX.findAll(content).toList()
        if (tsMatches.isNotEmpty()) {
            return tsMatches.mapIndexedNotNull { idx, match ->
                val start = parseTs(match.groupValues[1])
                val segStart = match.range.last + 1
                val segEnd = tsMatches.getOrNull(idx + 1)?.range?.first ?: content.length
                val raw = content.substring(segStart, segEnd)
                if (raw.isEmpty()) return@mapIndexedNotNull null
                val end = tsMatches.getOrNull(idx + 1)?.groupValues?.get(1)?.let(::parseTs)
                    ?: nextStartMs?.takeIf { it > start }
                    ?: (start + 500L)
                LyricsWord(text = raw, startMs = start, endMs = end.coerceAtLeast(start), isBackground = isBg)
            }
        }
        return PACKED_WORD_REGEX.findAll(content).mapNotNull { match ->
            val txt = match.groupValues[1]
            val s = (match.groupValues[2].toDoubleOrNull()?.times(1000.0))?.toLong() ?: return@mapNotNull null
            val e = (match.groupValues[3].toDoubleOrNull()?.times(1000.0))?.toLong() ?: return@mapNotNull null
            LyricsWord(text = txt, startMs = s, endMs = e.coerceAtLeast(s), isBackground = isBg)
        }.toList()
    }

    private fun parseTs(raw: String): Long {
        val parts = raw.trim().split(':', '.')
        val m = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val s = parts.getOrNull(1)?.toLongOrNull() ?: 0L
        val f = parts.getOrNull(2).orEmpty()
        val ms = when (f.length) {
            0 -> 0L
            1 -> (f.toLongOrNull() ?: 0L) * 100L
            2 -> (f.toLongOrNull() ?: 0L) * 10L
            else -> f.take(3).toLongOrNull() ?: 0L
        }
        return m * 60_000L + s * 1_000L + ms
    }

    private fun similarity(a: String, b: String): Double {
        if (a.isEmpty() && b.isEmpty()) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (a == b) return 1.0
        val (longer, shorter) = if (a.length >= b.length) a to b else b to a
        var prev = IntArray(shorter.length + 1) { it }
        var cur = IntArray(shorter.length + 1)
        for (i in longer.indices) {
            cur[0] = i + 1
            for (j in shorter.indices) {
                cur[j + 1] = if (longer[i] == shorter[j]) prev[j] else 1 + minOf(prev[j], prev[j + 1], cur[j])
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return 1.0 - prev[shorter.length].toDouble() / longer.length
    }
}

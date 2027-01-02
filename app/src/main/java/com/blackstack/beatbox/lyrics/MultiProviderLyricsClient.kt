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
import com.blackstack.beatbox.BuildConfig
import com.blackstack.beatbox.metadata.SongMetadataCoreMatcher
import com.blackstack.beatbox.metadata.stripParentheticals
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/*
 * Every JSON field below is annotated with @SerializedName on purpose so R8
 * minification in release APKs never deserializes fields to null.
 */

data class LRCLIBResponse(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("trackName") val trackName: String? = null,
    @SerializedName("artistName") val artistName: String? = null,
    @SerializedName("albumName") val albumName: String? = null,
    @SerializedName("duration") val duration: Double? = null,
    @SerializedName("syncedLyrics") val syncedLyrics: String? = null,
    @SerializedName("plainLyrics") val plainLyrics: String? = null,
)

interface LRCLIBApi {
    @GET("get")
    suspend fun getExactLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null,
        @Query("duration") duration: Int? = null,
    ): LRCLIBResponse

    @GET("search")
    suspend fun searchLyrics(
        @Query("q") query: String,
    ): List<LRCLIBResponse>

    @GET("search")
    suspend fun searchLyricsByFields(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
    ): List<LRCLIBResponse>
}

data class LyricsOvhResponse(
    @SerializedName("lyrics") val lyrics: String?,
)

interface LyricsOvhApi {
    @GET("v1/{artist}/{title}")
    suspend fun getLyrics(
        @Path("artist") artist: String,
        @Path("title") title: String,
    ): LyricsOvhResponse
}

/**
 * Multi-provider lyrics client implementing Metrolist's 7 keyless providers:
 * BetterLyrics, lrc.red, Paxsenix (Apple Music), LRCLIB, KuGou, Unison, Lyrics.ovh.
 */
object MultiProviderLyricsClient {
    private const val CONNECT_TIMEOUT_SECONDS = 8L
    private const val READ_TIMEOUT_SECONDS = 10L
    private const val CALL_TIMEOUT_SECONDS = 12L
    private const val WAVE_TIMEOUT_MS = 8_000L

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val request = original.newBuilder()
                    .header("User-Agent", "Neuro/3.9 (Android Music Player)")
                    .method(original.method, original.body)
                    .build()
                chain.proceed(request)
            }
            .apply {
                if (BuildConfig.DEBUG) {
                    val loggingInterceptor = HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                    addInterceptor(loggingInterceptor)
                }
            }
            .build()
    }

    val betterLyricsApi: BetterLyricsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://lyrics-api.boidu.dev/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BetterLyricsApi::class.java)
    }

    val lrclibApi: LRCLIBApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://lrclib.net/api/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LRCLIBApi::class.java)
    }

    val lrcRedApi: LrcRedApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://lrc.red/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LrcRedApi::class.java)
    }

    val kuGouApi: KuGouApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://lyrics.kugou.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(KuGouApi::class.java)
    }

    val unisonApi: UnisonApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://unison.boidu.dev/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UnisonApi::class.java)
    }

    val lyricsOvhApi: LyricsOvhApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.lyrics.ovh/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LyricsOvhApi::class.java)
    }

    private val failedSearchCache = ConcurrentHashMap<String, Long>()
    private const val FAILURE_CACHE_MS = 60_000L

    /**
     * Metrolist's `prefersLyrics` comparator:
     * - User-edited lyrics always win over fetched lyrics.
     * - When [preferWordSynced] is true: `WORD_SYNCED > LINE_SYNCED > UNSYNCED`.
     * - Otherwise synced always beats unsynced.
     * - Ties broken by [providerOrder] index (lower wins), then higher timing kind.
     */
    fun prefersLyrics(
        candidate: SyncedLyrics,
        current: SyncedLyrics,
        providerOrder: List<String> = LyricsPreferences.PROVIDERS,
        preferWordSynced: Boolean = true,
    ): Boolean {
        if (candidate.metadata.source == "User" && current.metadata.source != "User") return true
        if (current.metadata.source == "User" && candidate.metadata.source != "User") return false

        val candKind = candidate.timingKind()
        val curKind = current.timingKind()
        if (preferWordSynced && candKind != curKind) return candKind > curKind

        val candSynced = candKind != LyricsTimingKind.UNSYNCED
        val curSynced = curKind != LyricsTimingKind.UNSYNCED
        if (candSynced != curSynced) return candSynced

        val candPriority = providerOrder.indexOf(candidate.metadata.source).takeIf { it >= 0 } ?: Int.MAX_VALUE
        val curPriority = providerOrder.indexOf(current.metadata.source).takeIf { it >= 0 } ?: Int.MAX_VALUE
        if (candPriority != curPriority) return candPriority < curPriority

        return candKind > curKind
    }

    /**
     * Fetches the highest-quality [SyncedLyrics] across all enabled Metrolist providers
     * using parallel waves (Wave 1: top 4 priority providers; Wave 2: remaining providers).
     */
    suspend fun fetchBestSyncedLyrics(
        originalTrack: String,
        originalArtist: String,
        durationMs: Long,
        album: String? = null,
        prefs: LyricsPreferences,
        skipCache: Boolean = false,
        preferredLang: String? = null,
    ): SyncedLyrics? {
        val (smartTrack, smartArtist) = smartParseTitleAndArtist(originalTrack, originalArtist)
        val cacheKey = "$smartTrack-$smartArtist".lowercase().trim()
        if (!skipCache) {
            val lastFailure = failedSearchCache[cacheKey]
            if (lastFailure != null && System.currentTimeMillis() - lastFailure < FAILURE_CACHE_MS) {
                return null
            }
        }

        val ordered = prefs.orderedEnabledProviders()
        val wave1 = ordered.take(4)
        val wave2 = ordered.drop(4)

        var best: SyncedLyrics? = null

        suspend fun runWave(providers: List<String>, title: String, artist: String, durMs: Long): SyncedLyrics? =
            coroutineScope {
                providers.map { provider ->
                    async {
                        withTimeoutOrNull(WAVE_TIMEOUT_MS) {
                            fetchSingleProvider(provider, title, artist, durMs, album, preferredLang)
                        }
                    }
                }.awaitAll().filterNotNull().fold(null as SyncedLyrics?) { acc, item ->
                    if (acc == null || prefersLyrics(item, acc, ordered, prefs.preferWordSynced)) item else acc
                }
            }

        runWave(wave1, smartTrack, smartArtist, durationMs)?.let { candidate ->
            best = candidate
        }

        val wave1WordSynced = best?.timingKind() == LyricsTimingKind.WORD_SYNCED
        if (wave2.isNotEmpty() && (!wave1WordSynced || !prefs.preferWordSynced)) {
            if (best == null || !wave1WordSynced) {
                runWave(wave2, smartTrack, smartArtist, durationMs)?.let { candidate ->
                    best = if (best == null || prefersLyrics(candidate, best!!, ordered, prefs.preferWordSynced)) {
                        candidate
                    } else {
                        best
                    }
                }
            }
        }

        // Fallback retry without duration on core providers if Wave 1+2 returned nothing.
        if (best == null && durationMs > 0L) {
            val fallbackProviders = ordered.filter { it in setOf("BetterLyrics", "lrc.red", "LRCLIB", "KuGou") }
            if (fallbackProviders.isNotEmpty()) {
                runWave(fallbackProviders, smartTrack, smartArtist, 0L)?.let { best = it }
            }
        }

        if (best != null) {
            failedSearchCache.remove(cacheKey)
        } else if (!skipCache) {
            failedSearchCache[cacheKey] = System.currentTimeMillis()
        }
        return best
    }

    private suspend fun fetchSingleProvider(
        provider: String,
        trackName: String,
        artistName: String,
        durationMs: Long,
        album: String?,
        preferredLang: String?,
    ): SyncedLyrics? = try {
        when (provider) {
            "BetterLyrics" -> MetrolistLyricsHelpers.fetchBetterLyrics(
                api = betterLyricsApi,
                title = trackName,
                artist = artistName,
                durationMs = durationMs,
                album = album,
                preferredLang = preferredLang,
            )

            "lrc.red" -> LyricsProviderSupport.fetchLrcRedSyncedLyrics(
                api = lrcRedApi,
                trackName = trackName,
                artistName = artistName,
                durationMs = durationMs,
                preferredLang = preferredLang,
            )

            "Paxsenix" -> MetrolistLyricsHelpers.fetchPaxsenixLyrics(
                client = okHttpClient,
                title = trackName,
                artist = artistName,
                durationMs = durationMs,
                album = album,
                preferredLang = preferredLang,
            )

            "LRCLIB" -> fetchLrcLibSynced(trackName, artistName, durationMs)

            "KuGou" -> MetrolistLyricsHelpers.fetchKuGouLyrics(
                api = kuGouApi,
                title = trackName,
                artist = artistName,
                durationMs = durationMs,
                album = album,
            )

            "Unison" -> LyricsProviderSupport.fetchUnisonSyncedLyrics(
                api = unisonApi,
                trackName = trackName,
                artistName = artistName,
                durationMs = durationMs,
                album = album,
                preferredLang = preferredLang,
            )

            "Lyrics.ovh" -> fetchLyricsOvhPlain(trackName, artistName)

            else -> null
        }
    } catch (e: Exception) {
        LyricsProviderSupport.rethrowIfCancelled(e)
        Log.d("MultiProvider", "$provider failed: ${e.message}")
        null
    }

    private suspend fun fetchLrcLibSynced(
        trackName: String,
        artistName: String,
        durationMs: Long,
    ): SyncedLyrics? {
        val durationSec = (durationMs / 1000L).toInt().takeIf { it > 0 }
        if (durationSec != null && artistName.isNotBlank()) {
            val exact = try {
                lrclibApi.getExactLyrics(trackName = trackName, artistName = artistName, duration = durationSec)
            } catch (e: Exception) {
                LyricsProviderSupport.rethrowIfCancelled(e)
                null
            }
            exact?.let { LyricsProviderSupport.pickLrcLibLyrics(it) }?.let { raw ->
                return parseLrcOrPlain(raw, trackName, artistName, exact.albumName, "LRCLIB")
            }
        }

        val candidates = mutableListOf<LRCLIBResponse>()
        if (artistName.isNotBlank()) {
            candidates += try {
                lrclibApi.searchLyricsByFields(trackName = trackName, artistName = artistName)
            } catch (e: Exception) {
                LyricsProviderSupport.rethrowIfCancelled(e)
                emptyList()
            }
        }
        val q = if (artistName.isNotBlank()) "$trackName $artistName".trim() else trackName.trim()
        candidates += try {
            lrclibApi.searchLyrics(query = q)
        } catch (e: Exception) {
            LyricsProviderSupport.rethrowIfCancelled(e)
            emptyList()
        }

        val best = LyricsProviderSupport.selectBestLrcLibCandidate(
            results = candidates.distinctBy { it.id },
            trackName = trackName,
            artistName = artistName,
            durationMs = durationMs,
        ) ?: return null
        val raw = LyricsProviderSupport.pickLrcLibLyrics(best) ?: return null
        return parseLrcOrPlain(raw, best.trackName ?: trackName, best.artistName ?: artistName, best.albumName, "LRCLIB")
    }

    private suspend fun fetchLyricsOvhPlain(trackName: String, artistName: String): SyncedLyrics? {
        if (artistName.isBlank()) return null
        val resp = lyricsOvhApi.getLyrics(artist = artistName, title = trackName)
        val raw = resp.lyrics?.takeIf { it.isNotBlank() } ?: return null
        return parseLrcOrPlain(raw, trackName, artistName, null, "Lyrics.ovh")
    }

    private fun parseLrcOrPlain(
        raw: String,
        title: String,
        artist: String,
        album: String?,
        source: String,
    ): SyncedLyrics? {
        LRCParser.parse(raw).getOrNull()?.let { parsed ->
            return parsed.copy(
                metadata = parsed.metadata.copy(
                    title = parsed.metadata.title ?: title,
                    artist = parsed.metadata.artist ?: artist,
                    album = parsed.metadata.album ?: album,
                    source = source,
                ),
            )
        }
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
            .mapIndexed { idx, txt -> SyncedLyricsLine(idx * 3000L, txt) }
        if (lines.isEmpty()) return null
        return SyncedLyrics(
            lines = lines,
            metadata = LyricsMetadata(title = title, artist = artist, album = album, source = source),
        )
    }

    /** Legacy wrapper returning `(serializedText, sourceName)` for backward compatibility. */
    suspend fun fetchLyricsFromAllProviders(
        trackName: String,
        artistName: String,
        duration: Long,
        skipCache: Boolean = false,
        enabledProviders: Set<String>? = null,
    ): Pair<String?, String>? {
        val prefs = LyricsPreferences(
            enabledProviders = enabledProviders ?: LyricsPreferences.DEFAULT_ENABLED,
            textSizeSp = LyricsPreferences.DEFAULT_TEXT_SIZE,
            glowEnabled = true,
            clickToSeek = true,
        )
        val lyrics = fetchBestSyncedLyrics(trackName, artistName, duration, null, prefs, skipCache) ?: return null
        return MetrolistMlxCodec.encode(lyrics) to (lyrics.metadata.source ?: "api")
    }

    /** Legacy wrapper returning `(serializedText, sourceName)`. */
    suspend fun fetchWithVariations(
        originalTrack: String,
        originalArtist: String,
        duration: Long,
        enabledProviders: Set<String>? = null,
    ): Pair<String?, String>? =
        fetchLyricsFromAllProviders(originalTrack, originalArtist, duration, skipCache = true, enabledProviders = enabledProviders)

    /**
     * Queries BetterLyrics, lrc.red, LRCLIB, KuGou, and Unison in parallel for the
     * version picker dialog, sorted `WORD_SYNCED > LINE_SYNCED > UNSYNCED`, then by duration delta.
     */
    suspend fun searchCandidates(
        originalTrack: String,
        originalArtist: String,
        durationMs: Long,
    ): List<LyricsCandidateItem> = coroutineScope {
        val (rawCleanTrack, rawCleanArtist) = SongMetadataCoreMatcher.cleanQueryPair(originalTrack, originalArtist)
        val cleanTrack = stripParentheticals(rawCleanTrack)
        val cleanArtist = rawCleanArtist?.let(::stripParentheticals)?.takeIf { it.isNotBlank() }.orEmpty()
        val query = SongMetadataCoreMatcher.buildCleanQuery(cleanTrack, cleanArtist.ifBlank { null })
        if (query.isBlank()) return@coroutineScope emptyList()

        val targetSec = durationMs / 1000.0

        val betterTask = async {
            withTimeoutOrNull(6_000L) {
                MetrolistLyricsHelpers.fetchBetterLyrics(betterLyricsApi, cleanTrack, cleanArtist, durationMs)
                    ?.let { l ->
                        listOf(
                            LyricsCandidateItem(
                                id = "better_${l.hashCode()}",
                                title = l.metadata.title ?: cleanTrack,
                                artist = l.metadata.artist ?: cleanArtist,
                                durationSeconds = targetSec,
                                synced = l.timingKind() != LyricsTimingKind.UNSYNCED,
                                wordSynced = l.timingKind() == LyricsTimingKind.WORD_SYNCED,
                                source = "BetterLyrics",
                                rawContent = MetrolistMlxCodec.encode(l),
                            )
                        )
                    }.orEmpty()
            }.orEmpty()
        }

        val lrcRedTask = async {
            withTimeoutOrNull(6_000L) {
                LyricsProviderSupport.fetchLrcRedSyncedLyrics(lrcRedApi, cleanTrack, cleanArtist, durationMs)
                    ?.let { l ->
                        listOf(
                            LyricsCandidateItem(
                                id = "lrcred_${l.hashCode()}",
                                title = l.metadata.title ?: cleanTrack,
                                artist = l.metadata.artist ?: cleanArtist,
                                durationSeconds = targetSec,
                                synced = l.timingKind() != LyricsTimingKind.UNSYNCED,
                                wordSynced = l.timingKind() == LyricsTimingKind.WORD_SYNCED,
                                source = "lrc.red",
                                rawContent = MetrolistMlxCodec.encode(l),
                            )
                        )
                    }.orEmpty()
            }.orEmpty()
        }

        val kuGouTask = async {
            withTimeoutOrNull(6_000L) {
                MetrolistLyricsHelpers.fetchKuGouLyrics(kuGouApi, cleanTrack, cleanArtist, durationMs)
                    ?.let { l ->
                        listOf(
                            LyricsCandidateItem(
                                id = "kugou_${l.hashCode()}",
                                title = l.metadata.title ?: cleanTrack,
                                artist = l.metadata.artist ?: cleanArtist,
                                durationSeconds = targetSec,
                                synced = l.timingKind() != LyricsTimingKind.UNSYNCED,
                                wordSynced = l.timingKind() == LyricsTimingKind.WORD_SYNCED,
                                source = "KuGou",
                                rawContent = MetrolistMlxCodec.encode(l),
                            )
                        )
                    }.orEmpty()
            }.orEmpty()
        }

        val unisonTask = async {
            withTimeoutOrNull(6_000L) {
                LyricsProviderSupport.fetchUnisonSyncedLyrics(unisonApi, cleanTrack, cleanArtist, durationMs)
                    ?.let { l ->
                        listOf(
                            LyricsCandidateItem(
                                id = "unison_${l.hashCode()}",
                                title = l.metadata.title ?: cleanTrack,
                                artist = l.metadata.artist ?: cleanArtist,
                                durationSeconds = targetSec,
                                synced = l.timingKind() != LyricsTimingKind.UNSYNCED,
                                wordSynced = l.timingKind() == LyricsTimingKind.WORD_SYNCED,
                                source = "Unison",
                                rawContent = MetrolistMlxCodec.encode(l),
                            )
                        )
                    }.orEmpty()
            }.orEmpty()
        }

        val lrcLibTask = async {
            withTimeoutOrNull(6_000L) {
                val results = runCatching { lrclibApi.searchLyrics(query = query) }.getOrNull().orEmpty()
                results.mapNotNull { item ->
                    val raw = item.syncedLyrics?.takeIf { it.isNotBlank() }
                        ?: item.plainLyrics?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    LyricsCandidateItem(
                        id = "lrclib_${item.id ?: raw.hashCode()}",
                        title = stripParentheticals(item.trackName.orEmpty()).ifBlank { cleanTrack },
                        artist = stripParentheticals(item.artistName.orEmpty()).ifBlank { cleanArtist },
                        album = item.albumName?.takeIf { it.isNotBlank() },
                        durationSeconds = item.duration ?: 0.0,
                        synced = !item.syncedLyrics.isNullOrBlank(),
                        wordSynced = false,
                        source = "LRCLIB",
                        rawContent = raw,
                    )
                }
            }.orEmpty()
        }

        val all = (betterTask.await() + lrcRedTask.await() + unisonTask.await() + kuGouTask.await() + lrcLibTask.await())
            .distinctBy { it.id }

        all.sortedWith(
            compareByDescending<LyricsCandidateItem> { it.wordSynced }
                .thenByDescending { it.synced }
                .thenBy {
                    if (targetSec > 0.0 && it.durationSeconds > 0.0) {
                        abs(it.durationSeconds - targetSec)
                    } else {
                        Double.MAX_VALUE / 2.0
                    }
                }
        ).take(25)
    }

    private fun cleanTitle(title: String): String {
        var cleaned = title.trim()
        cleaned = cleaned.replace(Regex("""\.(mp3|flac|wav|m4a|aac|ogg|wma|opus)$""", RegexOption.IGNORE_CASE), "")
        cleaned = cleaned.replace(Regex("""^\d+[\s.-]+"""), "")
        cleaned = stripParentheticals(cleaned)
        cleaned = cleaned.replace(Regex("""\s*[-|]\s*$"""), "")
        cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
        return cleaned
    }

    private fun cleanArtist(artist: String): String {
        var cleaned = stripParentheticals(artist.trim())
        val unknownPlaceholders = listOf(
            "<unknown>", "unknown", "<bilinmeyen sanatçı>", "bilinmeyen sanatçı",
            "unknown artist", "<unknown artist>"
        )
        if (unknownPlaceholders.any { cleaned.lowercase() == it }) return ""
        cleaned = cleaned.replace(Regex("""\s*-\s*(VEVO|Topic)\s*$""", RegexOption.IGNORE_CASE), "")
        cleaned = cleaned.replace(Regex("""\s+"""), " ").trim()
        return cleaned
    }

    private fun smartParseTitleAndArtist(title: String, artist: String): Pair<String, String> {
        val cleanedArt = cleanArtist(artist)
        val cleanedTit = cleanTitle(title)
        val isUnknownArtist = cleanedArt.isEmpty() ||
            cleanedArt.contains("VEVO", ignoreCase = true) ||
            cleanedArt.contains("Topic", ignoreCase = true) ||
            cleanedArt.contains("Official", ignoreCase = true)
        if (isUnknownArtist && cleanedTit.contains(" - ")) {
            val parts = cleanedTit.split(" - ").map { it.trim() }
            if (parts.size >= 2) {
                return cleanTitle(parts[1]) to cleanArtist(parts[0])
            }
        }
        return cleanedTit to cleanedArt
    }
}

package com.blackstack.beatbox.metadata

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Çevrim içi Canvas ve hareketli albüm kapağı video URL'lerini çözümler.
 *
 * Metrolist mantığına paralel çalışır:
 * 1. Yerel ses dosyasında gömülü Spotify Track ID varsa doğrudan Canvas indekslerini sorar.
 * 2. Spotify anonim Pathfinder araması (8 aday sürüme kadar) ve Apple Music katalog/AMP
 *    hareketli kapak aramasını **eşzamanlı** çalıştırır.
 * 3. Geçici ağ/token hatalarını (`hadTransientError = true`) olumsuz önbelleğe yazılmaz.
 */
object SongCanvasProvider {

    private const val TAG = "SongCanvasProvider"
    // Metrolist masaüstü UA'sı: Pathfinder ve Apple browse/JS uçlarında tutarlı yanıt verir.
    private const val USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64; rv:153.0) Gecko/20100101 Firefox/153.0"
    private const val MAX_HTML_BYTES = 6 * 1024 * 1024
    private const val MAX_JS_BUNDLE_BYTES = 18 * 1024 * 1024
    private const val MAX_JSON_BYTES = 4 * 1024 * 1024
    private const val SPOTIFY_APP_VERSION = "1.2.96.390.gd46a85db"
    private const val SPOTIFY_WEB_CLIENT_ID = "d8a5ed958d274c2e8ee717e6a4b0971d"
    private const val SPOTIFY_SEARCH_HASH = "12d940b3f7381506a82ff5382eb59b0ed65118656e6bcdfbe4cebc528f75d29d"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val tokenMutex = Mutex()
    private var cachedToken: String? = null
    private var cachedTokenExpSeconds: Long = 0L

    private val spotifyMutex = Mutex()
    private var spotifyAccessToken: String? = null
    private var spotifyAccessExpMs: Long = 0L
    private var spotifyClientToken: String? = null
    private var spotifyClientFetchedMs: Long = 0L
    private val spotifyDeviceId: String by lazy { UUID.randomUUID().toString() }

    data class OnlineCanvasMatch(
        val url: String,
        val isTall: Boolean,
        val source: CanvasSourceKind,
    )

    data class OnlineCanvasLookupResult(
        val match: OnlineCanvasMatch? = null,
        val hadTransientError: Boolean = false,
    )

    private class ErrorTracker {
        @Volatile var any = false
    }

    suspend fun resolveOnlineCanvas(
        context: Context,
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
        audioUri: Uri,
    ): OnlineCanvasLookupResult = withContext(Dispatchers.IO) {
        val errors = ErrorTracker()
        val effectiveAlbum = album?.takeUnless(CanvasCore::isGenericLocalAlbum)

        // 1. Varsa ses dosyasına gömülü Spotify Track ID kontrolü.
        val embeddedSpotifyId = readEmbeddedSpotifyTrackId(context, audioUri)
        if (!embeddedSpotifyId.isNullOrBlank()) {
            val spotifyCanvas = fetchSpotifyCommunityCanvas(embeddedSpotifyId, errors)
            if (spotifyCanvas != null) {
                return@withContext OnlineCanvasLookupResult(
                    match = OnlineCanvasMatch(
                        url = spotifyCanvas,
                        isTall = true,
                        source = CanvasSourceKind.SPOTIFY_CANVAS,
                    ),
                    hadTransientError = false,
                )
            }
        }

        // 2. Spotify Canvas + Apple Music hareketli kapak aramasını paralel çalıştır.
        val (spotifyMatch, appleMatch) = coroutineScope {
            val spDeferred = async {
                runCatching {
                    searchSpotifyAndFetchCanvas(
                        title = title,
                        artist = artist,
                        album = effectiveAlbum,
                        durationMs = durationMs,
                        skipTrackId = embeddedSpotifyId,
                        errors = errors,
                    )
                }.onFailure {
                    if (it is CancellationException) throw it
                    errors.any = true
                    Log.d(TAG, "Spotify Canvas akışı hatası: ${it.message}")
                }.getOrNull()
            }
            val amDeferred = async {
                runCatching {
                    fetchAppleMusicMotionCover(
                        title = title,
                        artist = artist,
                        album = effectiveAlbum,
                        durationMs = durationMs,
                        errors = errors,
                    )
                }.onFailure {
                    if (it is CancellationException) throw it
                    errors.any = true
                    Log.d(TAG, "Apple Music motion cover akışı hatası: ${it.message}")
                }.getOrNull()
            }
            spDeferred.await() to amDeferred.await()
        }

        val chosen = spotifyMatch ?: appleMatch
        OnlineCanvasLookupResult(
            match = chosen,
            hadTransientError = chosen == null && errors.any,
        )
    }

    private suspend fun ensureSpotifySession(
        forceRefresh: Boolean = false,
        errors: ErrorTracker,
    ): Pair<String, String>? =
        spotifyMutex.withLock {
            val nowMs = System.currentTimeMillis()
            val curAccess = spotifyAccessToken
            val curClient = spotifyClientToken
            if (!forceRefresh &&
                !curAccess.isNullOrBlank() &&
                !curClient.isNullOrBlank() &&
                nowMs < spotifyAccessExpMs - 60_000L &&
                nowMs - spotifyClientFetchedMs < 10L * 60L * 60L * 1000L
            ) {
                return@withLock curAccess to curClient
            }

            if (forceRefresh) {
                spotifyAccessToken = null
                spotifyClientToken = null
            }

            val totp = CanvasCore.generateSpotifyTotp(nowMs)
            val tokenUrl = "https://open.spotify.com/api/token" +
                "?reason=init&productType=web-player&totp=$totp&totpServer=$totp&totpVer=${CanvasCore.SPOTIFY_TOTP_VERSION}"
            val tokenResult = runCatching {
                val req = Request.Builder()
                    .url(tokenUrl)
                    .header("Accept", "*/*")
                    .header("Referer", "https://open.spotify.com/")
                    .header("User-Agent", USER_AGENT)
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        errors.any = true
                        return@use null
                    }
                    val body = readLimitedString(resp, MAX_JSON_BYTES) ?: return@use null
                    val obj = JSONObject(body)
                    val tok = obj.optString("accessToken").takeIf { it.isNotBlank() } ?: return@use null
                    val exp = obj.optLong("accessTokenExpirationTimestampMs", nowMs + 1_800_000L)
                    tok to exp
                }
            }.onFailure { errors.any = true }.getOrNull() ?: return@withLock null

            val clientTok = runCatching {
                val jsSdk = JSONObject().apply {
                    put("device_brand", "unknown")
                    put("device_model", "unknown")
                    put("os", "android")
                    put("os_version", "unknown")
                    put("device_id", spotifyDeviceId)
                    put("device_type", "computer")
                }
                val clientData = JSONObject().apply {
                    put("client_version", SPOTIFY_APP_VERSION)
                    put("client_id", SPOTIFY_WEB_CLIENT_ID)
                    put("js_sdk_data", jsSdk)
                }
                val payload = JSONObject().apply { put("client_data", clientData) }
                val req = Request.Builder()
                    .url("https://clienttoken.spotify.com/v1/clienttoken")
                    .header("Accept", "application/json")
                    .header("Origin", "https://open.spotify.com")
                    .header("Referer", "https://open.spotify.com/")
                    .header("User-Agent", USER_AGENT)
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        errors.any = true
                        return@use null
                    }
                    val body = readLimitedString(resp, MAX_JSON_BYTES) ?: return@use null
                    JSONObject(body)
                        .optJSONObject("granted_token")
                        ?.optString("token")
                        ?.takeIf { it.isNotBlank() }
                }
            }.onFailure { errors.any = true }.getOrNull() ?: return@withLock null

            spotifyAccessToken = tokenResult.first
            spotifyAccessExpMs = tokenResult.second
            spotifyClientToken = clientTok
            spotifyClientFetchedMs = System.currentTimeMillis()
            tokenResult.first to clientTok
        }

    private suspend fun searchSpotifyAndFetchCanvas(
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
        skipTrackId: String?,
        errors: ErrorTracker,
    ): OnlineCanvasMatch? {
        val cleanQuery = SongMetadataCoreMatcher.buildCleanQuery(title, artist)
        val rawFallbackQuery = listOf(title.trim(), artist.takeUnless(SongMetadataCoreMatcher::isUnknownArtist)?.trim().orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val queries = listOf(cleanQuery, rawFallbackQuery).filter { it.isNotBlank() }.distinct()
        if (queries.isEmpty()) return null

        val session = ensureSpotifySession(errors = errors) ?: return null
        val acceptLang = Locale.getDefault().toLanguageTag().ifBlank { "en" }

        val collected = linkedMapOf<String, SpotifyTrackCandidate>()
        for (query in queries) {
            val outcome = querySpotifyTracks(query, session.first, session.second, acceptLang, errors)
            val resolved = if (outcome.unauthorized) {
                val refreshed = ensureSpotifySession(forceRefresh = true, errors = errors) ?: return null
                querySpotifyTracks(query, refreshed.first, refreshed.second, acceptLang, errors).candidates
            } else {
                outcome.candidates
            }
            resolved.forEach { collected.putIfAbsent(it.id, it) }
            if (collected.size >= 4) break
        }
        if (collected.isEmpty()) return null

        // İlk 8 eşleşen sürümü dene (Albüm / Single / Deluxe sürümlerin birinde Canvas olabilir).
        val rankedIds = CanvasCore.rankSpotifyTrackIds(
            rawTitle = title,
            rawArtist = artist,
            rawAlbum = album,
            durationMs = durationMs,
            candidates = collected.values.toList(),
            maxCandidates = 8,
        )
        for (trackId in rankedIds) {
            if (trackId == skipTrackId) continue
            val canvasUrl = fetchSpotifyCommunityCanvas(trackId, errors)
            if (canvasUrl != null) {
                return OnlineCanvasMatch(
                    url = canvasUrl,
                    isTall = true,
                    source = CanvasSourceKind.SPOTIFY_CANVAS,
                )
            }
        }
        return null
    }

    private data class SpotifySearchOutcome(
        val candidates: List<SpotifyTrackCandidate> = emptyList(),
        val unauthorized: Boolean = false,
    )

    private fun querySpotifyTracks(
        query: String,
        accessToken: String,
        clientToken: String,
        acceptLanguage: String,
        errors: ErrorTracker,
    ): SpotifySearchOutcome {
        return runCatching {
            val variables = JSONObject().apply {
                put("query", query)
                put("limit", 10)
                put("offset", 0)
                put("numberOfTopResults", 10)
                put("includeArtistHasConcertsField", false)
                put("includeAudiobooks", true)
                put("includeAuthors", false)
                put("includePreReleases", true)
                put("includeAlbumPreReleases", false)
                put("includeEpisodeContentRatingsV2", true)
                put("sectionFilters", JSONArray().put("GENERIC").put("VIDEO_CONTENT"))
            }
            val persisted = JSONObject().apply {
                put("version", 1)
                put("sha256Hash", SPOTIFY_SEARCH_HASH)
            }
            val extensions = JSONObject().apply { put("persistedQuery", persisted) }
            val bodyJson = JSONObject().apply {
                put("variables", variables)
                put("operationName", "searchTopResultsList")
                put("extensions", extensions)
            }
            val req = Request.Builder()
                .url("https://api-partner.spotify.com/pathfinder/v2/query")
                .header("Accept", "application/json")
                .header("Accept-Language", acceptLanguage)
                .header("Origin", "https://open.spotify.com")
                .header("Referer", "https://open.spotify.com/")
                .header("app-platform", "WebPlayer")
                .header("spotify-app-version", SPOTIFY_APP_VERSION)
                .header("Authorization", "Bearer $accessToken")
                .header("client-token", clientToken)
                .header("User-Agent", USER_AGENT)
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 401 || resp.code == 403) return@use SpotifySearchOutcome(unauthorized = true)
                if (resp.code == 429 || resp.code >= 500) {
                    errors.any = true
                    return@use SpotifySearchOutcome()
                }
                if (!resp.isSuccessful) return@use SpotifySearchOutcome()
                val text = readLimitedString(resp, MAX_JSON_BYTES) ?: return@use SpotifySearchOutcome()
                val items = JSONObject(text)
                    .optJSONObject("data")
                    ?.optJSONObject("searchV2")
                    ?.optJSONObject("topResultsV2")
                    ?.optJSONArray("itemsV2")
                    ?: return@use SpotifySearchOutcome()

                val list = buildList {
                    for (i in 0 until items.length()) {
                        val trackData = items.optJSONObject(i)
                            ?.optJSONObject("item")
                            ?.optJSONObject("data")
                            ?: continue
                        if (trackData.optString("__typename") != "Track") continue
                        val id = trackData.optString("id").trim()
                        val trackTitle = trackData.optString("name").trim()
                        if (id.isBlank() || trackTitle.isBlank()) continue
                        val artistItems = trackData.optJSONObject("artists")?.optJSONArray("items")
                        val artists = buildList {
                            if (artistItems != null) {
                                for (j in 0 until artistItems.length()) {
                                    val name = artistItems.optJSONObject(j)
                                        ?.optJSONObject("profile")
                                        ?.optString("name")
                                        ?.trim()
                                    if (!name.isNullOrBlank()) add(name)
                                }
                            }
                        }.joinToString(", ")
                        if (artists.isBlank()) continue
                        val albumTitle = trackData.optJSONObject("albumOfTrack")?.optString("name")?.trim()?.ifBlank { null }
                        val durMs = trackData.optJSONObject("duration")?.optLong("totalMilliseconds", 0L) ?: 0L
                        add(
                            SpotifyTrackCandidate(
                                id = id,
                                title = trackTitle,
                                artist = artists,
                                album = albumTitle,
                                durationMs = durMs,
                            ),
                        )
                    }
                }
                SpotifySearchOutcome(candidates = list)
            }
        }.onFailure {
            errors.any = true
            Log.d(TAG, "Spotify arama hatası: ${it.message}")
        }.getOrDefault(SpotifySearchOutcome())
    }

    private fun readEmbeddedSpotifyTrackId(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(32 * 1024)
            val read = stream.read(buffer)
            if (read <= 0) return@use null
            val headerText = String(buffer, 0, read, Charsets.ISO_8859_1)
            CanvasCore.extractSpotifyTrackId(headerText)
        }
    }.getOrNull()

    private fun fetchSpotifyCommunityCanvas(trackId: String, errors: ErrorTracker): String? {
        runCatching {
            val req = Request.Builder()
                .url("https://regional.canvasstore.slnode.spicylyrics.org/provider/canvaslist/$trackId")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 429 || resp.code >= 500) {
                    errors.any = true
                } else if (resp.isSuccessful) {
                    val body = readLimitedString(resp, 128 * 1024).orEmpty()
                    val url = JSONObject(body)
                        .optJSONObject("data")
                        ?.optJSONObject(trackId)
                        ?.optString("url")
                        ?.takeIf { CanvasCore.isTrustedRemoteCanvasUrl(it) }
                    if (url != null) return url
                }
            }
        }.onFailure { errors.any = true }

        return runCatching {
            val req = Request.Builder()
                .url("https://canvas.auramusic.site/api/canvas?trackId=$trackId")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 429 || resp.code >= 500) {
                    errors.any = true
                    return@use null
                }
                if (!resp.isSuccessful) return@use null
                val body = readLimitedString(resp, 256 * 1024).orEmpty()
                val obj = JSONObject(body)
                val url = obj.optString("canvasUrl")
                    .ifBlank { obj.optString("url") }
                url.takeIf { CanvasCore.isTrustedRemoteCanvasUrl(it) }
            }
        }.onFailure { errors.any = true }.getOrNull()
    }

    private suspend fun fetchAppleMusicMotionCover(
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
        errors: ErrorTracker,
    ): OnlineCanvasMatch? {
        val (cleanTitle, cleanArtist) = SongMetadataCoreMatcher.cleanQueryPair(title, artist)
        val titleQuery = SongMetadataCoreMatcher.buildCleanQuery(title, artist)
        val albumQuery = if (!album.isNullOrBlank()) {
            listOfNotNull(cleanArtist?.takeIf { it.isNotBlank() }, album.trim())
                .joinToString(" ")
        } else {
            ""
        }
        val queries = listOf(albumQuery, titleQuery).filter { it.isNotBlank() }.distinct()
        if (queries.isEmpty()) return null

        val country = resolveStorefrontCountry()
        val countriesToTry = if (country == "us") listOf("us") else listOf(country, "us")
        val lang = Locale.getDefault().language.lowercase(Locale.ROOT).takeIf { it.length == 2 }

        for (storefront in countriesToTry) {
            val mergedCandidates = linkedMapOf<Long, CanvasTrackCandidate>()
            for (q in queries) {
                val found = searchItunesCandidates(q, storefront, errors)
                found.forEach { cand -> mergedCandidates.putIfAbsent(cand.collectionId, cand) }
            }
            if (mergedCandidates.isEmpty()) continue

            val collectionIds = CanvasCore.rankAppleMusicCollections(
                rawTitle = title,
                rawArtist = artist,
                rawAlbum = album,
                durationMs = durationMs,
                candidates = mergedCandidates.values.toList(),
                maxCandidates = 8,
            )
            if (collectionIds.isEmpty()) continue

            val token = getOrRefreshAmpToken(storefront, errors = errors)
                ?: (if (storefront != "us") getOrRefreshAmpToken("us", errors = errors) else null)
                ?: continue

            var squareFallback: OnlineCanvasMatch? = null
            for (collectionId in collectionIds) {
                val fetched = queryEditorialVideo(storefront, collectionId, token, lang, errors)
                val motion = if (fetched.unauthorized) {
                    val refreshed = getOrRefreshAmpToken(storefront, forceRefresh = true, errors = errors)
                        ?: getOrRefreshAmpToken("us", forceRefresh = true, errors = errors)
                        ?: break
                    queryEditorialVideo(storefront, collectionId, refreshed, lang, errors).match
                } else {
                    fetched.match
                }
                if (motion != null) {
                    if (motion.isTall) return motion
                    if (squareFallback == null) squareFallback = motion
                }
            }
            if (squareFallback != null) return squareFallback
        }
        return null
    }

    private fun resolveStorefrontCountry(): String {
        val code = Locale.getDefault().country.lowercase(Locale.ROOT)
        return if (code.length == 2 && code.all { it in 'a'..'z' }) code else "us"
    }

    private fun searchItunesCandidates(
        query: String,
        country: String,
        errors: ErrorTracker,
    ): List<CanvasTrackCandidate> =
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
            val url = "https://itunes.apple.com/search?term=$encoded&entity=song&limit=50&country=$country"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 429 || resp.code >= 500) {
                    errors.any = true
                    return@use emptyList()
                }
                if (!resp.isSuccessful) return@use emptyList()
                val body = readLimitedString(resp, MAX_JSON_BYTES) ?: return@use emptyList()
                val array = JSONObject(body).optJSONArray("results") ?: return@use emptyList()
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        if (obj.optString("kind") != "song") continue
                        val collectionId = obj.optLong("collectionId")
                        val trackName = obj.optString("trackName").trim()
                        val artistName = obj.optString("artistName").trim()
                        if (collectionId <= 0L || trackName.isBlank() || artistName.isBlank()) continue
                        add(
                            CanvasTrackCandidate(
                                collectionId = collectionId,
                                title = trackName,
                                artist = artistName,
                                album = obj.optString("collectionName").trim().ifBlank { null },
                                durationMs = obj.optLong("trackTimeMillis"),
                            ),
                        )
                    }
                }
            }
        }.onFailure {
            errors.any = true
            Log.d(TAG, "iTunes arama hatası: ${it.message}")
        }.getOrDefault(emptyList())

    private suspend fun getOrRefreshAmpToken(
        country: String,
        forceRefresh: Boolean = false,
        errors: ErrorTracker,
    ): String? = tokenMutex.withLock {
        val nowSeconds = System.currentTimeMillis() / 1000L
        if (!forceRefresh) {
            cachedToken?.let { tok ->
                if (cachedTokenExpSeconds - nowSeconds > 300L) return@withLock tok
            }
        } else {
            cachedToken = null
            cachedTokenExpSeconds = 0L
        }

        val bundlePath = runCatching {
            val req = Request.Builder()
                .url("https://music.apple.com/$country/browse")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    errors.any = true
                    return@use null
                }
                val html = readLimitedString(resp, MAX_HTML_BYTES) ?: run {
                    errors.any = true
                    return@use null
                }
                Regex("""/assets/index[^"'\s]*\.js""").find(html)?.value
            }
        }.onFailure { errors.any = true }.getOrNull() ?: return@withLock null

        val jsContent = runCatching {
            val req = Request.Builder()
                .url("https://music.apple.com$bundlePath")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    errors.any = true
                    return@use null
                }
                readLimitedString(resp, MAX_JS_BUNDLE_BYTES)
            }
        }.onFailure { errors.any = true }.getOrNull() ?: return@withLock null

        val extracted = CanvasCore.extractAmpTokenFromJs(jsContent, nowSeconds) ?: run {
            errors.any = true
            return@withLock null
        }
        cachedToken = extracted.first
        cachedTokenExpSeconds = extracted.second
        extracted.first
    }

    private data class AmpQueryOutcome(
        val match: OnlineCanvasMatch? = null,
        val unauthorized: Boolean = false,
    )

    private fun queryEditorialVideo(
        country: String,
        collectionId: Long,
        token: String,
        language: String?,
        errors: ErrorTracker,
    ): AmpQueryOutcome {
        return runCatching {
            val langParam = if (!language.isNullOrBlank()) "&l=$language" else ""
            val url = "https://amp-api.music.apple.com/v1/catalog/$country/albums/$collectionId" +
                "?extend=editorialArtwork,editorialVideo,extendedAssetUrls&format%5Bresources%5D=map$langParam&platform=web"
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Origin", "https://music.apple.com")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 401) return@use AmpQueryOutcome(unauthorized = true)
                if (resp.code == 429 || resp.code >= 500) {
                    errors.any = true
                    return@use AmpQueryOutcome()
                }
                if (!resp.isSuccessful) return@use AmpQueryOutcome()
                val body = readLimitedString(resp, MAX_JSON_BYTES) ?: return@use AmpQueryOutcome()
                val root = JSONObject(body)
                val attributes = root.optJSONObject("resources")
                    ?.optJSONObject("albums")
                    ?.optJSONObject(collectionId.toString())
                    ?.optJSONObject("attributes")
                    ?: root.optJSONArray("data")?.optJSONObject(0)?.optJSONObject("attributes")
                    ?: return@use AmpQueryOutcome()

                val ev = attributes.optJSONObject("editorialVideo") ?: return@use AmpQueryOutcome()
                val tallKeys = listOf("motionTallVideo3x4", "motionDetailTall")
                val squareKeys = listOf("motionSquareVideo1x1", "motionDetailSquare")

                val tallMaster = tallKeys.firstNotNullOfOrNull { key ->
                    ev.optJSONObject(key)?.optString("video")?.takeIf { CanvasCore.isTrustedRemoteCanvasUrl(it) }
                }
                val squareMaster = squareKeys.firstNotNullOfOrNull { key ->
                    ev.optJSONObject(key)?.optString("video")?.takeIf { CanvasCore.isTrustedRemoteCanvasUrl(it) }
                }
                val anyOtherMaster = if (tallMaster == null && squareMaster == null) {
                    val keys = ev.keys()
                    var found: String? = null
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val candidate = ev.optJSONObject(k)?.optString("video")
                        if (CanvasCore.isTrustedRemoteCanvasUrl(candidate)) {
                            found = candidate
                            break
                        }
                    }
                    found
                } else {
                    null
                }

                val selectedMaster = tallMaster ?: squareMaster ?: anyOtherMaster ?: return@use AmpQueryOutcome()
                val isTall = tallMaster != null
                val resolvedUrl = resolveHlsVariant(selectedMaster) ?: selectedMaster
                AmpQueryOutcome(
                    match = OnlineCanvasMatch(
                        url = resolvedUrl,
                        isTall = isTall,
                        source = CanvasSourceKind.APPLE_MUSIC_MOTION,
                    ),
                )
            }
        }.onFailure { errors.any = true }.getOrDefault(AmpQueryOutcome())
    }

    private fun resolveHlsVariant(masterUrl: String): String? {
        if (masterUrl.endsWith(".mp4", ignoreCase = true)) return masterUrl
        return runCatching {
            val req = Request.Builder()
                .url(masterUrl)
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = readLimitedString(resp, 1024 * 1024) ?: return@use null
                CanvasCore.selectBestHlsVariant(masterUrl, body, maxShortEdgePx = 720)
            }
        }.getOrNull()
    }

    private fun readLimitedString(response: okhttp3.Response, maxBytes: Int): String? {
        val body = response.body ?: return null
        val contentLen = body.contentLength()
        if (contentLen > maxBytes) return null
        body.byteStream().use { input ->
            val buf = ByteArray(16 * 1024)
            val out = java.io.ByteArrayOutputStream()
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                if (out.size() + read > maxBytes) return null
                out.write(buf, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }
}

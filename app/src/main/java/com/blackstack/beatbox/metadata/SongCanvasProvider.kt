package com.blackstack.beatbox.metadata

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Çevrim içi Canvas ve hareketli albüm kapağı video URL'lerini çözümler.
 *
 * Sırasıyla:
 * 1. Yerel ses dosyasında gömülü Spotify parça bağlantısı varsa herkese açık Canvas indeksleri
 *    (`spicylyrics`, `auramusic` — yalnızca `*.scdn.co` HTTPS bağlantıları).
 * 2. Apple Music herkese açık katalog + `amp-api` hareketli albüm kapağı HLS akışı
 *    (`motionTallVideo3x4` / `motionDetailTall`, yedeği `motionSquareVideo1x1`).
 */
object SongCanvasProvider {

    private const val TAG = "SongCanvasProvider"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private const val MAX_JS_BUNDLE_BYTES = 14 * 1024 * 1024
    private const val MAX_TEXT_BYTES = 2 * 1024 * 1024

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val tokenMutex = Mutex()
    private var cachedToken: String? = null
    private var cachedTokenExpSeconds: Long = 0L

    data class OnlineCanvasMatch(
        val url: String,
        val isTall: Boolean,
        val source: CanvasSourceKind,
    )

    suspend fun resolveOnlineCanvas(
        context: Context,
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
        audioUri: Uri,
    ): OnlineCanvasMatch? = withContext(Dispatchers.IO) {
        // 1. Varsa ses dosyasının üstbilgisinden gömülü Spotify Track ID kontrolü.
        val spotifyId = readEmbeddedSpotifyTrackId(context, audioUri)
        if (!spotifyId.isNullOrBlank()) {
            val spotifyCanvas = fetchSpotifyCommunityCanvas(spotifyId)
            if (spotifyCanvas != null) {
                return@withContext OnlineCanvasMatch(
                    url = spotifyCanvas,
                    isTall = true,
                    source = CanvasSourceKind.SPOTIFY_CANVAS,
                )
            }
        }

        // 2. Apple Music hareketli kapak (3:4 dikey öncelikli, 1:1 yedek).
        fetchAppleMusicMotionCover(
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
        )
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

    private fun fetchSpotifyCommunityCanvas(trackId: String): String? {
        runCatching {
            val req = Request.Builder()
                .url("https://regional.canvasstore.slnode.spicylyrics.org/provider/canvaslist/$trackId")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val url = JSONObject(body)
                        .optJSONObject("data")
                        ?.optJSONObject(trackId)
                        ?.optString("url")
                        ?.takeIf { CanvasCore.isTrustedRemoteCanvasUrl(it) }
                    if (url != null) return url
                }
            }
        }

        return runCatching {
            val req = Request.Builder()
                .url("https://canvas.auramusic.site/api/canvas?trackId=$trackId")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                JSONObject(body)
                    .optString("canvasUrl")
                    .takeIf { CanvasCore.isTrustedRemoteCanvasUrl(it) }
            }
        }.getOrNull()
    }

    private suspend fun fetchAppleMusicMotionCover(
        title: String,
        artist: String,
        album: String?,
        durationMs: Long,
    ): OnlineCanvasMatch? {
        val query = SongMetadataCoreMatcher.buildCleanQuery(title, artist)
        if (query.isBlank()) return null

        val country = resolveStorefrontCountry()
        val countriesToTry = if (country == "us") listOf("us") else listOf(country, "us")

        for (storefront in countriesToTry) {
            val candidates = searchItunesCandidates(query, storefront)
            if (candidates.isEmpty()) continue

            val collectionIds = CanvasCore.rankAppleMusicCollections(
                rawTitle = title,
                rawArtist = artist,
                rawAlbum = album,
                durationMs = durationMs,
                candidates = candidates,
            )
            if (collectionIds.isEmpty()) continue

            val token = getOrRefreshAmpToken(storefront) ?: continue
            for (collectionId in collectionIds) {
                val fetched = queryEditorialVideo(storefront, collectionId, token)
                val motion = if (fetched.unauthorized) {
                    val refreshed = getOrRefreshAmpToken(storefront, forceRefresh = true) ?: break
                    queryEditorialVideo(storefront, collectionId, refreshed).match
                } else {
                    fetched.match
                }
                if (motion != null) return motion
            }
        }
        return null
    }

    private fun resolveStorefrontCountry(): String {
        val code = Locale.getDefault().country.lowercase(Locale.ROOT)
        return if (code.length == 2 && code.all { it in 'a'..'z' }) code else "us"
    }

    private fun searchItunesCandidates(query: String, country: String): List<CanvasTrackCandidate> =
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
            val url = "https://itunes.apple.com/search?term=$encoded&entity=song&limit=18&country=$country"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.length > MAX_TEXT_BYTES || body.isBlank()) return@use emptyList()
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
            Log.d(TAG, "iTunes arama hatası: ${it.message}")
        }.getOrDefault(emptyList())

    private suspend fun getOrRefreshAmpToken(
        country: String,
        forceRefresh: Boolean = false,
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
                if (!resp.isSuccessful) return@use null
                val html = readLimitedString(resp, MAX_TEXT_BYTES) ?: return@use null
                Regex("""/assets/index[^"'\s]*\.js""").find(html)?.value
            }
        }.getOrNull() ?: return@withLock null

        val jsContent = runCatching {
            val req = Request.Builder()
                .url("https://music.apple.com$bundlePath")
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                readLimitedString(resp, MAX_JS_BUNDLE_BYTES)
            }
        }.getOrNull() ?: return@withLock null

        val extracted = CanvasCore.extractAmpTokenFromJs(jsContent, nowSeconds) ?: return@withLock null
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
    ): AmpQueryOutcome {
        return runCatching {
            val url = "https://amp-api.music.apple.com/v1/catalog/$country/albums/$collectionId" +
                "?extend=editorialVideo&format%5Bresources%5D=map&platform=web"
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Origin", "https://music.apple.com")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 401) return@use AmpQueryOutcome(unauthorized = true)
                if (!resp.isSuccessful) return@use AmpQueryOutcome()
                val body = readLimitedString(resp, MAX_TEXT_BYTES) ?: return@use AmpQueryOutcome()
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

                val selectedMaster = tallMaster ?: squareMaster ?: return@use AmpQueryOutcome()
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
        }.getOrDefault(AmpQueryOutcome())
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
                val body = readLimitedString(resp, 512 * 1024) ?: return@use null
                CanvasCore.selectBestHlsVariant(masterUrl, body, maxShortEdgePx = 720)
            }
        }.getOrNull()
    }

    private fun readLimitedString(response: okhttp3.Response, maxBytes: Int): String? {
        val body = response.body ?: return null
        val contentLen = body.contentLength()
        if (contentLen > maxBytes) return null
        body.byteStream().use { input ->
            val buf = ByteArray(8192)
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

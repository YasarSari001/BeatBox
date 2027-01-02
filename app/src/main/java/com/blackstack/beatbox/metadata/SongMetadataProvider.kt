package com.blackstack.beatbox.metadata

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Deezer ve iTunes üzerinden eşzamanlı olarak şarkı sanatçısı, başlık, albüm
 * ve albüm kapağı arar. API anahtarı gerektirmez; iki kaynağın sonuçları
 * birleştirilerek [SongMetadataMatcher] ile yerel şarkıya karşı puanlanır.
 */
object SongMetadataProvider {

    private const val USER_AGENT = "Neuro/4.0 (Android)"
    private const val DEEZER_LIMIT = 12
    private const val ITUNES_LIMIT = 12

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    private val downloadSemaphore = Semaphore(3)
    private val keyLocks = mutableMapOf<String, Mutex>()
    private val keyLocksGuard = Mutex()

    /**
     * Deezer ve iTunes'u **paralel** sorgular ve adayları birleştirir.
     * Sanatçı etiketi bozuk bir kanal adıysa (örn. `Netd`, `TarkanVEVO`) ve ilk
     * sorgudan hiç eşleşme çıkmazsa yalnızca başlıkla yedek bir arama daha yapar.
     *
     * Yalnızca **her iki** kaynak da ağ/HTTP hatası verirse [Result.failure] döner.
     */
    suspend fun search(title: String, artist: String?): Result<List<SongMetadataCandidate>> =
        withContext(Dispatchers.IO) {
            val query = buildQuery(title, artist)
            val titleOnlyQuery = buildQuery(title, null)
            if (query.isBlank() && titleOnlyQuery.isBlank()) {
                return@withContext Result.success(emptyList())
            }

            val firstOutcome = searchBoth(query.ifBlank { titleOnlyQuery })
            var merged = firstOutcome.candidates
            var bothFailed = firstOutcome.bothFailed
            var lastError = firstOutcome.lastError

            val hasArtist = !artist.isNullOrBlank() && !SongMetadataCoreMatcher.isUnknownArtist(artist)
            val noGoodHit = merged.isEmpty() ||
                SongMetadataCoreMatcher.pickBest(title, artist.takeIf { hasArtist }, 0L, merged) == null

            if (hasArtist && noGoodHit && titleOnlyQuery.isNotBlank() && !titleOnlyQuery.equals(query, ignoreCase = true)) {
                val fallback = searchBoth(titleOnlyQuery)
                if (fallback.candidates.isNotEmpty()) {
                    merged = (merged + fallback.candidates).distinctBy {
                        Triple(it.source, it.title.lowercase(Locale.ROOT), it.artist.lowercase(Locale.ROOT))
                    }
                    bothFailed = false
                } else if (fallback.bothFailed) {
                    lastError = fallback.lastError ?: lastError
                }
            }

            if (merged.isEmpty() && bothFailed) {
                Result.failure(lastError ?: IllegalStateException("Şarkı bilgisi araması başarısız"))
            } else {
                Result.success(merged)
            }
        }

    private data class SearchBatchOutcome(
        val candidates: List<SongMetadataCandidate>,
        val bothFailed: Boolean,
        val lastError: Exception?,
    )

    private suspend fun searchBoth(query: String): SearchBatchOutcome = coroutineScope {
        val deezerDeferred = async {
            runCatching { searchDeezer(query) }
                .onFailure {
                    if (it is CancellationException) throw it
                    Log.w("SongMetadata", "Deezer araması başarısız: ${it.message}")
                }
        }
        val itunesDeferred = async {
            runCatching { searchItunes(query) }
                .onFailure {
                    if (it is CancellationException) throw it
                    Log.w("SongMetadata", "iTunes araması başarısız: ${it.message}")
                }
        }
        val dz = deezerDeferred.await()
        val it = itunesDeferred.await()
        val list = dz.getOrDefault(emptyList()) + it.getOrDefault(emptyList())
        val bothFailed = dz.isFailure && it.isFailure
        val err = (dz.exceptionOrNull() ?: it.exceptionOrNull()) as? Exception
        SearchBatchOutcome(list, bothFailed, err)
    }

    private fun buildQuery(title: String, artist: String?): String =
        SongMetadataCoreMatcher.buildCleanQuery(title, artist)

    private fun searchDeezer(query: String): List<SongMetadataCandidate> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.deezer.com/search?q=$encoded&limit=$DEEZER_LIMIT"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Deezer HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val json = JSONObject(body)
            if (json.has("error")) error("Deezer API hatası")
            val data = json.optJSONArray("data") ?: return emptyList()

            return buildList {
                for (index in 0 until data.length()) {
                    val item = data.optJSONObject(index) ?: continue
                    val album = item.optJSONObject("album")
                    val artist = item.optJSONObject("artist")
                    val title = item.optString("title").trim()
                    val artistName = artist?.optString("name")?.trim().orEmpty()
                    if (title.isBlank() || artistName.isBlank()) continue

                    val albumTitle = album?.optString("title")?.trim().orEmpty()

                    val cover = album?.optString("cover_big").orEmpty().ifBlank {
                        album?.optString("cover_medium").orEmpty()
                    }.ifBlank {
                        album?.optString("cover_xl").orEmpty()
                    }

                    add(
                        SongMetadataCandidate(
                            title = title,
                            artist = artistName,
                            durationSeconds = item.optInt("duration"),
                            artworkUrl = cover.ifBlank { null },
                            source = "deezer",
                            album = albumTitle.ifBlank { null },
                            year = item.optString("release_date").take(4).ifBlank { null },
                            trackNumber = item.optInt("track_position").takeIf { it > 0 }?.toString(),
                            albumArtist = artistName.ifBlank { null },
                            isrc = item.optString("isrc").trim().ifBlank { null },
                        )
                    )
                }
            }
        }
    }

    private fun searchItunes(query: String): List<SongMetadataCandidate> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val country = Locale.getDefault().country.lowercase(Locale.ROOT)
            .takeIf { it.length == 2 && it.all { ch -> ch in 'a'..'z' } } ?: "us"
        val url = "https://itunes.apple.com/search?term=$encoded&entity=song&limit=$ITUNES_LIMIT&country=$country"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("iTunes HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val results = JSONObject(body).optJSONArray("results") ?: return emptyList()

            return buildList {
                for (index in 0 until results.length()) {
                    val item = results.optJSONObject(index) ?: continue
                    val title = item.optString("trackName").trim()
                    val artistName = item.optString("artistName").trim()
                    if (title.isBlank() || artistName.isBlank()) continue

                    val artwork = item.optString("artworkUrl100")
                        .replace("100x100bb", "600x600bb")
                        .ifBlank { null }
                    val albumTitle = item.optString("collectionName").trim()

                    add(
                        SongMetadataCandidate(
                            title = title,
                            artist = artistName,
                            durationSeconds = (item.optLong("trackTimeMillis") / 1000L).toInt(),
                            artworkUrl = artwork,
                            source = "itunes",
                            album = albumTitle.ifBlank { null },
                            year = item.optString("releaseDate").take(4).ifBlank { null },
                            genre = item.optString("primaryGenreName").trim().ifBlank { null },
                            trackNumber = item.optInt("trackNumber").takeIf { it > 0 }?.toString(),
                            albumArtist = artistName.ifBlank { null },
                        )
                    )
                }
            }
        }
    }

    /**
     * Kapak görselini indirip uygulamanın özel dizinine kaydeder. Aynı anahtar
     * için daha önce indirilmiş geçerli bir dosya varsa yeniden indirmez.
     */
    suspend fun downloadArtwork(context: Context, url: String, cacheKey: String): String? {
        val keyLock = keyLocksGuard.withLock {
            keyLocks.getOrPut(cacheKey) { Mutex() }
        }
        return keyLock.withLock {
            downloadSemaphore.withPermit {
                withContext(Dispatchers.IO) {
                    try {
                        val directory = File(context.filesDir, "song_art").apply { mkdirs() }
                        val target = File(directory, "$cacheKey.jpg")
                        if (target.exists() && target.length() > 0L) {
                            return@withContext target.absolutePath
                        }

                        val request = Request.Builder()
                            .url(url)
                            .header("User-Agent", USER_AGENT)
                            .build()

                        httpClient.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) return@withContext null
                            val bytes = response.body?.bytes() ?: return@withContext null
                            if (bytes.isEmpty()) return@withContext null

                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                                return@withContext null
                            }

                            val temporary = File(directory, "$cacheKey.tmp")
                            temporary.writeBytes(bytes)
                            if (!temporary.renameTo(target)) {
                                temporary.copyTo(target, overwrite = true)
                                temporary.delete()
                            }
                            target.absolutePath
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("SongMetadata", "Kapak indirilemedi: ${e.message}")
                        null
                    }
                }
            }
        }
    }
}

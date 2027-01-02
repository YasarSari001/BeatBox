/*
 * BeatBox
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 */
package com.blackstack.beatbox.lyrics
import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.library.LocalFileReader
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.playback.hasUsableNetwork

/**
 * Provider for retrieving synchronized lyrics from multiple sources
 * 
 * Checks sources in priority order:
 * 1. Local LRC file (same directory as audio file)
 * 2. Cache (Room database)
 * 3. Multiple Online APIs (LRCLIB, Lyrics.ovh, and more)
 * 
 * All operations are executed on Dispatchers.IO for background processing.
 */
class LyricsProvider(
    private val context: Context,
    private val lyricsCache: LyricsCacheDao,
    private val strings: Strings
) {
    /**
     * Retrieves lyrics for a song, checking sources in priority order
     * 
     * @param audio The audio file to get lyrics for
     * @return Result containing SyncedLyrics on success, or error on failure
     */
    suspend fun getLyrics(audio: AudioFile): Result<SyncedLyrics> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("LyricsProvider", "=== Starting lyrics search for: ${audio.title} - ${audio.artist} ===")
            
            // Priority 1: Check for local LRC file
            android.util.Log.d("LyricsProvider", "Checking local LRC file...")
            checkLocalFile(audio)?.let { lyrics ->
                android.util.Log.d("LyricsProvider", "✓ Found lyrics in local file")
                return@withContext Result.success(lyrics)
            }
            android.util.Log.d("LyricsProvider", "✗ No local LRC file found")
            
            // Priority 2: Check cache
            android.util.Log.d("LyricsProvider", "Checking cache...")
            checkCache(audio.id)?.let { lyrics ->
                android.util.Log.d("LyricsProvider", "✓ Found lyrics in cache")
                return@withContext Result.success(lyrics)
            }
            android.util.Log.d("LyricsProvider", "✗ No cached lyrics found")

            if (!context.hasUsableNetwork()) {
                android.util.Log.w("LyricsProvider", "Lyrics API skipped because the device is offline")
                return@withContext Result.failure(
                    IllegalStateException(strings.get("lyrics_offline"))
                )
            }
            
            // Priority 3: Fetch from API
            android.util.Log.d("LyricsProvider", "Fetching from LRCLIB API...")
            fetchFromApi(audio)?.let { lyrics ->
                android.util.Log.d("LyricsProvider", "✓ Found lyrics from API")
                // Cache the fetched lyrics with the provider that supplied them.
                cacheLyrics(audio.id, lyrics, lyrics.metadata.source ?: "api")
                return@withContext Result.success(lyrics)
            }
            
            // All sources failed
            android.util.Log.e("LyricsProvider", "✗ No lyrics found from any source")
            Result.failure(Exception(strings.get("lyrics_not_found")))
        } catch (e: Exception) {
            android.util.Log.e("LyricsProvider", "Error in getLyrics", e)
            Result.failure(
                Exception(
                    strings.get("lyrics_load_error")
                        .replace("%s", e.message ?: strings.get("unknown_error"))
                )
            )
        }
    }
    
    /**
     * Checks for a local LRC file alongside the audio file
     * 
     * @param audio The audio file to check for
     * @return SyncedLyrics if local file exists and is valid, null otherwise
     */
    private suspend fun checkLocalFile(audio: AudioFile): SyncedLyrics? {
        return try {
            val lrcContent = LocalFileReader.readLrcFile(context, audio.uri) ?: return null
            val parseResult = LRCParser.parse(lrcContent)
            parseResult.getOrNull()?.let { lyrics ->
                lyrics.copy(
                    metadata = lyrics.metadata.copy(source = "local")
                )
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Checks the cache for previously fetched lyrics
     * 
     * @param songId The unique identifier of the song
     * @return SyncedLyrics if cached lyrics exist and are valid, null otherwise
     */
    private suspend fun checkCache(songId: Long): SyncedLyrics? {
        return try {
            val cachedLyrics = lyricsCache.getLyrics(songId) ?: return null
            val parseResult = LRCParser.parse(cachedLyrics.lrcContent)
            parseResult.getOrNull()?.let { lyrics ->
                val source = cachedLyrics.source
                    .takeIf { it.isNotBlank() && it != "api" }
                    ?: "cache"
                lyrics.copy(
                    metadata = lyrics.metadata.copy(source = source)
                )
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Fetches lyrics from multiple API providers with fallback
     * Tries LRCLIB, Lyrics.ovh, and other providers
     * 
     * @param audio The audio file to fetch lyrics for
     * @return SyncedLyrics if any API fetch succeeds, null otherwise
     */
    private suspend fun fetchFromApi(audio: AudioFile): SyncedLyrics? {
        return try {
            val settings = LyricsPreferences.load(context)
            val result = withTimeoutOrNull(25_000L) {
                MultiProviderLyricsClient.fetchBestSyncedLyrics(
                    originalTrack = audio.title,
                    originalArtist = audio.artist,
                    durationMs = audio.duration,
                    album = audio.albumName,
                    prefs = settings,
                    skipCache = false,
                    preferredLang = strings.lang.code,
                )
            }
            if (result == null) {
                Log.w("LyricsProvider", "Lyrics search timed out or returned no result")
                return null
            }
            result.copy(
                metadata = result.metadata.copy(
                    title = result.metadata.title ?: audio.title,
                    artist = result.metadata.artist ?: audio.artist,
                    album = result.metadata.album ?: audio.albumName,
                ),
            )
        } catch (e: Exception) {
            Log.e("LyricsProvider", "Error fetching from API", e)
            null
        }
    }
    
    /** Çoklu sürüm seçici için çevrim içi söz adaylarını döndürür. */
    suspend fun searchCandidates(audio: AudioFile): List<LyricsCandidateItem> =
        withContext(Dispatchers.IO) {
            if (!context.hasUsableNetwork()) return@withContext emptyList()
            MultiProviderLyricsClient.searchCandidates(
                originalTrack = audio.title,
                originalArtist = audio.artist,
                durationMs = audio.duration,
            )
        }

    /** Seçilen sürümü ayrıştırır, önbelleğe yazar ve döndürür. */
    suspend fun parseAndCacheCandidate(
        songId: Long,
        audio: AudioFile,
        candidate: LyricsCandidateItem,
    ): SyncedLyrics? = withContext(Dispatchers.IO) {
        val raw = candidate.rawContent
        if (raw.isBlank()) return@withContext null
        val parsed = LRCParser.parse(raw).getOrNull()?.let {
            it.copy(metadata = it.metadata.copy(source = candidate.source))
        } ?: run {
            val rawLines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (rawLines.isEmpty()) return@withContext null
            SyncedLyrics(
                lines = rawLines.map { SyncedLyricsLine(0L, it) },
                metadata = LyricsMetadata(
                    title = audio.title,
                    artist = audio.artist,
                    album = candidate.album,
                    source = candidate.source,
                ),
            )
        }
        cacheLyrics(songId, parsed, candidate.source)
        parsed
    }

    /**
     * Önbellekteki sözleri siler; "önbelleği yok sayarak yeniden dene" için.
     */
    suspend fun clearCache(songId: Long) {
        withContext(Dispatchers.IO) {
            runCatching { lyricsCache.deleteLyrics(songId) }
        }
    }

    /** Tüm çevrimdışı şarkı sözü önbelleğini temizler. */
    suspend fun clearAllCache() {
        withContext(Dispatchers.IO) {
            runCatching { lyricsCache.clearAll() }
        }
    }

    /**
     * Caches lyrics in the local Room database using Metrolist's lossless MLX format
     * so word end timestamps, duet agents, backing vocals, translations, and songwriters
     * are preserved across restarts with zero schema migration.
     */
    suspend fun cacheLyrics(songId: Long, lyrics: SyncedLyrics, source: String) {
        try {
            val serialized = MetrolistMlxCodec.encode(
                lyrics.copy(metadata = lyrics.metadata.copy(source = source))
            )
            val cachedLyrics = CachedLyrics(
                songId = songId,
                lrcContent = serialized,
                source = source,
                fetchedAt = System.currentTimeMillis()
            )
            lyricsCache.insertLyrics(cachedLyrics)
        } catch (_: Exception) {
            // Caching is best-effort and never blocks lyrics display.
        }
    }
}

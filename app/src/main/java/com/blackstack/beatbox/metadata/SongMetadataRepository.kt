package com.blackstack.beatbox.metadata

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.content.edit
import com.blackstack.beatbox.AudioFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Collections

/**
 * Yerel şarkıların eksik sanatçı adını, klasör-adı albümlerini, kirli başlıklarını
 * ve albüm kapağını çevrim içi kaynaklardan tamamlar; sonuçları diske ve
 * SharedPreferences'a önbelleğe alır.
 *
 * Otomatik eşleşme mevcut düzgün verileri ezmez; kullanıcının toplu tarama
 * diyaloğunda onayladığı düzeltmeler `override_$key` ile her zaman uygulanır.
 */
object SongMetadataRepository {

    private const val PREFS_NAME = "song_metadata_cache_v1"
    private const val SETTINGS_PREFS_NAME = "BeatBoxSettings"
    private const val PREF_AUTO = "auto_song_metadata"
    private const val MISS_TTL_MS = 2L * 60 * 60 * 1000L
    private const val ARTIST_MISS_PREFIX = "artist_miss_v2_"
    private const val ART_MISS_PREFIX = "art_miss_v2_"

    /**
     * Kapağı çözülen şarkılar. [AlbumArtImage] bu haritayı izleyerek kapağı
     * ağ isteği bittikten sonra otomatik olarak gösterir.
     */
    val resolvedArtwork = mutableStateMapOf<Long, String>()

    private val artistSemaphore = Semaphore(2)
    private val inFlightArtwork = mutableMapOf<String, Deferred<String?>>()
    private val inFlightLock = Mutex()
    private val artistInFlight = Collections.synchronizedSet(mutableSetOf<String>())
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Ayar anahtarı uygulamanın genel tercihlerinde tutulur; önbellek ayrıdır. */
    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(PREF_AUTO, true)

    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Olumsuz (bulunamadı) önbellek kayıtlarını temizler; bir sonraki tarama tüm şarkıları yeniden dener. */
    fun clearMissCache(context: Context) {
        val prefs = preferences(context)
        val keysToRemove = prefs.all.keys.filter {
            it.startsWith("artist_miss_") || it.startsWith("art_miss_")
        }
        if (keysToRemove.isNotEmpty()) {
            prefs.edit { keysToRemove.forEach(::remove) }
        }
    }

    /**
     * MediaStore kimliği değişse bile aynı dosyayı eşleştirmek için URI tabanlı
     * sabit bir anahtar üretir.
     */
    fun cacheKey(audio: AudioFile): String {
        val raw = audio.uri.toString()
        return MessageDigest.getInstance("SHA-1")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    /** Toplu bilgi tamamlama önizleme satırı. */
    data class MetadataProposal(
        val audio: AudioFile,
        val candidate: SongMetadataCandidate,
        val confidencePercent: Int,
        val fillsArtist: Boolean,
        val fillsAlbum: Boolean,
        val fillsArtwork: Boolean,
        val fillsTitle: Boolean = false,
    )

    /** Eksik sanatçı, genel klasör albümü, kirli başlık veya kapak eksikliği olan şarkıları bulur. */
    fun findMissingTargets(songs: List<AudioFile>): List<AudioFile> = songs.filter { song ->
        SongMetadataMatcher.isUnknownArtist(song.artist) ||
            SongMetadataMatcher.isMissingAlbum(song.albumName, song.folderName) ||
            SongMetadataMatcher.needsTitleCleanup(song.title, song.artist) ||
            song.artworkPath.isNullOrBlank()
    }

    /**
     * Toplu önizleme için adayları tarar; hiçbir veriyi otomatik değiştirmez.
     */
    suspend fun scanCandidates(
        context: Context,
        songs: List<AudioFile>,
        maxItems: Int = 100,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): List<MetadataProposal> = withContext(Dispatchers.IO) {
        clearMissCache(context)
        val targets = findMissingTargets(songs).take(maxItems)
        if (targets.isEmpty()) return@withContext emptyList()
        val proposals = mutableListOf<MetadataProposal>()
        targets.forEachIndexed { index, song ->
            val knownArtist = song.artist.takeUnless { SongMetadataMatcher.isUnknownArtist(it) }
            val candidates = SongMetadataProvider.search(song.title, knownArtist).getOrDefault(emptyList())
            val best = pickBestWithEmbeddedFallback(song, knownArtist, candidates)
            if (best != null) {
                val fillsArtist = SongMetadataMatcher.isUnknownArtist(song.artist) && best.artist.isNotBlank()
                val fillsAlbum = SongMetadataMatcher.isMissingAlbum(song.albumName, song.folderName) && !best.album.isNullOrBlank()
                val fillsTitle = SongMetadataMatcher.needsTitleCleanup(song.title, song.artist) &&
                    best.title.isNotBlank() &&
                    best.title != song.title.trim()
                val fillsArtwork = song.artworkPath.isNullOrBlank() && !best.artworkUrl.isNullOrBlank()
                if (fillsArtist || fillsAlbum || fillsTitle || fillsArtwork) {
                    val conf = (SongMetadataMatcher.score(song.title, knownArtist, song.duration, best) * 100.0)
                        .toInt()
                        .coerceIn(0, 100)
                    proposals += MetadataProposal(
                        audio = song,
                        candidate = best,
                        confidencePercent = conf,
                        fillsArtist = fillsArtist,
                        fillsAlbum = fillsAlbum,
                        fillsArtwork = fillsArtwork,
                        fillsTitle = fillsTitle,
                    )
                }
            }
            withContext(Dispatchers.Main) { onProgress(index + 1, targets.size) }
            delay(80)
        }
        proposals
    }

    /** Kullanıcı tarafından onaylanan öneriyi önbelleğe yazar ve kapağı indirir. */
    suspend fun applyProposal(context: Context, proposal: MetadataProposal): String? =
        withContext(Dispatchers.IO) {
            val prefs = preferences(context)
            val key = cacheKey(proposal.audio)
            val match = proposal.candidate
            prefs.edit {
                putBoolean("override_$key", true)
                if (proposal.fillsTitle && match.title.isNotBlank()) putString("title_$key", match.title)
                if (proposal.fillsArtist && match.artist.isNotBlank()) putString("artist_$key", match.artist)
                if (proposal.fillsAlbum && !match.album.isNullOrBlank()) putString("album_$key", match.album)
                match.year?.takeIf { it.isNotBlank() }?.let { putString("year_$key", it) }
                match.genre?.takeIf { it.isNotBlank() }?.let { putString("genre_$key", it) }
                match.isrc?.takeIf { it.isNotBlank() }?.let { putString("isrc_$key", it) }
                remove("$ARTIST_MISS_PREFIX$key")
                remove("$ART_MISS_PREFIX$key")
                remove("artist_miss_$key")
                remove("art_miss_$key")
            }
            val artworkPath = if (proposal.fillsArtwork && !match.artworkUrl.isNullOrBlank()) {
                SongMetadataProvider.downloadArtwork(context, match.artworkUrl!!, key)?.also { path ->
                    prefs.edit { putString("art_$key", path) }
                    withContext(Dispatchers.Main) { resolvedArtwork[proposal.audio.id] = path }
                }
            } else {
                proposal.audio.artworkPath
            }
            artworkPath
        }

    /**
     * Daha önce çözülen başlık, sanatçı, albüm ve kapakları listedeki şarkılara uygular.
     */
    fun applyCached(context: Context, songs: List<AudioFile>): List<AudioFile> {
        val prefs = preferences(context)
        return songs.map { song ->
            val key = cacheKey(song)
            val isOverride = prefs.getBoolean("override_$key", false)
            val cachedTitle = prefs.getString("title_$key", null)
            val cachedArtist = prefs.getString("artist_$key", null)
            val cachedArt = prefs.getString("art_$key", null)
                ?.takeIf { it.isNotBlank() && File(it).exists() }
            val cachedAlbum = prefs.getString("album_$key", null)

            var updated = song
            if (!cachedTitle.isNullOrBlank() && (isOverride || SongMetadataMatcher.needsTitleCleanup(song.title, song.artist))) {
                updated = updated.copy(title = stripParentheticals(cachedTitle))
            }
            if (!cachedArtist.isNullOrBlank() && (isOverride || SongMetadataMatcher.isUnknownArtist(song.artist))) {
                updated = updated.copy(artist = stripParentheticals(cachedArtist))
            }
            val cleanTitle = stripParentheticals(updated.title)
            val cleanArtist = stripParentheticals(updated.artist)
            if (cleanTitle != updated.title || cleanArtist != updated.artist) {
                updated = updated.copy(title = cleanTitle, artist = cleanArtist)
            }
            if (!cachedAlbum.isNullOrBlank() && (isOverride || SongMetadataMatcher.isMissingAlbum(song.albumName, song.folderName))) {
                updated = updated.copy(albumName = cachedAlbum)
            }
            if (cachedArt != null && (song.artworkPath.isNullOrBlank() || isOverride)) {
                updated = updated.copy(artworkPath = cachedArt)
                resolvedArtwork[song.id] = cachedArt
            }
            updated
        }
    }

    /**
     * Çözülen sanatçı, albüm, başlık ve kapağı yalnızca eksik/kirli alanlara uygular.
     * Mevcut düzgün bir sanatçı adı, albüm adı veya yerel kapak asla ezilmez.
     */
    fun applyResolved(
        songs: List<AudioFile>,
        id: Long,
        artist: String,
        artworkPath: String?,
        album: String? = null,
        title: String? = null,
    ): List<AudioFile> = songs.map { song ->
        if (song.id != id) {
            song
        } else {
            song.copy(
                title = stripParentheticals(
                    if (!title.isNullOrBlank() && SongMetadataMatcher.needsTitleCleanup(song.title, song.artist)) {
                        title
                    } else {
                        song.title
                    }
                ),
                artist = stripParentheticals(
                    if (SongMetadataMatcher.isUnknownArtist(song.artist)) artist else song.artist
                ),
                artworkPath = song.artworkPath ?: artworkPath,
                albumName = if (SongMetadataMatcher.isMissingAlbum(song.albumName, song.folderName)) {
                    album?.takeIf { it.isNotBlank() } ?: song.albumName
                } else {
                    song.albumName
                },
            )
        }
    }

    /**
     * Sanatçısı, albümü (veya klasör-adı albümü), başlığı ya da kapağı eksik
     * şarkılar için çevrim içi arama yapar.
     */
    suspend fun enrichMissing(
        context: Context,
        songs: List<AudioFile>,
        onResolved: suspend (
            id: Long,
            artist: String,
            artworkPath: String?,
            album: String?,
            title: String?,
        ) -> Unit,
    ) {
        if (!isEnabled(context)) return
        val prefs = preferences(context)
        val now = System.currentTimeMillis()

        val targets = songs.filter { song ->
            val needsArtist = SongMetadataMatcher.isUnknownArtist(song.artist)
            val needsAlbum = SongMetadataMatcher.isMissingAlbum(song.albumName, song.folderName)
            val needsTitle = SongMetadataMatcher.needsTitleCleanup(song.title, song.artist)
            val needsArt = song.artworkPath.isNullOrBlank()
            if (!needsArtist && !needsAlbum && !needsTitle && !needsArt) return@filter false

            val key = cacheKey(song)
            val hasCachedArtist = !prefs.getString("artist_$key", null).isNullOrBlank()
            val hasCachedAlbum = !prefs.getString("album_$key", null).isNullOrBlank()
            val hasCachedTitle = !prefs.getString("title_$key", null).isNullOrBlank()
            val hasCachedArt = prefs.getString("art_$key", null)?.let { File(it).exists() } == true
            if ((!needsArtist || hasCachedArtist) &&
                (!needsAlbum || hasCachedAlbum) &&
                (!needsTitle || hasCachedTitle) &&
                (!needsArt || hasCachedArt)
            ) {
                return@filter false
            }
            now - prefs.getLong("$ARTIST_MISS_PREFIX$key", 0L) > MISS_TTL_MS
        }
        if (targets.isEmpty()) return

        coroutineScope {
            targets.forEach { song ->
                val key = cacheKey(song)
                if (!artistInFlight.add(key)) return@forEach

                launch(Dispatchers.IO) {
                    try {
                        artistSemaphore.withPermit {
                            delay(100)
                            val knownArtist = song.artist
                                .takeUnless { SongMetadataMatcher.isUnknownArtist(it) }
                            val result = SongMetadataProvider.search(song.title, knownArtist)
                            val candidates = result.getOrNull()
                            if (candidates == null) {
                                Log.w("SongMetadata", "Şarkı bilgisi araması başarısız: ${song.title}")
                                return@withPermit
                            }

                            val match = pickBestWithEmbeddedFallback(song, knownArtist, candidates)
                            if (match == null) {
                                prefs.edit { putLong("$ARTIST_MISS_PREFIX$key", System.currentTimeMillis()) }
                                return@withPermit
                            }

                            val cleanTitleToSave = match.title.takeIf {
                                it.isNotBlank() && SongMetadataMatcher.needsTitleCleanup(song.title, song.artist)
                            }
                            prefs.edit {
                                putString("artist_$key", match.artist)
                                match.album?.takeIf { it.isNotBlank() }?.let { putString("album_$key", it) }
                                cleanTitleToSave?.let { putString("title_$key", it) }
                            }
                            val artworkPath = resolveArtworkForMatch(
                                context = context,
                                audio = song,
                                key = key,
                                match = match,
                                prefs = prefs,
                            )
                            withContext(Dispatchers.Main) {
                                onResolved(song.id, match.artist, artworkPath, match.album, cleanTitleToSave)
                            }
                        }
                    } finally {
                        artistInFlight.remove(key)
                    }
                }
            }
        }
    }

    private fun pickBestWithEmbeddedFallback(
        song: AudioFile,
        knownArtist: String?,
        candidates: List<SongMetadataCandidate>,
    ): SongMetadataCandidate? {
        SongMetadataMatcher.pickBest(
            queryTitle = song.title,
            queryArtist = knownArtist,
            queryDurationMs = song.duration,
            candidates = candidates,
        )?.let { return it }

        if (knownArtist != null && (song.title.contains(" - ") || song.title.contains(" – "))) {
            return SongMetadataMatcher.pickBest(
                queryTitle = song.title,
                queryArtist = null,
                queryDurationMs = song.duration,
                candidates = candidates,
            )
        }
        return null
    }

    /**
     * [AlbumArtImage] yerel kapak bulamadığında çağırır. Sonuç önbellekten
     * gelirse hemen, değilse tek bir arka plan isteğiyle döner.
     */
    suspend fun ensureArtwork(context: Context, audio: AudioFile): String? {
        if (!isEnabled(context)) return null

        audio.artworkPath?.let { path ->
            if (File(path).exists()) return path
        }

        val key = cacheKey(audio)
        val prefs = preferences(context)
        prefs.getString("art_$key", null)?.let { path ->
            if (File(path).exists()) {
                withContext(Dispatchers.Main) { resolvedArtwork[audio.id] = path }
                return path
            }
        }

        if (System.currentTimeMillis() - prefs.getLong("$ART_MISS_PREFIX$key", 0L) <= MISS_TTL_MS) {
            return null
        }

        val deferred = inFlightLock.withLock {
            inFlightArtwork[key] ?: backgroundScope.async {
                try {
                    fetchArtwork(context, audio, key, prefs)
                } finally {
                    inFlightLock.withLock { inFlightArtwork.remove(key) }
                }
            }.also { inFlightArtwork[key] = it }
        }
        return deferred.await()
    }

    private suspend fun resolveArtworkForMatch(
        context: Context,
        audio: AudioFile,
        key: String,
        match: SongMetadataCandidate,
        prefs: SharedPreferences,
    ): String? {
        audio.artworkPath?.let { path ->
            if (File(path).exists()) return path
        }
        prefs.getString("art_$key", null)?.let { path ->
            if (File(path).exists()) return path
        }

        val url = match.artworkUrl
        if (url.isNullOrBlank()) {
            prefs.edit { putLong("$ART_MISS_PREFIX$key", System.currentTimeMillis()) }
            return null
        }

        val path = SongMetadataProvider.downloadArtwork(context, url, key)
        if (path != null) {
            prefs.edit { putString("art_$key", path) }
            withContext(Dispatchers.Main) { resolvedArtwork[audio.id] = path }
        }
        return path
    }

    private suspend fun fetchArtwork(
        context: Context,
        audio: AudioFile,
        key: String,
        prefs: SharedPreferences,
    ): String? {
        val knownArtist = audio.artist.takeUnless { SongMetadataMatcher.isUnknownArtist(it) }
        val result = SongMetadataProvider.search(audio.title, knownArtist)
        val candidates = result.getOrNull()
        if (candidates == null) {
            Log.w("SongMetadata", "Kapak araması başarısız: ${audio.title}")
            return null
        }

        val match = pickBestWithEmbeddedFallback(audio, knownArtist, candidates)
        val url = match?.artworkUrl
        if (match == null || url.isNullOrBlank()) {
            prefs.edit { putLong("$ART_MISS_PREFIX$key", System.currentTimeMillis()) }
            return null
        }

        val path = SongMetadataProvider.downloadArtwork(context, url, key)
        if (path != null) {
            prefs.edit { putString("art_$key", path) }
            withContext(Dispatchers.Main) { resolvedArtwork[audio.id] = path }
        }
        return path
    }

    /**
     * Dosya adından okunan başlık ve sanatçıyı yalnızca uygulama görünümü için
     * uygular. Ses dosyasının etiketi ve MediaStore satırı değiştirilmez.
     */
    fun displayMetadataFor(audio: AudioFile, context: Context): AudioFile? {
        val fileName = queryDisplayName(context, audio.uri)
            ?: if (audio.uri.scheme == "file") audio.uri.lastPathSegment else null
        val parsed = fileName
            ?.substringBeforeLast('.', fileName)
            ?.let(::parseFilenameMetadata)

        val title = stripParentheticals(cleanDisplayTitle(parsed?.title ?: audio.title))
        val artist = stripParentheticals(parsed?.artist ?: audio.artist)
        if (title == audio.title && artist == audio.artist) return null

        return audio.copy(title = title, artist = artist)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme != "content") return null
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }
}

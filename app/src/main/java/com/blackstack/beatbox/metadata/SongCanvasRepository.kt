package com.blackstack.beatbox.metadata

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.ui.player.CanvasVideoCache
import com.blackstack.beatbox.ui.player.PlayerStylePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class ResolvedCanvas(
    val url: String,
    val isLocal: Boolean,
    val isTall: Boolean,
    val source: CanvasSourceKind,
)

/**
 * Her şarkı için özel yerel arka plan klibini (`.mp4`) veya çevrim içi Canvas /
 * hareketli albüm kapağını çözümler, önbelleğe alır ve Compose'a reaktif sunar.
 */
object SongCanvasRepository {

    private const val TAG = "SongCanvasRepository"
    private const val PREFS_NAME = "song_canvas_cache_v1"
    private const val SETTINGS_PREFS_NAME = "BeatBoxSettings"
    private const val CLIPS_DIR_NAME = "canvas_clips"
    private const val MAX_LOCAL_CLIP_BYTES = 120L * 1024L * 1024L
    private const val HIT_TTL_MS = 30L * 24L * 60L * 60L * 1000L
    // Metrolist gibi: geçici ağ/token hataları önbelleğe alınmaz, gerçek bulunamama da kısa tutulur.
    private const val MISS_TTL_MS = 5L * 60L * 1000L
    private const val MISS_KEY_PREFIX = "miss_v3_"

    /** Şarkı anahtarına (`cacheKey`) göre anlık çözümlenmiş aktif Canvas videosu. */
    val activeCanvases = mutableStateMapOf<String, ResolvedCanvas>()

    /** Kullanıcı tarafından bu şarkıda geçici olarak gizlenmiş Canvas anahtarları. */
    val hiddenFlags = mutableStateMapOf<String, Boolean>()

    /** Önbellekteki klip sayısı değiştikçe artar; ayarlar özetini canlı yeniler. */
    var cachedCountVersion by mutableIntStateOf(0)
        private set

    var isScanning by mutableStateOf(false)
        private set
    var scanDone by mutableIntStateOf(0)
        private set
    var scanTotal by mutableIntStateOf(0)
        private set
    var scanFound by mutableIntStateOf(0)
        private set

    private val failedUrls = Collections.synchronizedSet(mutableSetOf<String>())
    private val inFlight = mutableMapOf<String, Deferred<ResolvedCanvas?>>()
    private val inFlightLock = Mutex()
    private val keyMemo = ConcurrentHashMap<String, String>()
    private val autoAttemptedSession = Collections.synchronizedSet(mutableSetOf<String>())
    private val networkSemaphore = Semaphore(2)
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var scanJob: Job? = null

    fun cacheKey(audio: AudioFile): String {
        val raw = audio.uri.toString()
        return keyMemo.getOrPut(raw) {
            MessageDigest.getInstance("SHA-1")
                .digest(raw.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        }
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun clipsDir(context: Context): File =
        File(context.filesDir, CLIPS_DIR_NAME).apply { mkdirs() }

    /** Hücresel veri üzerinde internet kısıtlı mı kontrol eder. */
    fun isMeteredNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun isHidden(context: Context, audio: AudioFile): Boolean {
        val key = cacheKey(audio)
        return hiddenFlags[key] ?: prefs(context).getBoolean("hidden_$key", false).also {
            hiddenFlags[key] = it
        }
    }

    fun setHidden(context: Context, audio: AudioFile, hidden: Boolean) {
        val key = cacheKey(audio)
        prefs(context).edit { putBoolean("hidden_$key", hidden) }
        hiddenFlags[key] = hidden
    }

    fun hasLocalClip(context: Context, audio: AudioFile): Boolean {
        val key = cacheKey(audio)
        val path = prefs(context).getString("local_path_$key", null) ?: return false
        val file = File(path)
        return file.exists() && file.length() > 0L
    }

    /**
     * Kullanıcının seçtiği yerel video dosyasını uygulama içi özel alana kopyalar ve
     * bu şarkı için aktif Canvas olarak kaydeder.
     */
    suspend fun assignLocalClip(
        context: Context,
        audio: AudioFile,
        pickedUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        val key = cacheKey(audio)
        val target = File(clipsDir(context), "clip_${key}_${System.currentTimeMillis()}.mp4")
        val temp = File(clipsDir(context), "tmp_$key.mp4")

        val copiedOk = runCatching {
            context.contentResolver.openInputStream(pickedUri)?.use { input ->
                var total = 0L
                temp.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_LOCAL_CLIP_BYTES) {
                            error("Video 120 MB sınırını aşıyor")
                        }
                        out.write(buf, 0, read)
                    }
                }
                total > 0L
            } ?: false
        }.onFailure {
            Log.w(TAG, "Yerel klip kopyalanamadı: ${it.message}")
            temp.delete()
        }.getOrDefault(false)

        if (!copiedOk || !temp.exists() || temp.length() <= 0L) {
            temp.delete()
            return@withContext false
        }

        val previousPath = prefs(context).getString("local_path_$key", null)
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        if (!previousPath.isNullOrBlank() && previousPath != target.absolutePath) {
            runCatching { File(previousPath).delete() }
        }

        val resolved = ResolvedCanvas(
            url = Uri.fromFile(target).toString(),
            isLocal = true,
            isTall = true,
            source = CanvasSourceKind.LOCAL_FILE,
        )
        prefs(context).edit {
            putString("local_path_$key", target.absolutePath)
            putBoolean("hidden_$key", false)
        }
        withContext(Dispatchers.Main) {
            hiddenFlags[key] = false
            activeCanvases[key] = resolved
            cachedCountVersion++
        }
        true
    }

    /** Şarkıya atanmış özel yerel klibi siler; uygunsa çevrim içi Canvas'a geri döner. */
    suspend fun removeLocalClip(context: Context, audio: AudioFile) = withContext(Dispatchers.IO) {
        val key = cacheKey(audio)
        val sp = prefs(context)
        val oldPath = sp.getString("local_path_$key", null)
        if (!oldPath.isNullOrBlank()) {
            runCatching { File(oldPath).delete() }
        }
        sp.edit {
            remove("local_path_$key")
            remove("hidden_$key")
        }
        withContext(Dispatchers.Main) {
            hiddenFlags[key] = false
            activeCanvases.remove(key)
            cachedCountVersion++
        }
    }

    /** Oynatıcıda hata veren uzak URL'yi oturum süresince devre dışı bırakır. */
    fun markPlaybackFailed(audio: AudioFile, failedUrl: String) {
        failedUrls.add(failedUrl)
        val key = cacheKey(audio)
        if (activeCanvases[key]?.url == failedUrl) {
            activeCanvases.remove(key)
        }
    }

    /** Kayıtlı tüm çevrim içi Canvas önbelleğini temizler (yerel klipler korunur). */
    fun clearOnlineCache(context: Context) {
        val sp = prefs(context)
        sp.edit {
            sp.all.keys.filter {
                it.startsWith("online_") || it.startsWith("miss_")
            }.forEach(::remove)
        }
        val toRemove = activeCanvases.filterValues { !it.isLocal }.keys.toList()
        toRemove.forEach { activeCanvases.remove(it) }
        failedUrls.clear()
        autoAttemptedSession.clear()
        cachedCountVersion++
    }

    /** Verilen şarkılar arasında yerel veya geçerli çevrim içi klibi hazır olanların sayısını döndürür. */
    fun cachedClipCount(context: Context, songs: List<AudioFile>): Int {
        if (songs.isEmpty()) return 0
        val sp = prefs(context)
        val now = System.currentTimeMillis()
        var count = 0
        for (audio in songs) {
            val key = cacheKey(audio)
            val local = sp.getString("local_path_$key", null)
            if (!local.isNullOrBlank() && File(local).exists()) {
                count++
                continue
            }
            val url = sp.getString("online_url_$key", null)
            val ts = sp.getLong("online_ts_$key", 0L)
            if (!url.isNullOrBlank() && now - ts <= HIT_TTL_MS && CanvasCore.isTrustedRemoteCanvasUrl(url)) {
                count++
            }
        }
        return count
    }

    /**
     * Şarkı için kullanılabilir yerel veya çevrim içi Canvas videosunu döndürür.
     */
    suspend fun resolveForTrack(
        context: Context,
        audio: AudioFile,
        allowOnline: Boolean,
        disableOnMobileData: Boolean,
        forceRefresh: Boolean = false,
    ): ResolvedCanvas? = coroutineScope {
        val key = cacheKey(audio)
        if (isHidden(context, audio)) return@coroutineScope null

        val sp = prefs(context)
        // 1. Özel yerel klip varsa her zaman önceliklidir ve çevrimdışı çalışır.
        val localPath = sp.getString("local_path_$key", null)
        if (!localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (file.exists() && file.length() > 0L) {
                val localUrl = Uri.fromFile(file).toString()
                if (localUrl !in failedUrls) {
                    val localCanvas = ResolvedCanvas(
                        url = localUrl,
                        isLocal = true,
                        isTall = true,
                        source = CanvasSourceKind.LOCAL_FILE,
                    )
                    withContext(Dispatchers.Main) {
                        activeCanvases[key] = localCanvas
                    }
                    return@coroutineScope localCanvas
                }
            } else {
                sp.edit { remove("local_path_$key") }
            }
        }

        if (!allowOnline) return@coroutineScope null
        if (disableOnMobileData && withContext(Dispatchers.IO) { isMeteredNetwork(context) }) {
            return@coroutineScope null
        }

        // 2. Önbellekte geçerli çevrim içi sonuç veya yakın tarihli olumsuz sonuç var mı?
        val now = System.currentTimeMillis()
        val cachedUrl = sp.getString("online_url_$key", null)
        val cachedTs = sp.getLong("online_ts_$key", 0L)
        if (!cachedUrl.isNullOrBlank() &&
            cachedUrl !in failedUrls &&
            now - cachedTs <= HIT_TTL_MS &&
            CanvasCore.isTrustedRemoteCanvasUrl(cachedUrl)
        ) {
            val source = runCatching {
                CanvasSourceKind.valueOf(
                    sp.getString("online_source_$key", CanvasSourceKind.APPLE_MUSIC_MOTION.name)
                        ?: CanvasSourceKind.APPLE_MUSIC_MOTION.name,
                )
            }.getOrDefault(CanvasSourceKind.APPLE_MUSIC_MOTION)
            val cached = ResolvedCanvas(
                url = cachedUrl,
                isLocal = false,
                isTall = sp.getBoolean("online_tall_$key", true),
                source = source,
            )
            withContext(Dispatchers.Main) {
                activeCanvases[key] = cached
            }
            return@coroutineScope cached
        }

        val missTs = sp.getLong("$MISS_KEY_PREFIX$key", 0L)
        if (!forceRefresh && missTs > 0L && now - missTs <= MISS_TTL_MS) {
            return@coroutineScope null
        }

        // 3. Aynı şarkı için eşzamanlı ağ isteklerini tekilleştir.
        val deferred = inFlightLock.withLock {
            inFlight[key] ?: async(Dispatchers.IO) {
                try {
                    val lookup = networkSemaphore.withPermit {
                        SongCanvasProvider.resolveOnlineCanvas(
                            context = context,
                            title = audio.title,
                            artist = audio.artist,
                            album = audio.albumName,
                            durationMs = audio.duration,
                            audioUri = audio.uri,
                        )
                    }
                    val found = lookup.match
                    if (found != null && CanvasCore.isTrustedRemoteCanvasUrl(found.url)) {
                        val canvas = ResolvedCanvas(
                            url = found.url,
                            isLocal = false,
                            isTall = found.isTall,
                            source = found.source,
                        )
                        sp.edit {
                            putString("online_url_$key", canvas.url)
                            putBoolean("online_tall_$key", canvas.isTall)
                            putString("online_source_$key", canvas.source.name)
                            putLong("online_ts_$key", System.currentTimeMillis())
                            remove("$MISS_KEY_PREFIX$key")
                            remove("miss_v2_$key")
                        }
                        canvas
                    } else {
                        if (!lookup.hadTransientError) {
                            sp.edit { putLong("$MISS_KEY_PREFIX$key", System.currentTimeMillis()) }
                        }
                        null
                    }
                } finally {
                    inFlightLock.withLock { inFlight.remove(key) }
                }
            }.also { inFlight[key] = it }
        }

        val result = deferred.await()
        if (result != null && result.url !in failedUrls) {
            withContext(Dispatchers.Main) {
                activeCanvases[key] = result
                cachedCountVersion++
            }
            return@coroutineScope result
        }
        null
    }

    /**
     * Çalan parçanın ve sıradaki ilk 2 parçanın Canvas klibini arka planda önceden
     * çözümler; Wi-Fi üzerindeyken MP4 dosyalarını önbelleğe ısıtır.
     */
    fun prefetchPlayback(
        context: Context,
        current: AudioFile,
        queue: List<AudioFile>,
    ) {
        val appCtx = context.applicationContext
        val stylePrefs = appCtx.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
        val cfg = PlayerStylePreferences.load(stylePrefs)
        if (!cfg.canvasEnabled || !cfg.canvasOnlineEnabled) return

        backgroundScope.launch {
            val upcoming = buildList {
                add(current)
                val idx = queue.indexOfFirst { it.id == current.id }
                if (idx >= 0) {
                    queue.drop(idx + 1).take(2).forEach(::add)
                }
            }.distinctBy { it.id }

            val metered = isMeteredNetwork(appCtx)
            for (track in upcoming) {
                val resolved = resolveForTrack(
                    context = appCtx,
                    audio = track,
                    allowOnline = true,
                    disableOnMobileData = cfg.canvasDisableOnMobileData,
                )
                if (resolved != null && !resolved.isLocal && !metered) {
                    CanvasVideoCache.prefetchMp4(appCtx, resolved.url)
                }
            }
        }
    }

    /**
     * Kitaplık yüklendiğinde Wi-Fi üzerinde önbelleksiz şarkılar için sessizce
     * en fazla [maxItems] adet yeni klip bulur.
     */
    fun autoScanOnLibraryLoad(
        context: Context,
        songs: List<AudioFile>,
        maxItems: Int = 35,
    ) {
        if (songs.isEmpty()) return
        val appCtx = context.applicationContext
        val stylePrefs = appCtx.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
        val cfg = PlayerStylePreferences.load(stylePrefs)
        if (!cfg.canvasEnabled || !cfg.canvasOnlineEnabled || !cfg.canvasAutoScan) return

        backgroundScope.launch {
            if (isScanning || isMeteredNetwork(appCtx)) return@launch
            val pending = filterUncachedTracks(appCtx, songs, includeRetried = false)
                .filter { autoAttemptedSession.add(cacheKey(it)) }
                .take(maxItems)
            for (track in pending) {
                if (!isActive || isScanning || isMeteredNetwork(appCtx)) break
                val found = resolveForTrack(
                    context = appCtx,
                    audio = track,
                    allowOnline = true,
                    disableOnMobileData = true,
                )
                if (found != null && !found.isLocal) {
                    CanvasVideoCache.prefetchMp4(appCtx, found.url)
                }
                delay(120L)
            }
        }
    }

    /**
     * Ayarlardan başlatılan tam kitaplık klip taramasını çalıştırır ve canlı ilerleme raporlar.
     */
    fun startLibraryScan(
        context: Context,
        songs: List<AudioFile>,
        includeRetried: Boolean = false,
    ) {
        if (songs.isEmpty()) return
        val appCtx = context.applicationContext
        scanJob?.cancel()
        scanJob = backgroundScope.launch {
            val stylePrefs = appCtx.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
            val cfg = PlayerStylePreferences.load(stylePrefs)
            val targets = filterUncachedTracks(appCtx, songs, includeRetried = includeRetried)

            withContext(Dispatchers.Main) {
                isScanning = true
                scanDone = 0
                scanTotal = targets.size
                scanFound = 0
            }

            try {
                for (track in targets) {
                    if (!isActive) break
                    val resolved = resolveForTrack(
                        context = appCtx,
                        audio = track,
                        allowOnline = cfg.canvasOnlineEnabled,
                        disableOnMobileData = cfg.canvasDisableOnMobileData,
                        forceRefresh = includeRetried,
                    )
                    val hit = resolved != null && !resolved.isLocal
                    if (resolved != null && !resolved.isLocal && !isMeteredNetwork(appCtx)) {
                        CanvasVideoCache.prefetchMp4(appCtx, resolved.url)
                    }
                    withContext(Dispatchers.Main) {
                        scanDone += 1
                        if (hit) scanFound += 1
                    }
                    delay(100L)
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isScanning = false
                    cachedCountVersion++
                }
            }
        }
    }

    fun cancelLibraryScan() {
        scanJob?.cancel()
        scanJob = null
        isScanning = false
    }

    private fun filterUncachedTracks(
        context: Context,
        songs: List<AudioFile>,
        includeRetried: Boolean,
    ): List<AudioFile> {
        val sp = prefs(context)
        val now = System.currentTimeMillis()
        return songs.filter { audio ->
            val key = cacheKey(audio)
            if (sp.getBoolean("hidden_$key", false)) return@filter false
            val local = sp.getString("local_path_$key", null)
            if (!local.isNullOrBlank() && File(local).exists()) return@filter false
            val url = sp.getString("online_url_$key", null)
            val ts = sp.getLong("online_ts_$key", 0L)
            if (!url.isNullOrBlank() && now - ts <= HIT_TTL_MS && CanvasCore.isTrustedRemoteCanvasUrl(url)) {
                return@filter false
            }
            if (!includeRetried) {
                val missTs = sp.getLong("$MISS_KEY_PREFIX$key", 0L)
                if (missTs > 0L && now - missTs <= MISS_TTL_MS) return@filter false
            }
            true
        }
    }
}

package com.blackstack.beatbox

import androidx.core.graphics.toColorInt
import androidx.core.content.edit
import android.annotation.SuppressLint
import android.content.*
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.StrictMode
import android.provider.MediaStore
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.palette.graphics.Palette
import com.blackstack.beatbox.ui.theme.BeatBoxTheme
import com.blackstack.beatbox.ui.theme.PlayerArtworkColors
import com.blackstack.beatbox.ui.theme.PlayerColorExtractor
import com.blackstack.beatbox.ui.theme.ThemePreferences
import android.util.Log
import kotlinx.coroutines.*
import kotlin.math.sqrt
import kotlin.math.abs
import com.blackstack.beatbox.ui.components.AlbumArtCache
import com.blackstack.beatbox.ui.components.VISUALIZER_BUCKETS
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.ui.BeatBoxApp
import com.blackstack.beatbox.metadata.SongCanvasRepository
import com.blackstack.beatbox.performance.DevicePerformance
import com.blackstack.beatbox.performance.DisplayRefreshRateController
import com.blackstack.beatbox.playback.MediaPlaybackService
import com.blackstack.beatbox.playback.PlaybackErrorState
import com.blackstack.beatbox.i18n.appLanguageOf
import com.blackstack.beatbox.playback.trimImageCaches
import com.blackstack.beatbox.ui.components.UpdateDialog
import com.blackstack.beatbox.ui.components.UpdateErrorDialog
import com.blackstack.beatbox.updates.UpdateChecker
import com.blackstack.beatbox.updates.UpdateInfo
import com.blackstack.beatbox.updates.UpdateInstaller

class MainActivity : ComponentActivity(), SensorEventListener {
    var musicService: MediaPlaybackService? = null
    private var serviceBound = false
    // Thread-safe state management
    var currentAudio = mutableStateOf<AudioFile?>(null)
    var isPlaying = mutableStateOf(false)
    /** GitHub'daki update.json yeni sürüm bildirdiğinde dolar. */
    var pendingUpdate by mutableStateOf<UpdateInfo?>(null)
    /** İndirme/kurulum hatası; doluysa neden açık bir diyalogla gösterilir. */
    var updateError by mutableStateOf<String?>(null)
    /** Aynı anda birden fazla güncelleme isteği gitmesini engeller. */
    private var updateCheckRunning = false

    // Constants for shake detection
    private companion object {
        private const val SHAKE_THRESHOLD = 51f
        private const val SHAKE_DELAY_MS = 3000L
        private const val AUTO_UPDATE_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
        private const val FADE_STEP = 0.05f
        private const val FADE_DELAY_MS = 1500L
        private const val DELETE_REQUEST_CODE = 1001
        private const val TAG_EDIT_REQUEST_CODE = 1002
        private val EMPTY_VISUALIZER_BUCKETS = FloatArray(VISUALIZER_BUCKETS)
    }
    
    var onSongComplete: (() -> Unit)? = null
    var onNaturalSongEnd: (() -> Unit)? = null
    var uiActionPlayNext: (() -> Unit)? = null
    var uiActionPlayPrev: (() -> Unit)? = null
    var uiActionPlayPause: (() -> Unit)? = null
    private var lastQueue: List<AudioFile> = emptyList()
    private var lastShuffle: Boolean = false
    private var lastRepeatMode: Int = 0
    /** Etiket düzenleme sonrası kitaplık yenilenmesi için sayaç. */
    var libraryRefreshTick by mutableIntStateOf(0)
    /** Kullanıcı onayı bekleyen etiket düzenlemesi. */
    private var pendingTagEdit: PendingTagEdit? = null
    lateinit var prefs: SharedPreferences
    private val recordAudioLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            android.util.Log.d("MainActivity", "RECORD_AUDIO izni verildi, Visualizer kuruluyor...")
            musicService?.setupEQ()
        } else {
            android.util.Log.w("MainActivity", "RECORD_AUDIO izni reddedildi, Visualizer calismayacak.")
        }
    }
    var sleepTimerMinutes by mutableIntStateOf(0)
    var sleepTimerSeconds by mutableIntStateOf(0)
    /** Uyku zamanlayıcısı başladığındaki toplam saniye; halka ilerlemesi için. */
    var sleepTimerTotalSeconds by mutableIntStateOf(0)
    /** Bu şarkı doğal olarak bitince çalmayı duraklatır. */
    var sleepAfterCurrentSong by mutableStateOf(false)
    @Volatile var isSleepTimerRunning = false

    fun startSleepTimerMinutes(minutes: Int) {
        sleepAfterCurrentSong = false
        musicService?.skipCrossfadeOnCurrentEnd = false
        sleepTimerMinutes = minutes
        sleepTimerSeconds = 0
        sleepTimerTotalSeconds = minutes * 60
        isSleepTimerRunning = true
    }

    fun startSleepAfterCurrentSong() {
        isSleepTimerRunning = false
        sleepTimerMinutes = 0
        sleepTimerSeconds = 0
        sleepTimerTotalSeconds = 0
        sleepAfterCurrentSong = true
        musicService?.skipCrossfadeOnCurrentEnd = true
    }

    fun cancelSleepTimer() {
        fadeJob?.cancel()
        isSleepTimerRunning = false
        sleepTimerMinutes = 0
        sleepTimerSeconds = 0
        sleepTimerTotalSeconds = 0
        sleepAfterCurrentSong = false
        musicService?.skipCrossfadeOnCurrentEnd = false
    }
    private var fadeJob: Job? = null
    private var sleepTimerJob: Job? = null
    private lateinit var sensorManager: SensorManager
    private var sensorRegistered = false
    private var shakeToShuffleEnabled = true
    private var activityResumed = false
    private var isActivityForeground by mutableStateOf(true)
    private var displayManager: DisplayManager? = null
    private val mediaWatchHandler = Handler(Looper.getMainLooper())
    private val mediaWatchRefreshRunnable = Runnable { libraryRefreshTick++ }
    private val mediaStoreObserver = object : android.database.ContentObserver(mediaWatchHandler) {
        override fun onChange(selfChange: Boolean) {
            if (!::prefs.isInitialized || !prefs.getBoolean("smart_folder_watcher", true)) return
            mediaWatchHandler.removeCallbacks(mediaWatchRefreshRunnable)
            mediaWatchHandler.postDelayed(mediaWatchRefreshRunnable, 1_500L)
        }
    }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            applyHighRefreshRate()
        }
    }
    private val prefsChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
        when (key) {
            "shake_to_shuffle" -> {
                shakeToShuffleEnabled = sp.getBoolean("shake_to_shuffle", true)
                updateShakeSensorRegistration()
            }
            "performance_mode_override", "performance_mode" -> {
                applyHighRefreshRate()
            }
        }
    }

    private fun applyHighRefreshRate() {
        DisplayRefreshRateController.apply(
            activity = this,
            highRefreshEnabled = !DevicePerformance.isEnabled(this),
        )
    }
    private var acceleration = 10f
    private var currentAcceleration = SensorManager.GRAVITY_EARTH
    private var lastAcceleration = SensorManager.GRAVITY_EARTH
    private var lastShakeTime = 0L

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            musicService = (service as MediaPlaybackService.MusicBinder).getService()
            serviceBound = true
            // Son seçilen hız, EQ/DSP ve uzamsal ses profili uygulama açılışında geri yüklenir.
            musicService?.setSpeed(prefs.getFloat("playback_speed", 1f))
            musicService?.applyDspConfig(loadDspConfig())
            musicService?.applySpatialConfig(loadSpatialConfig())
            musicService?.onAutoEqApplied = { deviceName, config ->
                runOnUiThread {
                    val strings = Strings(com.blackstack.beatbox.i18n.appLanguageOf(this@MainActivity))
                    android.widget.Toast.makeText(
                        this@MainActivity,
                        "${strings.get("eq_device_profile")}: $deviceName (${strings.getEQPresetLabel(config.preset)})",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            // Sync Initial State
            currentAudio.value = musicService?.currentAudio
            isPlaying.value = musicService?.isPlaying() == true
            publishWidgetState()

            musicService?.setUiForeground(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
            musicService?.onSongComplete = { onSongComplete?.invoke() }
            musicService?.onNaturalSongEnd = { onNaturalSongEnd?.invoke() }
            if (lastQueue.isNotEmpty()) {
                musicService?.setQueue(lastQueue, lastShuffle, lastRepeatMode)
            }
            musicService?.skipCrossfadeOnCurrentEnd = sleepAfterCurrentSong
            musicService?.onPlaybackError = { audio, message ->
                runOnUiThread { PlaybackErrorState.report(audio.id, message) }
            }
            musicService?.onPrevRequested = { uiActionPlayPrev?.invoke() }
            musicService?.onPlaybackStateChanged = {
                isPlaying.value = it
                publishWidgetState()
            }
            musicService?.onAudioChanged = {
                currentAudio.value = it
                publishWidgetState()
                // Şarkı gerçekten hazırlanıp çalmaya başladı: eski uyarı kalmasın.
                PlaybackErrorState.clear()
            }

            // RECORD_AUDIO izni - Visualizer icin gereklidir
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    musicService?.setupEQ()
                } else {
                    recordAudioLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                }
            }
        }
        override fun onServiceDisconnected(name: ComponentName?) { serviceBound = false; isPlaying.value = false }
    }

    fun deleteSong(audio: AudioFile): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Android 11+ (API 30+) - Use MediaStore API with user permission
                val uris = listOf(audio.uri)
                val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
                
                // This will show system dialog to user for confirmation
                try {
                    startIntentSenderForResult(
                        pendingIntent.intentSender,
                        DELETE_REQUEST_CODE,
                        null, 0, 0, 0, null
                    )
                    // Return true - actual deletion happens in onActivityResult
                    true
                } catch (e: Exception) {
                    e.printStackTrace()
                    false
                }
            } else {
                // Android 10 and below - Direct deletion
                val rows = contentResolver.delete(audio.uri, null, null)
                if (rows > 0) {
                    // Remove from favorites if exists
                    val f = getFavorites().toMutableSet()
                    if (f.contains(audio.id.toString())) {
                        f.remove(audio.id.toString())
                        prefs.edit { putStringSet("favorite_ids", f) }
                    }
                    true
                } else false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val msg = throwable.message ?: ""
            if (msg.contains("ACTION_HOVER_EXIT") || (msg.contains("MotionEvent") && msg.contains("hover"))) {
                Log.e("UncaughtException", "Suppressed Compose hover exit framework bug", throwable)
            } else {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
        
        // StrictMode: In debug builds, log VM leaks without hiding ANRs by permitting network on main thread
        if (BuildConfig.DEBUG) {
            try {
                StrictMode.setVmPolicy(
                    StrictMode.VmPolicy.Builder()
                        .detectLeakedClosableObjects()
                        .penaltyLog()
                        .build()
                )
            } catch (e: Exception) {
                // Ignore if StrictMode configuration fails
            }
        }
        
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()

        prefs = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
        shakeToShuffleEnabled = prefs.getBoolean("shake_to_shuffle", true)
        prefs.registerOnSharedPreferenceChangeListener(prefsChangeListener)
        displayManager = (getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)?.also { dm ->
            dm.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        }
        runCatching {
            contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaStoreObserver,
            )
        }
        applyHighRefreshRate()
        // Eski sürümlerin bıraktığı çevrim içi parça kayıtları artık kullanılmıyor.
        if (prefs.contains("online_tracks_v1")) prefs.edit { remove("online_tracks_v1") }
        if (prefs.getBoolean("keep_screen_on", false)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        Intent(this, MediaPlaybackService::class.java).also { intent ->
            bindService(intent, serviceConnection, BIND_AUTO_CREATE)
        }

        // RECORD_AUDIO izni kaydini onServiceConnected icinde yapiliyor

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        // İvmeölçer yalnızca uygulama öndeyken ve ayar açıkken dinlenir (onResume/onPause).
        
        // Start sleep timer with proper lifecycle management
        startSleepTimer()
        
        setContent { BeatBoxRoot() }

        checkForUpdates()
    }

    /**
     * Uygulama her öne geldiğinde GitHub'daki update.json okunur. Diyalog her
     * sürüm için yalnızca bir kez gösterilir: sürüm numarası gösterilirken
     * `update_notified_version` anahtarına yazılır, böylece açılışta tekrar
     * açılmaz. "Sonra" ile atlanan sürüm ayrıca `update_skipped_version`
     * anahtarında tutulur (eski kurulumlar için).
     */
    private fun checkForUpdates() {
        if (updateCheckRunning || pendingUpdate != null || updateError != null) return
        val now = System.currentTimeMillis()
        val lastCheck = prefs.getLong("update_last_auto_check_ms", 0L)
        if (now - lastCheck < AUTO_UPDATE_CHECK_INTERVAL_MS) return
        updateCheckRunning = true
        lifecycleScope.launch {
            val result = UpdateChecker.check()
            updateCheckRunning = false
            when (result) {
                UpdateChecker.CheckResult.PendingRelease,
                UpdateChecker.CheckResult.Failed -> {
                    // Henüz yayında olmayan sürüm veya geçici ağ hatası: 5 dk sonra yeniden dene.
                    prefs.edit {
                        putLong("update_last_auto_check_ms", now - AUTO_UPDATE_CHECK_INTERVAL_MS + 5L * 60L * 1000L)
                    }
                }
                UpdateChecker.CheckResult.UpToDate -> {
                    prefs.edit { putLong("update_last_auto_check_ms", now) }
                }
                is UpdateChecker.CheckResult.Available -> {
                    prefs.edit { putLong("update_last_auto_check_ms", now) }
                    val info = result.info
                    if (!UpdateChecker.isNewer(info)) return@launch
                    // Bu sürüm daha önce bildirildi: diyalog yeniden açılmaz.
                    if (info.versionCode <= prefs.getInt("update_notified_version", 0)) return@launch
                    if (info.versionCode == prefs.getInt("update_skipped_version", 0)) return@launch
                    prefs.edit { putInt("update_notified_version", info.versionCode) }
                    pendingUpdate = info
                }
            }
        }
    }

    /**
     * Ayarlar > Güncellemeyi kontrol et: kullanıcı bekliyorken sonuç hemen
     * bildirilir; "Sonra" ile atlanmış sürüm de yeniden gösterilir.
     */
    fun checkForUpdatesManually() {
        if (updateCheckRunning) return
        updateCheckRunning = true
        lifecycleScope.launch {
            val result = UpdateChecker.check()
            updateCheckRunning = false
            when (result) {
                is UpdateChecker.CheckResult.Available -> {
                    prefs.edit {
                        remove("update_skipped_version")
                        // Elle kontrol edilen sürüm de bildirilmiş sayılır.
                        putInt("update_notified_version", result.info.versionCode)
                    }
                    updateError = null
                    pendingUpdate = result.info
                }
                UpdateChecker.CheckResult.UpToDate,
                UpdateChecker.CheckResult.PendingRelease ->
                    Toast.makeText(
                        this@MainActivity,
                        Strings(appLanguageOf(this@MainActivity)).get("update_up_to_date"),
                        Toast.LENGTH_SHORT
                    ).show()
                UpdateChecker.CheckResult.Failed ->
                    Toast.makeText(
                        this@MainActivity,
                        Strings(appLanguageOf(this@MainActivity)).get("update_check_failed"),
                        Toast.LENGTH_LONG
                    ).show()
            }
        }
    }

    private fun skipUpdate(info: UpdateInfo) {
        pendingUpdate = null
        UpdateInstaller.clearPendingPermissionUpdate(this)
        prefs.edit {
            putInt("update_skipped_version", info.versionCode)
            putInt("update_notified_version", info.versionCode)
        }
    }

    /** İndirme başladığında sürümü işaretler; diyalog bir daha açılmaz. */
    private fun markUpdateDownloaded(info: UpdateInfo) {
        prefs.edit { putInt("update_notified_version", info.versionCode) }
    }

    private fun resetUpdateNotifiedIfFailed() {
        if (prefs.getInt("update_notified_version", 0) > BuildConfig.VERSION_CODE) {
            prefs.edit { putInt("update_notified_version", BuildConfig.VERSION_CODE) }
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit { putBoolean("keep_screen_on", enabled) }
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun startSleepTimer() {
        sleepTimerJob?.cancel() // Cancel any existing timer
        sleepTimerJob = lifecycleScope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(1000) // 1 second interval
                
                if (isSleepTimerRunning) {
                    var timerFinished = false
                    withContext(Dispatchers.Main) {
                        if (sleepTimerMinutes > 0 || sleepTimerSeconds > 0) {
                            if (sleepTimerSeconds > 0) {
                                sleepTimerSeconds--
                            } else if (sleepTimerMinutes > 0) {
                                sleepTimerMinutes--
                                sleepTimerSeconds = 59
                            }
                            if (sleepTimerMinutes <= 0 && sleepTimerSeconds <= 0) {
                                timerFinished = true
                            }
                        }
                    }
                    
                    if (timerFinished) {
                        fadeJob?.cancel()
                        fadeJob = launch(Dispatchers.Main) { // Fade on Main thread for UI updates
                            var v = 1f
                            while (v > 0 && isActive) { 
                                v -= FADE_STEP
                                musicService?.setVolume(v.coerceAtLeast(0f))
                                delay(FADE_DELAY_MS) 
                            }
                            if (isActive) {
                                pauseAudio(null)
                                musicService?.setVolume(1f)
                                isSleepTimerRunning = false
                                sleepTimerTotalSeconds = 0
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (shakeToShuffleEnabled &&
            event?.sensor?.type == Sensor.TYPE_ACCELEROMETER && 
            event.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) {
            val x = event.values[0]; val y = event.values[1]; val z = event.values[2]
            lastAcceleration = currentAcceleration
            currentAcceleration = sqrt(x * x + y * y + z * z)
            acceleration = acceleration * 0.9f + abs(currentAcceleration - lastAcceleration)
            if (acceleration > SHAKE_THRESHOLD) {
                val now = System.currentTimeMillis()
                if (now - lastShakeTime > SHAKE_DELAY_MS) {
                    lastShakeTime = now
                    uiActionPlayNext?.invoke()
                    lifecycleScope.launch(Dispatchers.Main) {
                        val l = try { 
                            AppLanguage.valueOf(prefs.getString("app_lang", "TR") ?: "TR") 
                        } catch(e: Exception) { 
                            AppLanguage.TR 
                        }
                        Toast.makeText(this@MainActivity, Strings(l).get("shake_toast"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    @Composable
    private fun BeatBoxRoot() {
        // Visualizer verisi kararlı bir kapsayıcıda tutulur. Değerler her turda
        // yalnızca çizen bileşenleri geçersiz kılar; daha önce `FloatArray`
        // parametresi olarak tüm ağaca geçtiği için çalma sırasında bütün ekran
        // saniyede sekiz kez yeniden compose ediliyordu.
        val visualizerState = remember { VisualizerState() }
        // Görselleştirici verisi yalnızca çizen bileşenleri geçersiz kılar ama
        // zayıf cihazda 8 FPS bile yeterli kare bütçesi bırakmaz; kısılmış
        // modda ~3 FPS'te güncellenir.
        val performanceMode = com.blackstack.beatbox.ui.theme.rememberPerformanceMode()

        // Foreground-only polling: skips identical FFT sequences and stops completely when backgrounded.
        LaunchedEffect(isPlaying.value, performanceMode, isActivityForeground) {
            if (isPlaying.value && isActivityForeground) {
                withContext(Dispatchers.Default) {
                    var lastSeq = -1L
                    while (isActive && isPlaying.value && isActivityForeground) {
                        try {
                            val svc = musicService
                            if (svc != null) {
                                val seq = svc.getVisualizerFrameSeq()
                                if (seq != lastSeq) {
                                    lastSeq = seq
                                    visualizerState.update(
                                        level = svc.getCurrentLevel(),
                                        waveform = svc.getCurrentWaveform(),
                                        peaks = svc.getCurrentPeaks(),
                                        beatPulse = svc.getCurrentBeatPulse(),
                                        estimatedBpm = svc.getEstimatedBpm(),
                                    )
                                }
                            } else if (lastSeq != -2L) {
                                lastSeq = -2L
                                visualizerState.update(0f, EMPTY_VISUALIZER_BUCKETS, EMPTY_VISUALIZER_BUCKETS, 0f, 0)
                            }
                        } catch (_: Exception) {
                            // Ignore transient binder/service states silently
                        }
                        delay(if (performanceMode) 280L else 33L)
                    }
                }
            } else {
                visualizerState.reset()
            }
        }

        var themeConfig by remember { mutableStateOf(ThemePreferences.load(prefs)) }
        
        // Detect system language and set as default
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val systemLang = remember(configuration) {
            val systemLocale = configuration.locales[0].language
            
            // Map system language to AppLanguage
            when (systemLocale.lowercase()) {
                "tr" -> AppLanguage.TR
                "en" -> AppLanguage.EN
                "es" -> AppLanguage.ES
                "fr" -> AppLanguage.FR
                "de" -> AppLanguage.DE
                "it" -> AppLanguage.IT
                "pt" -> AppLanguage.PT
                "ru" -> AppLanguage.RU
                "ja" -> AppLanguage.JA
                "zh" -> AppLanguage.ZH
                "ar" -> AppLanguage.AR
                "ko" -> AppLanguage.KO
                else -> AppLanguage.EN // Default to English if language not supported
            }
        }
        
        var lang by remember { 
            mutableStateOf(
                try { 
                    val savedLang = prefs.getString("app_lang", null)
                    if (savedLang != null) {
                        AppLanguage.valueOf(savedLang)
                    } else {
                        // First launch - use system language
                        systemLang
                    }
                } catch (e: Exception) { 
                    systemLang
                }
            )
        }
        val s = remember(lang) { Strings(lang) }
        val view = LocalView.current
        val systemDarkTheme = androidx.compose.foundation.isSystemInDarkTheme()
        val darkTheme = themeConfig.isDark(systemDarkTheme)
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as android.app.Activity).window
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
        val currAudio by currentAudio
        var artworkColors by remember { mutableStateOf<PlayerArtworkColors?>(null) }

        LaunchedEffect(
            currAudio?.id,
            themeConfig.materialYou,
            themeConfig.dynamicTheme
        ) {
            val audio = currAudio
            // Albüm rengi yalnızca dinamik renk açıkken tohum olarak kullanılır.
            // Kapalıyken her şarkıda Palette çalıştırmak boşa CPU harcar.
            if (audio == null || !themeConfig.materialYou || !themeConfig.dynamicTheme) {
                artworkColors = null
                return@LaunchedEffect
            }
            withContext(Dispatchers.IO) {
                try {
                    AlbumArtCache.bitmapCache.get(audio.id)?.let { bmp ->
                        val palette = Palette.from(bmp).generate()
                        val dom = palette.getDominantColor("#00E5FF".toColorInt())
                        val colors = PlayerColorExtractor.extractColors(
                            bitmap = bmp,
                            fallbackColor = Color(dom),
                            dominantOverride = Color(dom)
                        )
                        withContext(Dispatchers.Main) {
                            artworkColors = colors
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        val layoutDirection = if (lang == AppLanguage.AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        SideEffect {
            window.decorView.layoutDirection = layoutDirection
        }

        BeatBoxTheme(
            config = themeConfig,
            artworkSeedColor = if (themeConfig.materialYou && themeConfig.dynamicTheme) {
                artworkColors?.dominant
            } else {
                null
            }
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                BeatBoxApp(this@MainActivity, themeConfig, s, lang, visualizerState,
                    { themeConfig = it; ThemePreferences.save(prefs, it) },
                    { lang = it; prefs.edit { putString("app_lang", it.name) } })

                val update = pendingUpdate
                if (update != null) {
                    UpdateDialog(
                        info = update,
                        currentVersionName = BuildConfig.VERSION_NAME,
                        strings = s,
                        onDownload = {
                            pendingUpdate = null
                            // İndirme sıraya alınırsa sürüm işaretlenir; bilinmeyen kaynak iznine
                            // yönlendirildiyse geri dönüşte indirme otomatik devam eder.
                            val started = UpdateInstaller.downloadAndInstall(
                                activity = this@MainActivity,
                                info = update,
                                isForeground = { activityResumed },
                            ) { message ->
                                resetUpdateNotifiedIfFailed()
                                updateError = message
                            }
                            if (started) {
                                markUpdateDownloaded(update)
                            }
                        },
                        onDismiss = { skipUpdate(update) },
                    )
                }

                val error = updateError
                if (error != null) {
                    UpdateErrorDialog(
                        message = error,
                        strings = s,
                        onDismiss = { updateError = null },
                    )
                }
            }
        }
    }

    private fun promotePlaybackServiceForeground() {
        val serviceIntent = Intent(this, MediaPlaybackService::class.java).apply {
            action = MediaPlaybackService.ACTION_KEEP_ALIVE
        }
        try {
            androidx.core.content.ContextCompat.startForegroundService(this, serviceIntent)
        } catch (e: Exception) {
            Log.w("MainActivity", "startForegroundService failed: ${e.message}")
        }
    }

    /** [startPositionMs] verilirse şarkı o konumdan başlar (devam kartı). */
    fun playAudio(audio: AudioFile, startPositionMs: Int = 0, restartIfSame: Boolean = false) {
        // Yeni parça denenirken önceki şarkının hata işareti kapakta kalmaz.
        PlaybackErrorState.clear()
        android.util.Log.d("MainActivity", "playAudio called for: ${audio.title}")
        android.util.Log.d("MainActivity", "musicService is null: ${musicService == null}")
        android.util.Log.d("MainActivity", "serviceBound: $serviceBound")
        // Android 14–16'da servisin arka plandan silinmemesi için ön plandaki
        // Activity üzerinden startForegroundService() ile başlatılmış duruma geçir.
        promotePlaybackServiceForeground()
        musicService?.play(audio, prefs.getBoolean("crossfade_enabled", true), startPositionMs, restartIfSame)
        SongCanvasRepository.prefetchPlayback(applicationContext, audio, lastQueue)
    }

    /** İki yerel şarkıyı eş-zamanlı karıştırır. Başarısızsa "Yapılamaz" nedeni döner. */
    fun pauseAudio(audio: AudioFile?) { musicService?.pause() }
    fun resumeAudio(audio: AudioFile?) {
        promotePlaybackServiceForeground()
        musicService?.resume()
    }
    fun syncPlaybackQueue(queue: List<AudioFile>, shuffle: Boolean, repeatMode: Int) {
        if (queue.isEmpty()) return
        lastQueue = queue
        lastShuffle = shuffle
        lastRepeatMode = repeatMode
        musicService?.setQueue(queue, shuffle, repeatMode)
    }
    fun seekTo(position: Int) { musicService?.seekTo(position) }
    fun getCurrentPosition(): Int = musicService?.getCurrentPosition() ?: 0
    fun getDuration(): Int = musicService?.getDuration() ?: 0
    fun isPlaying(): Boolean = musicService?.isPlaying() == true
    fun setEQPreset(preset: EQPreset) {
        val next = loadDspConfig().copy(preset = preset)
        applyDspConfig(next)
    }
    fun setReplayGainEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("replay_gain_enabled", enabled) }
        musicService?.setReplayGainEnabled(enabled)
    }
    fun loadDspConfig(): com.blackstack.beatbox.audio.AudioDspConfig {
        val raw = prefs.getString("audio_dsp_config_v2", null)
        com.blackstack.beatbox.audio.EqualizerMath.decodeConfig(raw)?.let { return it }
        val legacyPreset = runCatching {
            EQPreset.valueOf(prefs.getString("eq_preset", EQPreset.NONE.name) ?: EQPreset.NONE.name)
        }.getOrDefault(EQPreset.NONE)
        val upgradedBands = com.blackstack.beatbox.audio.EqualizerMath.upgradeLegacyThreeBandToTen(
            prefs.getFloat("eq_custom_low", 0f),
            prefs.getFloat("eq_custom_mid", 0f),
            prefs.getFloat("eq_custom_high", 0f),
        )
        return com.blackstack.beatbox.audio.AudioDspConfig(
            preset = legacyPreset,
            bandsDb = upgradedBands.toList(),
        ).sanitized()
    }
    fun applyDspConfig(config: com.blackstack.beatbox.audio.AudioDspConfig) {
        val safe = config.sanitized()
        prefs.edit {
            putString("eq_preset", safe.preset.name)
            putString("audio_dsp_config_v2", com.blackstack.beatbox.audio.EqualizerMath.encodeConfig(safe))
        }
        musicService?.applyDspConfig(safe)
    }
    fun getActiveOutputDevice(strings: Strings): com.blackstack.beatbox.playback.OutputDeviceDescriptor =
        com.blackstack.beatbox.playback.AudioDeviceProfileStore.detectActiveOutputDevice(this, strings)
    fun hasDeviceEqProfile(deviceKey: String): Boolean =
        com.blackstack.beatbox.playback.AudioDeviceProfileStore.hasProfile(this, deviceKey)
    fun saveDeviceEqProfile(deviceKey: String, config: com.blackstack.beatbox.audio.AudioDspConfig) {
        com.blackstack.beatbox.playback.AudioDeviceProfileStore.saveProfile(this, deviceKey, config)
    }
    fun isAutoEqEnabled(): Boolean =
        com.blackstack.beatbox.playback.AudioDeviceProfileStore.isAutoEqEnabled(this)
    fun setAutoEqEnabled(enabled: Boolean) {
        com.blackstack.beatbox.playback.AudioDeviceProfileStore.setAutoEqEnabled(this, enabled)
    }
    fun setCustomEQGains(lowDb: Float, midDb: Float, highDb: Float) {
        val bands = com.blackstack.beatbox.audio.EqualizerMath.upgradeLegacyThreeBandToTen(lowDb, midDb, highDb)
        prefs.edit {
            putFloat("eq_custom_low", lowDb)
            putFloat("eq_custom_mid", midDb)
            putFloat("eq_custom_high", highDb)
        }
        applyDspConfig(loadDspConfig().copy(preset = EQPreset.CUSTOM, bandsDb = bands.toList()))
    }
    fun loadCustomEQGains(): Triple<Float, Float, Float> = Triple(
        prefs.getFloat("eq_custom_low", 0f),
        prefs.getFloat("eq_custom_mid", 0f),
        prefs.getFloat("eq_custom_high", 0f),
    )
    fun getCurrentEQPreset(): EQPreset = musicService?.currentPreset ?: runCatching {
        EQPreset.valueOf(prefs.getString("eq_preset", EQPreset.NONE.name) ?: EQPreset.NONE.name)
    }.getOrDefault(EQPreset.NONE)
    fun setPlaybackSpeed(speed: Float) {
        musicService?.setSpeed(speed)
        prefs.edit { putFloat("playback_speed", speed) }
    }

    fun loadSpatialConfig(): com.blackstack.beatbox.audio.SpatialAudioConfig =
        com.blackstack.beatbox.audio.SpatialAudioConfig(
            reverb = com.blackstack.beatbox.audio.ReverbEnvironment.fromName(
                prefs.getString("spatial_reverb_preset", null)
            ),
            monoAudio = prefs.getBoolean("mono_audio_enabled", false),
            nightModeDrc = prefs.getBoolean("night_drc_enabled", false),
        )
    fun applySpatialConfig(config: com.blackstack.beatbox.audio.SpatialAudioConfig) {
        prefs.edit {
            putString("spatial_reverb_preset", config.reverb.name)
            putBoolean("mono_audio_enabled", config.monoAudio)
            putBoolean("night_drc_enabled", config.nightModeDrc)
        }
        musicService?.applySpatialConfig(config)
    }

    /** Ana ekran aracına çalan şarkı bilgisini (kapak, favori, ilerleme) yayınlar. */
    private fun publishWidgetState() {
        val a = currentAudio.value
        val dur = getDuration()
        val pos = getCurrentPosition()
        val permille = if (dur > 0) ((pos.toFloat() / dur) * 1000f).toInt().coerceIn(0, 1000) else 0
        val art = a?.let { com.blackstack.beatbox.playback.bitmapCache.get(it.id) }
        val fav = a != null && getFavorites().contains(a.id.toString())
        com.blackstack.beatbox.widget.BeatBoxWidgetProvider.publishState(
            context = this,
            title = a?.title,
            artist = a?.artist,
            playing = isPlaying.value,
            albumArt = art,
            isFavorite = fav,
            progressPermille = permille,
        )
    }

    /** Şarkı puanı (0 = puan yok, 1-5 yıldız). */
    fun getSongRating(songId: Long): Int =
        com.blackstack.beatbox.library.SongRatings.get(prefs, songId)

    /** Puanı kaydeder; [ratingsVersion] artar, ekranlar kendini yeniler. */
    var ratingsVersion by mutableIntStateOf(0)
    fun setSongRating(songId: Long, rating: Int) {
        com.blackstack.beatbox.library.SongRatings.set(prefs, songId, rating)
        ratingsVersion++
    }

    /**
     * Şarkı etiketlerini MediaStore üzerinden günceller.
     *
     * Android 11+ başka uygulamaların dosyalarını değiştirmek için kullanıcı
     * onayı ister; onay penceresi açılır ve sonuç [onActivityResult] içinde
     * işlenir. Eski sürümlerde doğrudan güncellenir.
     */
    fun updateSongTags(
        audio: AudioFile,
        title: String,
        artist: String,
        album: String,
        onResult: (Boolean) -> Unit
    ) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        val cleanAlbum = album.trim()
        if (cleanTitle.isEmpty()) {
            onResult(false)
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, cleanTitle)
            put(MediaStore.Audio.Media.ARTIST, cleanArtist.ifEmpty { MediaStore.UNKNOWN_STRING })
            if (cleanAlbum.isNotEmpty()) put(MediaStore.Audio.Media.ALBUM, cleanAlbum)
        }
        try {
            contentResolver.update(audio.uri, values, null, null)
            libraryRefreshTick++
            onResult(true)
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    pendingTagEdit = PendingTagEdit(audio, values, onResult)
                    val request = MediaStore.createWriteRequest(contentResolver, listOf(audio.uri))
                    startIntentSenderForResult(
                        request.intentSender,
                        TAG_EDIT_REQUEST_CODE,
                        null, 0, 0, 0, null
                    )
                } catch (ex: Exception) {
                    pendingTagEdit = null
                    onResult(false)
                }
            } else {
                onResult(false)
            }
        } catch (e: Exception) {
            onResult(false)
        }
    }
    fun toggleFavorite(audioId: Long) {
        val favs = getFavorites().toMutableSet()
        if (favs.contains(audioId.toString())) favs.remove(audioId.toString()) else favs.add(audioId.toString())
        prefs.edit { putStringSet("favorite_ids", favs) }
    }
    fun getFavorites(): Set<String> = prefs.getStringSet("favorite_ids", emptySet()) ?: emptySet()
    fun isFavorite(audioId: Long): Boolean = getFavorites().contains(audioId.toString())
    fun saveSelectedFolders(folders: Set<String>) { prefs.edit { putStringSet("selected_folders", folders) } }
    fun loadSelectedFolders(): Set<String> = prefs.getStringSet("selected_folders", emptySet()) ?: emptySet()
    fun loadMinDurationSetting(): Int = prefs.getInt("min_duration", 30)
    fun savePlaylists(playlists: List<Playlist>) {
        try {
            val jsonArray = org.json.JSONArray()
            for (p in playlists) {
                val obj = org.json.JSONObject()
                obj.put("id", p.id)
                obj.put("name", p.name)
                obj.put("isSmart", p.isSmart)
                obj.put("isArtistPlaylist", p.isArtistPlaylist)
                if (p.artistName != null) {
                    obj.put("artistName", p.artistName)
                }
                val songIdsArray = org.json.JSONArray()
                for (id in p.songIds) {
                    songIdsArray.put(id)
                }
                obj.put("songIds", songIdsArray)
                jsonArray.put(obj)
            }
            prefs.edit { putString("playlists_v3", jsonArray.toString(), ) }
        } catch (e: Exception) {
            android.util.Log.e("PlaylistSave", "Error saving playlists", e)
        }
    }
    
    fun loadPlaylists(): List<Playlist> {
        return try {
            val v3Str = prefs.getString("playlists_v3", null)
            if (!v3Str.isNullOrEmpty()) {
                val jsonArray = org.json.JSONArray(v3Str)
                val list = mutableListOf<Playlist>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val id = obj.optString("id", java.util.UUID.randomUUID().toString())
                    val name = obj.optString("name", "")
                    val isSmart = obj.optBoolean("isSmart", false)
                    val isArtistPlaylist = obj.optBoolean("isArtistPlaylist", false)
                    val artistName = if (obj.has("artistName")) obj.optString("artistName").ifBlank { null } else null
                    val songIdsArray = obj.optJSONArray("songIds")
                    val songIds = mutableListOf<Long>()
                    if (songIdsArray != null) {
                        for (j in 0 until songIdsArray.length()) {
                            songIds.add(songIdsArray.getLong(j))
                        }
                    }
                    list.add(Playlist(name, id, songIds, isSmart, isArtistPlaylist, artistName))
                }
                return list
            }

            // Fallback to legacy playlists_v2 delimiter format
            val playlistsStr = prefs.getString("playlists_v2", "") ?: ""
            if (playlistsStr.isEmpty()) return emptyList()
            
            playlistsStr.split("|||").mapNotNull { playlistStr ->
                try {
                    val parts = playlistStr.split("::")
                    if (parts.size >= 4) {
                        val id = parts[0]
                        val name = parts[1]
                        val isSmart = parts[2].toBooleanStrictOrNull() ?: false
                        val songIds = if (parts[3].isEmpty()) {
                            mutableListOf()
                        } else {
                            parts[3].split(",").mapNotNull { idStr ->
                                idStr.toLongOrNull()
                            }.toMutableList()
                        }
                        val isArtistPlaylist = parts.getOrNull(4)?.toBooleanStrictOrNull() ?: false
                        val artistName = parts.getOrNull(5)?.ifBlank { null }
                        Playlist(name, id, songIds, isSmart, isArtistPlaylist, artistName)
                    } else {
                        android.util.Log.w("PlaylistLoad", "Invalid playlist format: $playlistStr")
                        null
                    }
                } catch (e: Exception) {
                    android.util.Log.w("PlaylistLoad", "Error parsing playlist: $playlistStr", e)
                    null
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("PlaylistLoad", "Error loading playlists", e)
            emptyList()
        }
    }
    private fun updateShakeSensorRegistration() {
        val shouldListen = activityResumed && shakeToShuffleEnabled
        if (shouldListen && !sensorRegistered) {
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensor ->
                sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                sensorRegistered = true
            }
        } else if (!shouldListen && sensorRegistered) {
            try {
                sensorManager.unregisterListener(this)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            sensorRegistered = false
        }
    }

    override fun onPause() {
        super.onPause()
        activityResumed = false
        isActivityForeground = false
        updateShakeSensorRegistration()
        // Pause visualizer to save battery when app is in background
        musicService?.setUiForeground(false)
    }
    
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyHighRefreshRate()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyHighRefreshRate()
        }
    }

    override fun onResume() {
        super.onResume()
        activityResumed = true
        isActivityForeground = true
        applyHighRefreshRate()
        shakeToShuffleEnabled = prefs.getBoolean("shake_to_shuffle", true)
        updateShakeSensorRegistration()
        // Resume visualizer when app comes to foreground (only while playing)
        musicService?.setUiForeground(true)
        
        if (prefs.getBoolean("keep_screen_on", false)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        // İzin verilip Ayarlar'dan geri dönüldüyse bekleyen güncelleme indirmesi başlatılır.
        UpdateInstaller.resumeIfPermissionGranted(
            activity = this,
            isForeground = { activityResumed },
            onStarted = { started ->
                updateError = null
                markUpdateDownloaded(started)
            },
            onError = { message ->
                resetUpdateNotifiedIfFailed()
                updateError = message
            },
        )

        // Yarım kalmış bir güncelleme indirmesi varsa önce o tamamlanır:
        // kurulum ekranı açılır ya da neden açılamadığı açıkça gösterilir.
        UpdateInstaller.checkPendingDownload(this, canLaunchUi = true) { message ->
            resetUpdateNotifiedIfFailed()
            updateError = message
        }

        // Her öne gelişte güncelleme denetlenir (açılış da buradan geçer).
        checkForUpdates()
    }
    
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == TAG_EDIT_REQUEST_CODE) {
            val pending = pendingTagEdit
            pendingTagEdit = null
            if (pending != null) {
                if (resultCode == RESULT_OK) {
                    val ok = runCatching {
                        contentResolver.update(pending.audio.uri, pending.values, null, null)
                        true
                    }.getOrDefault(false)
                    if (ok) libraryRefreshTick++
                    pending.onResult(ok)
                } else {
                    pending.onResult(false)
                }
            }
            return
        }

        if (requestCode == DELETE_REQUEST_CODE) {
            val strings = Strings(appLanguageOf(this))
            if (resultCode == RESULT_OK) {
                // File was successfully deleted by user
                lifecycleScope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        this@MainActivity,
                        strings.get("song_deleted"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                // User cancelled the deletion
                lifecycleScope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        this@MainActivity,
                        strings.get("deletion_cancelled"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        UpdateInstaller.unregisterReceiver(this)
        // Cancel all coroutines
        fadeJob?.cancel()
        sleepTimerJob?.cancel()
        
        // Clear service callbacks to avoid leaking the Activity
        try {
            musicService?.onSongComplete = null
            musicService?.onNaturalSongEnd = null
            musicService?.onPlaybackError = null
            musicService?.onPrevRequested = null
            musicService?.onPlaybackStateChanged = null
            musicService?.onAudioChanged = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Unbind service safely
        if (serviceBound) { 
            try {
                unbindService(serviceConnection)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            serviceBound = false 
        }
        
        // Unregister sensor, display, and preference listeners
        try {
            displayManager?.unregisterDisplayListener(displayListener)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        runCatching {
            mediaWatchHandler.removeCallbacks(mediaWatchRefreshRunnable)
            contentResolver.unregisterContentObserver(mediaStoreObserver)
        }
        try {
            prefs.unregisterOnSharedPreferenceChangeListener(prefsChangeListener)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            if (sensorRegistered) {
                sensorManager.unregisterListener(this)
                sensorRegistered = false
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        trimImageCaches(level)
    }
}

private data class PendingTagEdit(
    val audio: AudioFile,
    val values: ContentValues,
    val onResult: (Boolean) -> Unit
)

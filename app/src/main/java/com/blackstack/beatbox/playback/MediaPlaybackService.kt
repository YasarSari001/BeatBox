package com.blackstack.beatbox.playback
import androidx.core.net.toUri
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.KeyEvent
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import android.util.LruCache
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.session.MediaButtonReceiver
import kotlinx.coroutines.*
import com.blackstack.beatbox.metadata.ArtistImageProvider
import com.blackstack.beatbox.R
import com.blackstack.beatbox.metadata.ArtworkDecoder
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.EQPreset
import com.blackstack.beatbox.MainActivity
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.audio.AudioDspConfig
import com.blackstack.beatbox.audio.BeatSpectrumAnalyzer
import com.blackstack.beatbox.audio.CrossfadeCurve
import com.blackstack.beatbox.audio.EqualizerMath
import com.blackstack.beatbox.audio.ReplayGain
import com.blackstack.beatbox.audio.ReverbEnvironment
import com.blackstack.beatbox.audio.SilenceTrimmer
import com.blackstack.beatbox.audio.SpatialAudioConfig
import com.blackstack.beatbox.audio.defaultTenBandGainsDb
import com.blackstack.beatbox.i18n.appLanguageOf
import com.blackstack.beatbox.library.LibraryCache
import com.blackstack.beatbox.library.SongAudioFeaturesStore
import kotlin.math.pow
import com.blackstack.beatbox.metadata.calculateInSampleSize
import com.blackstack.beatbox.integrations.ListenBrainzClient
import com.blackstack.beatbox.integrations.ListenBrainzSettings
import com.blackstack.beatbox.ui.components.nextSongInQueue
import com.blackstack.beatbox.ui.components.previousSongInQueue

// Albüm kapağı cache'i: liste/thumbnail bitmap'leri için sabit üst sınır.
// Eskiden heap'in 1/16'sıydı; büyük kapaklarda tek bir bitmap sınırı aşıp
// diğerlerini boşaltabiliyordu. 12 MB, 512 px kapaklarda ~24 görsel tutar.
val bitmapCache = object : LruCache<Long, Bitmap>(
    (Runtime.getRuntime().maxMemory() / 1024 / 24).coerceAtMost(12L * 1024).toInt()
) {
    override fun sizeOf(key: Long, bitmap: Bitmap): Int = (bitmap.byteCount / 1024).coerceAtLeast(1)
}

/**
 * Sistem bellek baskısı bildirdiğinde görsel cache'lerini küçültür.
 * Activity ve Service aynı anda çağırabilir; işlem idempotenttir.
 */
@Suppress("DEPRECATION")
fun trimImageCaches(level: Int) {
    when {
        level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
            bitmapCache.evictAll()
            ArtistImageProvider.bitmapCache.evictAll()
        }
        level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
            bitmapCache.trimToSize(bitmapCache.maxSize() / 2)
            ArtistImageProvider.bitmapCache.trimToSize(ArtistImageProvider.bitmapCache.maxSize() / 2)
        }
    }
}


class MediaPlaybackService : Service(), AudioManager.OnAudioFocusChangeListener {

    inner class MusicBinder : Binder() { fun getService() = this@MediaPlaybackService }
    private val binder = MusicBinder()
    var mediaPlayer: MediaPlayer? = null
    private lateinit var audioManager: AudioManager
    private lateinit var mediaSession: MediaSessionCompat
    private var audioFocusRequest: AudioFocusRequest? = null

    var currentAudio: AudioFile? = null
    private var resumeOnFocusGain = false
    private var wasPlayingBeforeMute = false

    var onPlaybackStateChanged: ((Boolean) -> Unit)? = null
    var onSongComplete: (() -> Unit)? = null
    /** Doğal şarkı bitişinde çağrılır; manuel "sonraki" atlamasından ayrılır. */
    var onNaturalSongEnd: (() -> Unit)? = null
    @Volatile var skipCrossfadeOnCurrentEnd: Boolean = false
    /**
     * Oynatılamayan şarkıyı bildirir. Hata görünümde, şarkının kapağı üzerinde
     * gösterilir; otomatik olarak sonraki parçaya geçilmez.
     */
    var onPlaybackError: ((AudioFile, String) -> Unit)? = null

    /** Aynı oynatıcı için hatayı bir kez bildirmek üzere işaretlenir. */
    private var reportedErrorPlayer: MediaPlayer? = null
    var onPrevRequested: (() -> Unit)? = null
    var onAudioChanged: ((AudioFile?) -> Unit)? = null

    private var lyricsPositionCallback: ((Long) -> Unit)? = null
    private var positionUpdateJob: Job? = null
    private var scrobbleJob: Job? = null
    private var statsJob: Job? = null
    @Volatile private var statsStartElapsedMs: Long = 0L
    @Volatile private var uiForeground: Boolean = false

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val channelId = "BeatBoxChannel"
    private val notificationId = 101

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    @Suppress("DEPRECATION")
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var visualizer: Visualizer? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var lastSavedBpmSongId: Long = -1L
    private var lastAutoEqDeviceKey: String? = null
    @Volatile var dspConfig: AudioDspConfig = AudioDspConfig()
    @Volatile var spatialConfig: SpatialAudioConfig = SpatialAudioConfig()
    @Volatile var activeOutputDevice: OutputDeviceDescriptor? = null
    var onAutoEqApplied: ((String, AudioDspConfig) -> Unit)? = null
    
    // Real-time audio visualization data (FFT + AGC + peak-hold + beat pulse)
    private val spectrumAnalyzer = BeatSpectrumAnalyzer(bandCount = 15)
    @Volatile private var currentLevel: Float = 0f
    @Volatile private var currentBeatPulse: Float = 0f
    @Volatile private var currentEstimatedBpm: Int = 0
    @Volatile private var visualizerFrameSeq: Long = 0L

    fun getVisualizerFrameSeq(): Long = visualizerFrameSeq
    @Volatile private var lastFftTimestampMs: Long = 0L
    private val waveformBuffers = arrayOf(FloatArray(15), FloatArray(15))
    private val peakBuffers = arrayOf(FloatArray(15), FloatArray(15))
    private var waveformWriteIndex = 0
    @Volatile private var currentWaveform: FloatArray = waveformBuffers[0]
    @Volatile private var currentPeaks: FloatArray = peakBuffers[0]
    
    fun getCurrentLevel(): Float = currentLevel
    fun getCurrentWaveform(): FloatArray = currentWaveform.copyOf()
    fun getCurrentPeaks(): FloatArray = currentPeaks.copyOf()
    fun getCurrentBeatPulse(): Float = currentBeatPulse
    fun getEstimatedBpm(): Int = currentEstimatedBpm
    
    var currentPreset: EQPreset = EQPreset.NONE
    @Volatile var customEqLowDb: Float = 0f
    @Volatile var customEqMidDb: Float = 0f
    @Volatile var customEqHighDb: Float = 0f
    @Volatile private var currentReplayGainDb: Float = 0f
    @Volatile private var replayGainVolume: Float = 1f
    
    // Notification action states
    @Volatile var isRepeatEnabled: Boolean = false
    @Volatile var repeatMode: Int = 0
    @Volatile var isShuffleEnabled: Boolean = false
    var isFavorite: Boolean = false
    var currentSpeedIndex: Int = 2 // 0=0.5x, 1=0.75x, 2=1x, 3=1.25x, 4=1.5x, 5=2x
    var currentEQIndex: Int = 0 // 0=NONE, 1=BASS_BOOST, 2=VOCAL, 3=TREBLE, 4=LOUDNESS
    @Volatile private var isPreparing: Boolean = false
    @Volatile private var fallbackQueue: List<AudioFile> = emptyList()

    /** Activity kapansa da arka planda sonraki/önceki şarkıya geçebilmek için kuyruğu saklar. */
    fun setQueue(queue: List<AudioFile>, shuffle: Boolean, repeat: Int) {
        if (queue.isNotEmpty()) fallbackQueue = queue
        isShuffleEnabled = shuffle
        repeatMode = repeat
        isRepeatEnabled = repeat != 0
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pause()
        }
    }

    private val headsetReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_HEADSET_PLUG) {
                val state = intent.getIntExtra("state", -1)
                val previous = lastHeadsetState
                lastHeadsetState = state
                // Kayıt anındaki yapışkan state=0 yayını çalmayı duraklatmasın.
                if (previous == null) return
                when {
                    previous == 0 && state == 1 -> if (currentAudio != null && !isPlaying()) resume()
                    previous == 1 && state == 0 -> pause()
                }
            }
        }
    }

    private var noisyRegistered = false
    private var headsetRegistered = false
    private var lastHeadsetState: Int? = null
    @Volatile private var playbackIntended: Boolean = false
    private var volumeObserver: ContentObserver? = null
    private var lastVolume = -1
    var playbackSpeed: Float = 1.0f
    private var monitoringJob: Job? = null
    private var headsetClickCount = 0
    private val headsetClickHandler = Handler(Looper.getMainLooper())
    private val headsetClickRunnable = Runnable {
        val count = headsetClickCount
        headsetClickCount = 0
        when {
            count >= 3 -> handleSkipPrevious()
            count == 2 -> handleSkipNext()
            else -> if (isPlaying()) pause() else resume()
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannel()

        mediaSession = MediaSessionCompat(this, "Neuro").apply {
            setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS)
            val mediaButtonIntent = Intent(Intent.ACTION_MEDIA_BUTTON, null, this@MediaPlaybackService, MediaButtonReceiver::class.java)
            val mediaButtonPendingIntent = PendingIntent.getBroadcast(this@MediaPlaybackService, 0, mediaButtonIntent, PendingIntent.FLAG_IMMUTABLE)
            setMediaButtonReceiver(mediaButtonPendingIntent)
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { resume() }
                override fun onPause() { pause() }
                override fun onSkipToNext() { handleSkipNext() }
                override fun onSkipToPrevious() { handleSkipPrevious() }
                override fun onStop() {
                    pause()
                    try { ServiceCompat.stopForeground(this@MediaPlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
                    stopSelf()
                }
                override fun onSeekTo(pos: Long) { seekTo(pos.toInt()) }
                override fun onMediaButtonEvent(mediaButtonEvent: Intent?): Boolean {
                    // Kulaklık düğmesi: tek basış oynat/duraklat, iki basış
                    // sonraki şarkı, üç basış önceki şarkı.
                    @Suppress("DEPRECATION")
                    val event = mediaButtonEvent?.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
                    if (event != null && event.action == KeyEvent.ACTION_DOWN) {
                        when (event.keyCode) {
                            KeyEvent.KEYCODE_HEADSETHOOK,
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                headsetClickCount++
                                headsetClickHandler.removeCallbacks(headsetClickRunnable)
                                headsetClickHandler.postDelayed(headsetClickRunnable, 350L)
                                return true
                            }
                            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                                handleSkipNext()
                                return true
                            }
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                                handleSkipPrevious()
                                return true
                            }
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonEvent)
                }
            })
            isActive = true
        }

        lastVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        volumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val v = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (v == 0 && lastVolume > 0 && isPlaying()) { 
                    wasPlayingBeforeMute = true
                    pause() 
                } else if (v > 0 && lastVolume == 0 && wasPlayingBeforeMute) { 
                    wasPlayingBeforeMute = false
                    resume() 
                }
                lastVolume = v
            }
        }
        try {
            contentResolver.registerContentObserver(
                android.provider.Settings.System.CONTENT_URI, 
                true, 
                volumeObserver!!
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Register headset receiver safely
        if (!headsetRegistered) {
            val f = IntentFilter(Intent.ACTION_HEADSET_PLUG)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(headsetReceiver, f, RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(headsetReceiver, f)
                }
                headsetRegistered = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Watch audio output changes for automatic per-device EQ (AutoEQ)
        val deviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                handleOutputDeviceChanged()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                handleOutputDeviceChanged()
            }
        }
        audioDeviceCallback = deviceCallback
        runCatching {
            audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        }
        handleOutputDeviceChanged(notifySwitch = false)

        // İstatistik sayacı yalnızca çalma başladığında çalışır (boşta uyanma yok).
    }

    private fun startStatsTracking() {
        if (statsJob?.isActive == true) return
        statsStartElapsedMs = SystemClock.elapsedRealtime()
        statsJob = serviceScope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(5_000L)
                if (isPlaying()) {
                    flushListeningStats()
                } else {
                    statsStartElapsedMs = 0L
                    break
                }
            }
        }
    }

    private fun stopStatsTracking() {
        flushListeningStats()
        statsStartElapsedMs = 0L
        statsJob?.cancel()
        statsJob = null
    }

    private fun flushListeningStats() {
        val started = statsStartElapsedMs
        if (started <= 0L) return
        val now = SystemClock.elapsedRealtime()
        val elapsedSecs = ((now - started) / 1000L).toInt()
        if (elapsedSecs <= 0) return
        statsStartElapsedMs = now
        try {
            val prefs = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
            val totalSecs = prefs.getLong("stats_total_seconds", 0L) + elapsedSecs
            prefs.edit()
                .putLong("stats_total_seconds", totalSecs)
                .putLong("stats_total_minutes", totalSecs / 60L)
                .apply()
            // "Kaldığın yerden devam" kartı için son konum aynı tercih dosyasına yazılır.
            saveResumePoint()
        } catch (e: Exception) {
            android.util.Log.w("BeatBox", "Error saving stats: ${e.message}")
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val activeAudio = currentAudio
        if (activeAudio != null) {
            startForegroundSafe(buildNotification(activeAudio, isPlaying() || isPreparing || playbackIntended))
        } else {
            startForegroundSafe(buildIdleNotification())
        }

        // MainActivity.playAudio() / resumeAudio() servisi ön plan olarak başlattıysa
        // play() birkaç milisaniye içinde çağrılacağı için hemen stopSelf() yapma.
        if (action == ACTION_KEEP_ALIVE) {
            playbackIntended = true
            return START_STICKY
        }

        if (Intent.ACTION_MEDIA_BUTTON == action) {
            MediaButtonReceiver.handleIntent(mediaSession, intent)
            if (currentAudio == null) {
                try { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
                stopSelf()
            }
            return START_STICKY
        }

        when (action) {
            ACTION_PLAY -> if (currentAudio == null) resumeFromCache(0) else resume()
            ACTION_PAUSE -> pause()
            ACTION_TOGGLE -> when {
                isPlaying() -> pause()
                currentAudio == null -> resumeFromCache(0)
                else -> resume()
            }
            ACTION_NEXT -> if (currentAudio == null) resumeFromCache(1) else handleSkipNext()
            ACTION_PREV -> if (currentAudio == null) resumeFromCache(-1) else handleSkipPrevious()
            ACTION_STOP -> {
                playbackIntended = false
                pause()
                try { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_REPEAT -> {
                isRepeatEnabled = !isRepeatEnabled
                repeatMode = if (isRepeatEnabled) 1 else 0
                currentAudio?.let { updateNotification(it, isPlaying()) }
            }
            ACTION_SHUFFLE -> {
                isShuffleEnabled = !isShuffleEnabled
                currentAudio?.let { updateNotification(it, isPlaying()) }
            }
            ACTION_FAVORITE -> {
                isFavorite = !isFavorite
                currentAudio?.let { updateNotification(it, isPlaying()) }
            }
            ACTION_SPEED -> {
                currentSpeedIndex = (currentSpeedIndex + 1) % 6
                val speeds = floatArrayOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
                setSpeed(speeds[currentSpeedIndex])
                currentAudio?.let { updateNotification(it, isPlaying()) }
            }
            ACTION_EQ -> {
                val presets = EQPreset.entries
                currentEQIndex = (currentEQIndex + 1) % presets.size
                applyPreset(presets[currentEQIndex])
                currentAudio?.let { updateNotification(it, isPlaying()) }
            }
        }
        if (currentAudio == null && action != null) {
            try { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
            stopSelf()
            return START_NOT_STICKY
        }
        if (currentAudio == null && action == null) {
            try { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun handleNaturalSongEnd() {
        val uiHandler = onNaturalSongEnd
        if (uiHandler != null) {
            uiHandler.invoke()
            return
        }
        if (skipCrossfadeOnCurrentEnd) {
            skipCrossfadeOnCurrentEnd = false
            pause()
            seekTo(0)
            return
        }
        handleSkipNext(allowRepeatOne = true)
    }

    private fun handleSkipNext(allowRepeatOne: Boolean = false) {
        val uiHandler = onSongComplete
        if (uiHandler != null) {
            uiHandler.invoke()
            return
        }
        if (allowRepeatOne && repeatMode == 2) {
            currentAudio?.let {
                play(it, crossfade = false, startPositionMs = 0, restartIfSame = true)
            }
            return
        }
        playFallbackTrack(stepDelta = 1)
    }

    private fun handleSkipPrevious() {
        val uiHandler = onPrevRequested
        if (uiHandler != null) {
            uiHandler.invoke()
            return
        }
        playFallbackTrack(stepDelta = -1)
    }

    private fun playFallbackTrack(stepDelta: Int) {
        val queue = if (fallbackQueue.size > 1) {
            fallbackQueue
        } else {
            LibraryCache.load(this)?.songs?.takeIf { it.isNotEmpty() } ?: fallbackQueue
        }
        if (queue.isEmpty()) return
        val currentId = currentAudio?.id
        val target = if (stepDelta >= 0) {
            nextSongInQueue(queue, currentId, isShuffleEnabled)
        } else {
            previousSongInQueue(queue, currentId, isShuffleEnabled)
        } ?: return
        val crossfade = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
            .getBoolean("crossfade_enabled", true)
        play(target, crossfade = crossfade, startPositionMs = 0, restartIfSame = true)
    }

    private fun ensureStartedForPlayback() {
        val serviceIntent = Intent(this, MediaPlaybackService::class.java).apply {
            action = ACTION_KEEP_ALIVE
        }
        try {
            ContextCompat.startForegroundService(this, serviceIntent)
        } catch (e: Exception) {
            try {
                startService(serviceIntent)
            } catch (inner: Exception) {
                Log.w("BeatBox", "Could not self-start playback service: ${e.message} / ${inner.message}")
            }
        }
    }

    private fun resumeFromCache(stepDelta: Int) {
        val cached = LibraryCache.load(this)?.songs?.takeIf { it.isNotEmpty() } ?: return
        val prefs = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
        val resumeId = prefs.getLong("resume_id", -1L)
        val resumePos = prefs.getInt("resume_position", 0).coerceAtLeast(0)
        val idx = cached.indexOfFirst { it.id == resumeId }.takeIf { it >= 0 } ?: 0
        val targetIndex = (idx + stepDelta).mod(cached.size)
        val targetSong = cached[targetIndex]
        val startMs = if (stepDelta == 0 && targetSong.id == resumeId) resumePos else 0
        play(targetSong, crossfade = false, startPositionMs = startMs)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        saveResumePoint()
        val keepAlive = isPlaying() || isPreparing || playbackIntended
        Log.i("BeatBox", "onTaskRemoved: keepAlive=$keepAlive playing=${isPlaying()} preparing=$isPreparing intended=$playbackIntended")
        if (!keepAlive) {
            try { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
            stopSelf()
        } else {
            // Görev son uygulamalardan silindiğinde çalan şarkı ön plan servisi olarak sürer.
            currentAudio?.let { audio ->
                startForegroundSafe(buildNotification(audio, true))
                updateMediaSession(audio, isPlaying() || isPreparing)
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        val r = run {
            audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAcceptsDelayedFocusGain(true).setOnAudioFocusChangeListener(this).build()
            audioFocusRequest?.let { audioManager.requestAudioFocus(it) }
        }
        return r == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    }

    override fun onAudioFocusChange(f: Int) {
        when (f) {
            AudioManager.AUDIOFOCUS_GAIN -> { if (resumeOnFocusGain) { resumeOnFocusGain = false; resume() }; try { mediaPlayer?.setVolume(1f, 1f) } catch (_: Exception) {} }
            AudioManager.AUDIOFOCUS_LOSS -> { resumeOnFocusGain = false; pause() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> { resumeOnFocusGain = isPlaying(); pause() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> { try { mediaPlayer?.setVolume(0.2f, 0.2f) } catch (_: Exception) {} }
        }
    }

    fun play(
        audio: AudioFile,
        crossfade: Boolean = false,
        startPositionMs: Int = 0,
        restartIfSame: Boolean = false,
    ) {
        android.util.Log.d("MediaPlaybackService", "play() called for: ${audio.title}, crossfade: $crossfade")
        
        if (!requestAudioFocus()) {
            android.util.Log.e("MediaPlaybackService", "Failed to get audio focus!")
            playbackIntended = false
            return
        }
        
        android.util.Log.d("MediaPlaybackService", "Audio focus granted")
        
        try {
            // Start foreground immediately to avoid ANR
            val isNewAudio = currentAudio?.uri != audio.uri
            
            if (isNewAudio) {
                currentAudio = audio
                scrobbleJob?.cancel()
                scrobbleJob = null
                isPreparing = true
                playbackIntended = true
                // Start foreground immediately as ongoing mediaPlayback so Android 14–16 never drops it
                startForegroundSafe(buildNotification(audio, true))
                ensureStartedForPlayback()
            }
            
            if (isNewAudio) {
                // Cancel any ongoing crossfade
                stopCrossfadeMonitoring()
                
                if (crossfade && mediaPlayer?.isPlaying == true) {
                    val old = mediaPlayer
                    val cfPrefs = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
                    val fadeDurationMs = cfPrefs.getInt("crossfade_duration_sec", SilenceTrimmer.DEFAULT_CROSSFADE_SEC)
                        .coerceIn(SilenceTrimmer.MIN_CROSSFADE_SEC, SilenceTrimmer.MAX_CROSSFADE_SEC) * 1000L
                    val curve = CrossfadeCurve.fromName(cfPrefs.getString("crossfade_curve", null))
                    serviceScope.launch(Dispatchers.IO) {
                        val stepMs = 50L
                        val steps = (fadeDurationMs / stepMs).coerceAtLeast(1L)
                        for (i in 1..steps) {
                            if (!isActive) break
                            val progress = i.toFloat() / steps.toFloat()
                            val outGain = curve.gainsAt(progress).first
                            applyEffectiveVolume(old, outGain)
                            delay(stepMs)
                        }
                        try {
                            old?.release()
                            android.util.Log.d("BeatBox", "Old player released after crossfade")
                        } catch (e: Exception) {
                            android.util.Log.e("BeatBox", "Error releasing old player: ${e.message}")
                        }
                    }
                } else { 
                    releaseEQ()
                    try { 
                        mediaPlayer?.release()
                        android.util.Log.d("BeatBox", "Player released (no crossfade)")
                    } catch (e: Exception) {
                        android.util.Log.e("BeatBox", "Error releasing player: ${e.message}")
                    }
                }
                
                mediaPlayer = MediaPlayer().apply {
                    setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                    setAudioAttributes(AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).setUsage(AudioAttributes.USAGE_MEDIA).build())
                    if (audio.uri.scheme.equals("http", ignoreCase = true) || audio.uri.scheme.equals("https", ignoreCase = true)) {
                        setDataSource(audio.uri.toString())
                    } else {
                        setDataSource(applicationContext, audio.uri)
                    }
                    
                    // Use prepareAsync instead of prepare to avoid blocking
                    setOnPreparedListener { mp ->
                        if (mediaPlayer === mp) isPreparing = false
                        try {
                            mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                        val cfPrefs = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
                        val silenceTrimEnabled = cfPrefs.getBoolean("silence_trimmer_enabled", false)
                        val effectiveStartMs = if (startPositionMs > 0) {
                            startPositionMs
                        } else if (silenceTrimEnabled) {
                            val cachedWf = WaveformExtractor.getCached(applicationContext, audio.id, audio.duration)
                            if (cachedWf != null) {
                                SilenceTrimmer.findTrimBoundsMs(cachedWf, audio.duration).first.toInt()
                            } else 0
                        } else 0

                        // "Kaldığın yerden devam" veya sessizlik atlama.
                        if (effectiveStartMs > 0) {
                            try {
                                mp.seekTo(effectiveStartMs)
                            } catch (e: Exception) {
                                android.util.Log.w("BeatBox", "Start seek failed: ${e.message}")
                            }
                        }

                        if (crossfade) {
                            val fadeDurationMs = cfPrefs.getInt("crossfade_duration_sec", SilenceTrimmer.DEFAULT_CROSSFADE_SEC)
                                .coerceIn(SilenceTrimmer.MIN_CROSSFADE_SEC, SilenceTrimmer.MAX_CROSSFADE_SEC) * 1000L
                            val curve = CrossfadeCurve.fromName(cfPrefs.getString("crossfade_curve", null))
                            applyEffectiveVolume(mp, 0f)
                            mp.start()
                            serviceScope.launch(Dispatchers.IO) {
                                val stepMs = 50L
                                val steps = (fadeDurationMs / stepMs).coerceAtLeast(1L)
                                for (i in 1..steps) {
                                    if (!isActive || mediaPlayer !== mp) break
                                    val progress = i.toFloat() / steps.toFloat()
                                    val inGain = curve.gainsAt(progress).second
                                    applyEffectiveVolume(mp, inGain)
                                    delay(stepMs)
                                }
                                if (mediaPlayer === mp) applyEffectiveVolume(mp, 1f)
                            }
                        } else {
                            applyEffectiveVolume(mp, 1f)
                            mp.start()
                        }

                        // Setup after preparation
                        setupEQ()
                        applyDspConfig(dspConfig)
                        applySpatialConfig(spatialConfig)
                        applyReplayGainAsync(audio, mp)
                        updateMediaSession(audio, true)
                        updateNotification(audio, true)
                        onPlaybackStateChanged?.invoke(true)
                        onAudioChanged?.invoke(audio)
                        startScrobbling(audio)
                        startStatsTracking()
                        updateVisualizerState(true)
                        
                        // Load album art AFTER player is prepared and playing
                        loadArtAsync(audio, true)
                        
                        // Start automatic crossfade monitoring
                        startCrossfadeMonitoring(mp)
                    }
                    
                    // Set completion listener
                    setOnCompletionListener { completedPlayer ->
                        if (mediaPlayer === completedPlayer) {
                            handleNaturalSongEnd()
                        }
                    }
                    
                    // Hata sessizce atlanmaz: şarkı kapak üzerinde işaretlenir.
                    // Otomatik sonraki parçaya geçiş kaldırıldı; tek bir hata
                    // art arda birkaç şarkı atlanmış gibi görünmesine yol açıyordu.
                    //
                    // Yalnızca bu oynatıcıya ait hata bildirilir. Şarkı
                    // değiştirilirken release edilen eski oynatıcının hatası
                    // yeni (sorunsuz çalan) şarkıya yazılmamalı.
                    setOnErrorListener { erroredPlayer, what, extra ->
                        val isActivePlayer = mediaPlayer === erroredPlayer
                        if (isActivePlayer) isPreparing = false
                        android.util.Log.e(
                            "BeatBox",
                            "MediaPlayer error: what=$what, extra=$extra, active=$isActivePlayer, track=${audio.title}"
                        )
                        if (isActivePlayer && reportedErrorPlayer !== erroredPlayer) {
                            reportedErrorPlayer = erroredPlayer
                            onPlaybackError?.invoke(audio, "what=$what, extra=$extra")
                        }
                        true // Hata sahiplenildi; tamamlanma geri çağrısı tetiklenmez.
                    }
                    
                    prepareAsync() // Non-blocking preparation
                }
                
                // ✅ Album art loading moved to onPrepared callback
            } else { 
                mediaPlayer?.let { player ->
                    if (restartIfSame) {
                        // Tekrar/otomatik geçiş sırasında aynı şarkı seçildiyse
                        // crossfade bitişinde duraklatmak yerine baştan çalmaya devam et.
                        stopCrossfadeMonitoring()
                        playbackIntended = true
                        try {
                            player.seekTo(startPositionMs.coerceAtLeast(0))
                            if (!player.isPlaying) player.start()
                            startForegroundSafe(buildNotification(audio, true))
                            ensureStartedForPlayback()
                            updateMediaSession(audio, true)
                            onPlaybackStateChanged?.invoke(true)
                            startStatsTracking()
                            updateVisualizerState(true)
                            startCrossfadeMonitoring(player)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        return
                    }
                    if (player.isPlaying) { 
                        pause()
                        return 
                    } else {
                        try { 
                            playbackIntended = true
                            player.start()
                            startForegroundSafe(buildNotification(audio, true))
                            ensureStartedForPlayback()
                            updateMediaSession(audio, true)
                            onPlaybackStateChanged?.invoke(true)
                            startStatsTracking()
                            updateVisualizerState(true)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                } ?: return
            }

            if (!noisyRegistered) {
                val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        registerReceiver(noisyReceiver, filter, RECEIVER_NOT_EXPORTED)
                    } else {
                        registerReceiver(noisyReceiver, filter)
                    }
                    noisyRegistered = true
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } catch (e: Exception) {
            isPreparing = false
            playbackIntended = false
            android.util.Log.e("BeatBox", "Play error", e)
            // Çalınmaya çalışılan parça gerçekten açılamadı.
            onPlaybackError?.invoke(audio, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun loadArtAsync(audio: AudioFile, playing: Boolean) {
        if (bitmapCache.get(audio.id) != null) return
        serviceScope.launch(Dispatchers.IO) {
            try {
                // Add timeout to prevent indefinite blocking
                withTimeout(6000L) { // 6 second timeout
                    val bmp = loadAlbumArt(audio)
                    if (bmp != null) {
                        bitmapCache.put(audio.id, bmp)
                        withContext(Dispatchers.Main) { 
                            if (currentAudio?.id == audio.id) { 
                                updateMediaSession(audio, playing)
                                updateNotification(audio, playing) 
                            } 
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                android.util.Log.w("BeatBox", "Album art loading timed out for ${audio.title}")
            } catch (e: Exception) {
                android.util.Log.e("BeatBox", "Error loading album art for ${audio.title}: ${e.message}")
            }
        }
    }

    fun setSpeed(speed: Float) {
        // Clamp speed to safe range
        val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
        playbackSpeed = clampedSpeed
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.playbackParams = player.playbackParams.setSpeed(clampedSpeed)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @Synchronized
    fun setupEQ() {
        try {
            val s = mediaPlayer?.audioSessionId ?: return
            if (s <= 0) {
                android.util.Log.w("BeatBox", "setupEQ - invalid audioSessionId: $s, skipping")
                return
            }
            android.util.Log.d("BeatBox", "setupEQ - audioSessionId: $s")
            // Aynı oturum için yeniden kurulurken eski efektleri bırak;
            // aksi halde her çağrıda yeni Equalizer/Visualizer örneği sızar.
            releaseEQ()
            equalizer = Equalizer(0, s).apply { enabled = true }
            bassBoost = runCatching { BassBoost(0, s).apply { enabled = false } }.getOrNull()
            loudnessEnhancer = runCatching { LoudnessEnhancer(s).apply { enabled = false } }.getOrNull()
            @Suppress("DEPRECATION")
            virtualizer = runCatching { Virtualizer(0, s).apply { enabled = false } }.getOrNull()
            presetReverb = runCatching { PresetReverb(0, s).apply { enabled = false } }.getOrNull()
            // Setup visualizer on background thread to prevent ANR
            serviceScope.launch(Dispatchers.IO) {
                setupVisualizer(s)
            }
        } catch (e: Exception) {
            android.util.Log.e("BeatBox", "setupEQ failed", e)
            e.printStackTrace()
        }
    }

    @Synchronized
    private fun setupVisualizer(sessionId: Int) {
        try {
            // Check RECORD_AUDIO permission
            val hasPermission = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            if (!hasPermission) {
                android.util.Log.e("BeatBox", "RECORD_AUDIO permission not granted! Visualizer cannot work.")
                return
            }
            
            visualizer?.release()
            // Visualizer yakalama boyutu ve hızı ses iş parçacığında her turda
            // CPU harcar. Zayıf cihazlarda en küçük pencere ve yarı hız yeterli;
            // görsel çubuklar 15 kutuya indirgendiği için fark fark edilmez.
            val reduced = com.blackstack.beatbox.performance.DevicePerformance.isEnabled(this)
            val captureRange = Visualizer.getCaptureSizeRange()
            val desiredCapture = if (reduced) captureRange.first() else captureRange.last()
            val desiredRate = if (reduced) {
                (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(2500)
            } else {
                Visualizer.getMaxCaptureRate()
            }
            visualizer = Visualizer(sessionId).apply {
                // Use larger capture size for better frequency resolution
                captureSize = desiredCapture
                android.util.Log.d("BeatBox", "Visualizer setup - captureSize: $captureSize, sessionId: $sessionId, reduced: $reduced")
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            // Bazı cihazlarda FFT akışı gecikirse yedek olarak genel RMS tutulur.
                            if (waveform == null || waveform.isEmpty()) return
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastFftTimestampMs < 400L) return
                            var sum = 0f
                            for (b in waveform) {
                                val v = (b.toInt() and 0xFF) - 128
                                sum += v * v
                            }
                            val rms = kotlin.math.sqrt(sum / waveform.size)
                            val normalized = (rms / 50f).coerceIn(0f, 1f)
                            currentLevel = (currentLevel * 0.5f) + (normalized * 0.5f)

                            val barCount = 15
                            val samplesPerBar = waveform.size / barCount
                            val prevWaveform = currentWaveform
                            val nextIndex = waveformWriteIndex xor 1
                            val newWaveform = waveformBuffers[nextIndex]
                            val newPeaks = peakBuffers[nextIndex]
                            for (i in 0 until barCount) {
                                val startIdx = i * samplesPerBar
                                val endIdx = kotlin.math.min(startIdx + samplesPerBar, waveform.size)
                                var barSum = 0f
                                for (j in startIdx until endIdx) {
                                    val v = (waveform[j].toInt() and 0xFF) - 128
                                    barSum += kotlin.math.abs(v).toFloat()
                                }
                                val barNormalized = ((barSum / (endIdx - startIdx).coerceAtLeast(1)) / 80f).coerceIn(0f, 1f)
                                val thresholded = if (barNormalized < 0.05f) 0f else (barNormalized - 0.05f) / 0.95f
                                newWaveform[i] = (prevWaveform[i] * 0.5f) + (thresholded * 0.5f)
                                newPeaks[i] = maxOf(newWaveform[i], currentPeaks[i] * 0.94f)
                            }
                            waveformWriteIndex = nextIndex
                            currentWaveform = newWaveform
                            currentPeaks = newPeaks
                            visualizerFrameSeq++
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || fft.size < 8) return
                            val now = SystemClock.elapsedRealtime()
                            lastFftTimestampMs = now
                            val frame = spectrumAnalyzer.processAndroidFft(fft, samplingRate, now)
                            val nextIndex = waveformWriteIndex xor 1
                            val nextBands = waveformBuffers[nextIndex]
                            val nextPeaks = peakBuffers[nextIndex]
                            frame.bands.copyInto(nextBands)
                            frame.peaks.copyInto(nextPeaks)
                            waveformWriteIndex = nextIndex
                            currentWaveform = nextBands
                            currentPeaks = nextPeaks
                            currentLevel = frame.level
                            currentBeatPulse = frame.beatPulse
                            currentEstimatedBpm = frame.estimatedBpm
                            visualizerFrameSeq++
                            val song = currentAudio
                            if (song != null && frame.estimatedBpm in 55..210 && lastSavedBpmSongId != song.id) {
                                lastSavedBpmSongId = song.id
                                SongAudioFeaturesStore.saveBpm(applicationContext, song.id, frame.estimatedBpm)
                            }
                        }
                    },
                    desiredRate,
                    true,
                    true
                )
                enabled = uiForeground && isPlaying()
                android.util.Log.d("BeatBox", "Visualizer configured (enabled=$enabled)")
            }
        } catch (e: Exception) {
            android.util.Log.e("BeatBox", "Visualizer setup failed", e)
            e.printStackTrace()
            currentLevel = 0f
        }
    }

    private fun releaseEQ() {
        try { 
            equalizer?.let { eq ->
                try { eq.enabled = false } catch (_: Exception) {}
                try { eq.release() } catch (_: Exception) {}
            }
            bassBoost?.let { bb ->
                try { bb.enabled = false } catch (_: Exception) {}
                try { bb.release() } catch (_: Exception) {}
            }
            loudnessEnhancer?.let { le ->
                try { le.enabled = false } catch (_: Exception) {}
                try { le.release() } catch (_: Exception) {}
            }
            @Suppress("DEPRECATION")
            virtualizer?.let { vt ->
                try { vt.enabled = false } catch (_: Exception) {}
                try { vt.release() } catch (_: Exception) {}
            }
            presetReverb?.let { rv ->
                try { rv.enabled = false } catch (_: Exception) {}
                try { rv.release() } catch (_: Exception) {}
            }
            visualizer?.let { v ->
                try { v.enabled = false } catch (_: Exception) {}
                try { v.release() } catch (_: Exception) {}
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            equalizer = null
            bassBoost = null
            loudnessEnhancer = null
            virtualizer = null
            presetReverb = null
            visualizer = null
            currentLevel = 0f
            currentWaveform = FloatArray(15) { 0f }
        }
    }

    fun setReplayGainEnabled(enabled: Boolean) {
        val audio = currentAudio
        val mp = mediaPlayer
        if (!enabled) {
            currentReplayGainDb = 0f
            replayGainVolume = 1f
            applyEffectiveVolume(mp, 1f)
            updateLoudnessEnhancer()
        } else if (audio != null && mp != null) {
            applyReplayGainAsync(audio, mp)
        }
    }

    private fun applyEffectiveVolume(player: MediaPlayer?, fadeGain: Float) {
        if (player == null) return
        val preampLinear = if (dspConfig.preampDb < 0f) {
            10.0.pow((dspConfig.preampDb / 20f).toDouble()).toFloat()
        } else 1f
        val drcCeiling = if (spatialConfig.nightModeDrc) 0.72f else 1f
        val master = (fadeGain * replayGainVolume * preampLinear * drcCeiling).coerceIn(0f, 1f)
        val effectiveBalance = if (spatialConfig.monoAudio) 0f else dspConfig.channelBalance
        val (left, right) = EqualizerMath.channelVolumes(effectiveBalance, master)
        runCatching { player.setVolume(left, right) }
    }

    private fun updateLoudnessEnhancer() {
        val presetBoost = if (dspConfig.preset == EQPreset.LOUDNESS) 600 else 0
        val preampBoost = if (dspConfig.preampDb > 0f) (dspConfig.preampDb * 100f).toInt() else 0
        val rgBoost = if (currentReplayGainDb > 0f) (currentReplayGainDb * 100f).toInt() else 0
        val nightLift = if (spatialConfig.nightModeDrc) 350 else 0
        val targetGainMb = (presetBoost + preampBoost + rgBoost + nightLift).coerceIn(0, 1500)
        runCatching {
            loudnessEnhancer?.enabled = targetGainMb > 0
            if (targetGainMb > 0) loudnessEnhancer?.setTargetGain(targetGainMb)
        }
    }

    fun applySpatialConfig(config: SpatialAudioConfig) {
        spatialConfig = config
        runCatching {
            val presetCode = when (config.reverb) {
                ReverbEnvironment.NONE -> PresetReverb.PRESET_NONE
                ReverbEnvironment.SMALL_ROOM -> PresetReverb.PRESET_SMALLROOM
                ReverbEnvironment.STUDIO -> PresetReverb.PRESET_MEDIUMROOM
                ReverbEnvironment.CONCERT_HALL -> PresetReverb.PRESET_LARGEHALL
                ReverbEnvironment.LARGE_ARENA -> PresetReverb.PRESET_LARGEROOM
            }
            presetReverb?.enabled = config.reverb != ReverbEnvironment.NONE
            if (config.reverb != ReverbEnvironment.NONE) {
                presetReverb?.preset = presetCode
            }
        }
        updateLoudnessEnhancer()
        applyEffectiveVolume(mediaPlayer, 1f)
    }

    private fun handleOutputDeviceChanged(notifySwitch: Boolean = true) {
        val strings = Strings(appLanguageOf(this))
        val detected = AudioDeviceProfileStore.detectActiveOutputDevice(this, strings)
        activeOutputDevice = detected
        val previousKey = lastAutoEqDeviceKey
        lastAutoEqDeviceKey = detected.key
        if (previousKey != detected.key && AudioDeviceProfileStore.isAutoEqEnabled(this)) {
            val saved = AudioDeviceProfileStore.loadProfile(this, detected.key)
            if (saved != null) {
                applyDspConfig(saved)
                if (notifySwitch) {
                    onAutoEqApplied?.invoke(detected.displayName, saved)
                }
            }
        }
    }

    private fun applyReplayGainAsync(audio: AudioFile, mp: MediaPlayer) {
        val enabled = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
            .getBoolean("replay_gain_enabled", false)
        if (!enabled) {
            currentReplayGainDb = 0f
            replayGainVolume = 1f
            return
        }
        val scheme = audio.uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            currentReplayGainDb = 0f
            replayGainVolume = 1f
            return
        }
        serviceScope.launch(Dispatchers.IO) {
            val db = runCatching {
                contentResolver.openInputStream(audio.uri)?.use { stream ->
                    val maxHeader = 128 * 1024
                    val buf = ByteArray(maxHeader)
                    var total = 0
                    while (total < maxHeader) {
                        val read = stream.read(buf, total, maxHeader - total)
                        if (read <= 0) break
                        total += read
                    }
                    if (total > 0) ReplayGain.extractGainDbFromHeader(buf.copyOf(total)) else null
                }
            }.getOrNull() ?: 0f

            val targetVol = if (db < 0f) ReplayGain.gainMultiplier(db).coerceIn(0.25f, 1f) else 1f
            withContext(Dispatchers.Main) {
                if (mediaPlayer !== mp || currentAudio?.id != audio.id) return@withContext
                currentReplayGainDb = db
                replayGainVolume = targetVol
                applyEffectiveVolume(mp, 1f)
                updateLoudnessEnhancer()
            }
        }
    }

    fun setCustomEq(lowDb: Float, midDb: Float, highDb: Float) {
        customEqLowDb = lowDb.coerceIn(-10f, 10f)
        customEqMidDb = midDb.coerceIn(-10f, 10f)
        customEqHighDb = highDb.coerceIn(-10f, 10f)
        val upgraded = EqualizerMath.upgradeLegacyThreeBandToTen(customEqLowDb, customEqMidDb, customEqHighDb)
        dspConfig = dspConfig.copy(bandsDb = upgraded.toList())
        if (currentPreset == EQPreset.CUSTOM) applyDspConfig(dspConfig.copy(preset = EQPreset.CUSTOM))
    }

    fun applyPreset(p: EQPreset) {
        applyDspConfig(dspConfig.copy(preset = p))
    }

    fun applyDspConfig(config: AudioDspConfig) {
        val safe = config.sanitized()
        dspConfig = safe
        currentPreset = safe.preset
        currentEQIndex = safe.preset.ordinal
        try {
            val effectiveTen = safe.effectiveTenBandsDb()
            equalizer?.let { eq ->
                val count = eq.numberOfBands.toInt()
                val minL = eq.bandLevelRange[0].toInt()
                val maxL = eq.bandLevelRange[1].toInt()
                val center = (minL + maxL) / 2f
                val halfSpan = (maxL - minL) / 2f
                val hwFreqs = IntArray(count) { i ->
                    runCatching { (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(20) }
                        .getOrDefault(1000)
                }
                val mappedDb = EqualizerMath.mapTenBandsToHardwareBands(effectiveTen, hwFreqs)
                for (i in 0 until count) {
                    val norm = (mappedDb[i] / 12f).coerceIn(-1f, 1f)
                    val level = (center + norm * halfSpan).toInt().coerceIn(minL, maxL).toShort()
                    eq.setBandLevel(i.toShort(), level)
                }
            }

            val bassStrength = if (safe.bassBoostStrength > 0) {
                safe.bassBoostStrength
            } else if (safe.preset == EQPreset.BASS_BOOST) {
                750
            } else 0
            runCatching {
                bassBoost?.enabled = bassStrength > 0
                if (bassStrength > 0) bassBoost?.setStrength(bassStrength.coerceIn(0, 1000).toShort())
            }

            @Suppress("DEPRECATION")
            runCatching {
                virtualizer?.enabled = safe.virtualizerStrength > 0
                if (safe.virtualizerStrength > 0) {
                    virtualizer?.setStrength(safe.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }

            updateLoudnessEnhancer()
            applyEffectiveVolume(mediaPlayer, 1f)
        } catch (_: Exception) {}
    }

    private fun startCrossfadeMonitoring(player: MediaPlayer) {
        monitoringJob?.cancel()

        monitoringJob = serviceScope.launch(Dispatchers.IO) {
            delay(500)

            var crossfadeTriggered = false

            val prefs = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
            val crossfadeEnabled = prefs.getBoolean("crossfade_enabled", true)
            val silenceTrimEnabled = prefs.getBoolean("silence_trimmer_enabled", false)
            if ((!crossfadeEnabled && !silenceTrimEnabled) || skipCrossfadeOnCurrentEnd) {
                return@launch
            }

            val fadeDurationMs = if (crossfadeEnabled) {
                prefs.getInt("crossfade_duration_sec", SilenceTrimmer.DEFAULT_CROSSFADE_SEC)
                    .coerceIn(SilenceTrimmer.MIN_CROSSFADE_SEC, SilenceTrimmer.MAX_CROSSFADE_SEC) * 1000L
            } else 0L

            val duration = try {
                player.duration
            } catch (e: IllegalStateException) {
                currentAudio?.duration?.toInt() ?: 0
            }

            if (duration <= 3000) return@launch

            val activeAudio = currentAudio
            val trailingTrimMs = if (silenceTrimEnabled && activeAudio != null) {
                val wf = WaveformExtractor.load(applicationContext, activeAudio.id, activeAudio.uri, duration.toLong())
                if (wf != null) SilenceTrimmer.findTrimBoundsMs(wf, duration.toLong()).second else 0L
            } else 0L

            val triggerLeadMs = (fadeDurationMs + trailingTrimMs).coerceIn(100L, (duration / 2).toLong())

            while (isActive) {
                var nextDelayMs = 1_500L
                try {
                    if (!player.isPlaying || crossfadeTriggered) break

                    val currentPos = try {
                        player.currentPosition
                    } catch (e: IllegalStateException) {
                        break
                    }

                    val remaining = duration - currentPos
                    if (currentPos > 0 && remaining in 1..triggerLeadMs.toInt() + 100) {
                        if (!crossfadeTriggered && !skipCrossfadeOnCurrentEnd) {
                            crossfadeTriggered = true
                            withContext(Dispatchers.Main) {
                                if (mediaPlayer === player) {
                                    handleNaturalSongEnd()
                                }
                            }
                        }
                        break
                    }
                    nextDelayMs = when {
                        remaining > triggerLeadMs + 3_000L -> 1_500L
                        remaining > triggerLeadMs + 800L -> 400L
                        else -> 150L
                    }
                } catch (e: Exception) {
                    android.util.Log.e("BeatBox", "Crossfade monitoring error: ${e.message}", e)
                    break
                }
                delay(nextDelayMs)
            }
        }
    }

    private fun stopCrossfadeMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
    }

    fun pause() {
        isPreparing = false
        playbackIntended = false
        stopCrossfadeMonitoring()
        stopStatsTracking()
        updateVisualizerState(false)
        try { mediaPlayer?.pause(); onPlaybackStateChanged?.invoke(false); currentAudio?.let { updateMediaSession(it, false); updateNotification(it, false) } } catch (_: Exception) {}
        // Duraklatıldığı andaki konum kaydedilir; kart 5 saniyelik dilime
        // bağlı kalmaz.
        saveResumePoint()
    }

    /** Son çalınan şarkının konumunu tercihlere yazar (devam kartı için). */
    private fun saveResumePoint() {
        val audio = currentAudio ?: return
        val position = getCurrentPosition()
        if (position <= 0) return
        try {
            getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
                .edit()
                .putLong("resume_id", audio.id)
                .putInt("resume_position", position)
                .apply()
        } catch (e: Exception) {
            android.util.Log.w("BeatBox", "Error saving resume point: ${e.message}")
        }
    }

    fun resume() {
        if (requestAudioFocus()) {
            try {
                playbackIntended = true
                mediaPlayer?.start()
                onPlaybackStateChanged?.invoke(true)
                startStatsTracking()
                updateVisualizerState(true)
                mediaPlayer?.let { startCrossfadeMonitoring(it) }
                currentAudio?.let { audio ->
                    startForegroundSafe(buildNotification(audio, true))
                    ensureStartedForPlayback()
                    updateMediaSession(audio, true)
                }
            } catch (_: Exception) {}
        }
    }

    fun seekTo(pos: Int) { 
        try { 
            mediaPlayer?.let { player ->
                // Only seek if player is in valid state
                if (player.isPlaying || currentAudio != null) {
                    val actualDur = try { player.duration } catch (_: Exception) { currentAudio?.duration?.toInt() ?: 0 }
                    val maxSeek = if (actualDur > 1000) actualDur - 600 else actualDur
                    val safePos = if (maxSeek > 0) pos.coerceIn(0, maxSeek) else pos.coerceAtLeast(0)
                    player.seekTo(safePos)
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("BeatBox", "seekTo failed: ${e.message}")
        } 
    }
    
    fun getCurrentPosition(): Int = try { 
        mediaPlayer?.let { player ->
            // Check if player is in valid state before getting position
            if (player.isPlaying || currentAudio != null) {
                player.currentPosition
            } else {
                0
            }
        } ?: 0
    } catch (e: Exception) { 
        android.util.Log.w("BeatBox", "getCurrentPosition failed: ${e.message}")
        0 
    }
    
    fun getDuration(): Int = try {
        mediaPlayer?.let { player ->
            try {
                // Try to get duration from MediaPlayer
                val d = player.duration
                if (d > 0) {
                    return d
                }
            } catch (e: IllegalStateException) {
                // Player not in valid state, fall back to metadata
                android.util.Log.v("BeatBox", "MediaPlayer not ready for getDuration, using metadata")
            }
        }
        // Fallback to cached duration from metadata
        currentAudio?.duration?.toInt() ?: 0
    } catch (e: Exception) {
        android.util.Log.w("BeatBox", "getDuration failed: ${e.message}")
        currentAudio?.duration?.toInt() ?: 0
    }
    fun isPlaying(): Boolean = try { mediaPlayer?.isPlaying == true } catch (_: Exception) { false }
    fun setVolume(v: Float) { try { mediaPlayer?.setVolume(v, v) } catch (_: Exception) {} }
    
    fun setLyricsPositionCallback(callback: (Long) -> Unit) {
        lyricsPositionCallback = callback
        startPositionUpdates()
    }
    
    fun removeLyricsPositionCallback() {
        lyricsPositionCallback = null
        positionUpdateJob?.cancel()
        positionUpdateJob = null
    }
    
    /**
     * ListenBrainz scrobbling: parça başlarken "şimdi çalıyor", eşik
     * aşıldığında tek bir "listen" gönderir.
     *
     * Eşik parçanın yarısı (en fazla 4 dakika); 30 saniyeden kısa parçalar
     * scrobble edilmez. Ayar kapalıysa hiçbir istek yapılmaz.
     */
    private fun startScrobbling(audio: AudioFile) {
        scrobbleJob?.cancel()
        val prefs = getSharedPreferences(ListenBrainzSettings.PREFS_NAME, Context.MODE_PRIVATE)
        val settings = ListenBrainzSettings.load(prefs)
        if (!settings.enabled || settings.token.isBlank()) return
        scrobbleJob = serviceScope.launch {
            if (settings.nowPlaying) {
                ListenBrainzClient.submitNowPlaying(settings.token, audio)
            }
            val threshold = ListenBrainzClient.scrobbleThresholdMs(audio.duration)
            if (threshold == Long.MAX_VALUE) return@launch
            while (isActive) {
                if (currentAudio?.id != audio.id) return@launch
                if (getCurrentPosition().toLong() >= threshold) {
                    ListenBrainzClient.submitListen(
                        settings.token,
                        audio,
                        System.currentTimeMillis() / 1000L
                    )
                    return@launch
                }
                delay(2_000)
            }
        }
    }

    private fun startPositionUpdates() {
        // Cancel existing job if any
        positionUpdateJob?.cancel()
        
        // Start new position update coroutine
        positionUpdateJob = serviceScope.launch {
            while (isActive) {
                val callback = lyricsPositionCallback ?: break
                val playing = isPlaying()
                if (playing) {
                    callback.invoke(getCurrentPosition().toLong())
                }
                delay(if (playing) 100L else 500L)
            }
        }
    }

    private fun updateVisualizerState(playing: Boolean = isPlaying()) {
        val shouldEnable = uiForeground && playing
        if (!shouldEnable) {
            currentBeatPulse = 0f
            spectrumAnalyzer.reset()
        }
        try {
            if (visualizer?.enabled != shouldEnable) {
                visualizer?.enabled = shouldEnable
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setUiForeground(foreground: Boolean) {
        uiForeground = foreground
        updateVisualizerState()
    }

    private fun updateMediaSession(audio: AudioFile, playing: Boolean) {
        try {
            val albumArt = bitmapCache.get(audio.id)
            if (albumArt == null) {
                loadArtAsync(audio, playing)
            }
            
            val metadataBuilder = MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, audio.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, audio.artist)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, audio.duration)
            
            if (albumArt != null) {
                metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, albumArt)
            }
            
            mediaSession.setMetadata(metadataBuilder.build())
            mediaSession.setPlaybackState(PlaybackStateCompat.Builder()
                .setState(if (playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED, getCurrentPosition().toLong(), if (playing) playbackSpeed else 0f)
                .setActions(PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or PlaybackStateCompat.ACTION_SEEK_TO or PlaybackStateCompat.ACTION_STOP)
                .build())
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(channelId, "Neuro", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }

    private fun buildNotification(audio: AudioFile, playing: Boolean): Notification {
        // Only use cached album art for notification - don't block to load it
        val albumArt = bitmapCache.get(audio.id)
        val strings = Strings(appLanguageOf(this))
        
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(audio.title)
            .setContentText(audio.artist)
            .setSmallIcon(R.drawable.ic_notification_music)
            .setLargeIcon(albumArt)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 
                    0, 
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }, 
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setShowWhen(false)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
                    .setShowCancelButton(false)
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    strings.get("previous"),
                    actionIntent(ACTION_PREV)
                ).build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (playing) strings.get("pause") else strings.get("play"),
                    actionIntent(if (playing) ACTION_PAUSE else ACTION_PLAY)
                ).build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_media_next,
                    strings.get("next"),
                    actionIntent(ACTION_NEXT)
                ).build()
            )
            .setDeleteIntent(actionIntent(ACTION_STOP))
            .setOngoing(playing || isPreparing || playbackIntended)
            .build()
    }

    private fun buildIdleNotification(): Notification {
        val strings = Strings(appLanguageOf(this))
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle(strings.get("app_name"))
            .setSmallIcon(R.drawable.ic_notification_music)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build()
    }

    private fun startForegroundSafe(notification: Notification) {
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, notificationId, notification, type)
        } catch (e: Exception) {
            Log.e("BeatBox", "Error starting foreground service: ${e.message}")
        }
    }

    private fun loadAlbumArt(audio: AudioFile): Bitmap? {
        return try {
            // First try: Load from album art URI
            val uri = ContentUris.withAppendedId("content://media/external/audio/albumart".toUri(), audio.albumId)
            val bitmap = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    contentResolver.loadThumbnail(uri, android.util.Size(512, 512), null)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                    val source = ImageDecoder.createSource(contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.setTargetSampleSize(
                            calculateInSampleSize(info.size.width, info.size.height, 512)
                        )
                    }
                }
                else -> ArtworkDecoder.decode(this, uri, 512)
            }
            
            // Cache the loaded bitmap
            if (bitmap != null) {
                bitmapCache.put(audio.id, bitmap)
            }
            
            bitmap
        } catch (e: Exception) { 
            android.util.Log.w("BeatBox", "Failed to load album art from URI for ${audio.title}, trying embedded art: ${e.message}")
            
            // Second try: Extract embedded album art from audio file with timeout
            var retriever: MediaMetadataRetriever? = null
            try {
                // Use withTimeout to prevent ANR from slow metadata extraction
                val timeoutMillis = 5000L // 5 second timeout
                val startTime = System.currentTimeMillis()
                
                retriever = MediaMetadataRetriever()
                
                // Try to set data source - this can take a long time for some files
                try {
                    if (audio.uri.scheme.equals("http", ignoreCase = true) || audio.uri.scheme.equals("https", ignoreCase = true)) {
                        retriever.setDataSource(audio.uri.toString(), HashMap())
                    } else {
                        // For file URIs, use file descriptor for better performance
                        contentResolver.openFileDescriptor(audio.uri, "r")?.use { pfd ->
                            retriever.setDataSource(pfd.fileDescriptor)
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("BeatBox", "Failed to set data source for ${audio.title}: ${e.message}")
                    return null
                }
                
                // Check if we've already exceeded timeout during setDataSource
                if (System.currentTimeMillis() - startTime > timeoutMillis) {
                    android.util.Log.w("BeatBox", "Timeout during setDataSource for ${audio.title}")
                    return null
                }
                
                // Extract album art - this can also be slow
                val art = retriever.embeddedPicture
                
                // Check timeout again
                if (System.currentTimeMillis() - startTime > timeoutMillis) {
                    android.util.Log.w("BeatBox", "Timeout during embeddedPicture extraction for ${audio.title}")
                    return null
                }
                
                if (art != null) {
                    val bitmap = ArtworkDecoder.decode(art, 512)
                    if (bitmap != null) {
                        bitmapCache.put(audio.id, bitmap)
                        android.util.Log.d("BeatBox", "Successfully loaded embedded album art for ${audio.title} in ${System.currentTimeMillis() - startTime}ms")
                    }
                    bitmap
                } else {
                    android.util.Log.w("BeatBox", "No embedded album art found for ${audio.title}")
                    null
                }
            } catch (e2: Exception) {
                android.util.Log.e("BeatBox", "Failed to load embedded album art for ${audio.title}: ${e2.message}")
                null
            } finally {
                // CRITICAL: Always release retriever in finally block
                try {
                    retriever?.release()
                } catch (e: Exception) {
                    android.util.Log.e("BeatBox", "Error releasing MediaMetadataRetriever: ${e.message}")
                }
            }
        }
    }

    private fun updateNotification(audio: AudioFile, playing: Boolean) {
        try {
            val notification = buildNotification(audio, playing)
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (playing) {
                startForegroundSafe(notification)
            } else {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                notificationManager.notify(notificationId, notification)
            }
        } catch (e: Exception) {
            Log.e("BeatBox", "Error updating notification: ${e.message}")
        }
    }

    private fun actionIntent(action: String) = PendingIntent.getForegroundService(
        this,
        action.hashCode(),
        Intent(this, MediaPlaybackService::class.java).apply { this.action = action },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        trimImageCaches(level)
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.i("BeatBox", "MediaPlaybackService onDestroy")
        isPreparing = false
        playbackIntended = false
        headsetClickHandler.removeCallbacks(headsetClickRunnable)
        
        // Cancel monitoring and stats jobs
        stopCrossfadeMonitoring()
        stopStatsTracking()
        
        // Cancel position update job
        positionUpdateJob?.cancel()
        positionUpdateJob = null
        lyricsPositionCallback = null
        
        // Abandon audio focus
        abandonAudioFocus()
        
        // Release equalizer resources
        releaseEQ()

        // Cancel all coroutines after asynchronous effect cleanup was scheduled
        serviceScope.cancel()
        
        // Unregister receivers safely
        if (noisyRegistered) {
            try { 
                unregisterReceiver(noisyReceiver)
                noisyRegistered = false
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        if (headsetRegistered) {
            try { 
                unregisterReceiver(headsetReceiver)
                headsetRegistered = false
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        // Unregister content observer
        volumeObserver?.let { observer ->
            try {
                contentResolver.unregisterContentObserver(observer)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        audioDeviceCallback?.let { cb ->
            runCatching { audioManager.unregisterAudioDeviceCallback(cb) }
            audioDeviceCallback = null
        }
        
        // Release media player
        try { 
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Release media session
        try { 
            mediaSession.release() 
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        const val ACTION_PLAY = "com.blackstack.beatbox.PLAY"
        const val ACTION_PAUSE = "com.blackstack.beatbox.PAUSE"
        const val ACTION_NEXT = "com.blackstack.beatbox.NEXT"
        const val ACTION_PREV = "com.blackstack.beatbox.PREV"
        const val ACTION_STOP = "com.blackstack.beatbox.STOP"
        const val ACTION_REPEAT = "com.blackstack.beatbox.REPEAT"
        const val ACTION_SHUFFLE = "com.blackstack.beatbox.SHUFFLE"
        const val ACTION_FAVORITE = "com.blackstack.beatbox.FAVORITE"
        const val ACTION_SPEED = "com.blackstack.beatbox.SPEED"
        const val ACTION_EQ = "com.blackstack.beatbox.EQ"
        const val ACTION_TOGGLE = "com.blackstack.beatbox.TOGGLE"
        const val ACTION_KEEP_ALIVE = "com.blackstack.beatbox.KEEP_ALIVE"
    }
}

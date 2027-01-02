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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.metadata.stripParentheticals

/**
 * ViewModel for managing lyrics state and playback synchronization
 *
 * The provider is nullable because the database and the DAO are created lazily:
 * if that fails the screen still has to render an error instead of crashing.
 */
class LyricsViewModel(
    private val lyricsProvider: LyricsProvider?,
    private val strings: Strings
) : ViewModel() {
    
    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()
    
    private val _currentLineIndex = MutableStateFlow(0)
    val currentLineIndex: StateFlow<Int> = _currentLineIndex.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()
    private var loadJob: Job? = null
    
    /**
     * Loads lyrics for the specified audio file
     * 
     * @param audio The audio file to load lyrics for
     */
    fun loadLyrics(audio: AudioFile) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val provider = lyricsProvider
            if (provider == null) {
                _lyricsState.value = LyricsState.Error(strings.get("lyrics_service_unavailable"))
                return@launch
            }
            _lyricsState.value = LyricsState.Loading
            provider.getLyrics(audio).fold(
                onSuccess = { lyrics ->
                    _lyricsState.value = LyricsState.Success(lyrics)
                },
                onFailure = { error ->
                    _lyricsState.value = LyricsState.Error(error.message ?: strings.get("unknown_error"))
                }
            )
        }
    }
    
    /**
     * Allows searching for lyrics manually with custom track/artist search query
     */
    fun searchLyricsManually(
        trackName: String,
        artistName: String,
        songId: Long? = null,
        prefs: LyricsPreferences? = null,
    ) {
        loadJob?.cancel()
        val cleanTrack = stripParentheticals(trackName)
        val cleanArtist = stripParentheticals(artistName)
        val effectivePrefs = prefs ?: LyricsPreferences(
            enabledProviders = LyricsPreferences.DEFAULT_ENABLED,
            textSizeSp = LyricsPreferences.DEFAULT_TEXT_SIZE,
            glowEnabled = true,
            clickToSeek = true,
        )
        loadJob = viewModelScope.launch {
            _lyricsState.value = LyricsState.Loading
            try {
                val lyrics = withContext(Dispatchers.IO) {
                    MultiProviderLyricsClient.fetchBestSyncedLyrics(
                        originalTrack = cleanTrack,
                        originalArtist = cleanArtist,
                        durationMs = 0L,
                        album = null,
                        prefs = effectivePrefs,
                        skipCache = true,
                        preferredLang = strings.lang.code,
                    )
                }
                if (lyrics != null) {
                    val source = lyrics.metadata.source ?: "api"
                    if (songId != null) {
                        withContext(Dispatchers.IO) {
                            runCatching { lyricsProvider?.cacheLyrics(songId, lyrics, source) }
                        }
                    }
                    _lyricsState.value = LyricsState.Success(lyrics)
                } else {
                    _lyricsState.value = LyricsState.Error(strings.get("lyrics_not_found"))
                }
            } catch (e: Exception) {
                _lyricsState.value = LyricsState.Error(e.message ?: strings.get("lyrics_search_error"))
            }
        }
    }

    /** Saves user-edited raw LRC/MLX/plain lyrics with source `"User"`. */
    fun saveEditedLyrics(audio: AudioFile, rawText: String): Boolean {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return false
        val parsed = LRCParser.parse(trimmed).getOrNull()?.let {
            it.copy(
                metadata = it.metadata.copy(
                    title = it.metadata.title ?: audio.title,
                    artist = it.metadata.artist ?: audio.artist,
                    album = it.metadata.album ?: audio.albumName,
                    source = "User",
                ),
            )
        } ?: run {
            val plainLines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (plainLines.isEmpty()) return false
            SyncedLyrics(
                lines = plainLines.mapIndexed { idx, text -> SyncedLyricsLine(idx * 3000L, text) },
                metadata = LyricsMetadata(
                    title = audio.title,
                    artist = audio.artist,
                    album = audio.albumName,
                    source = "User",
                ),
            )
        }
        _lyricsState.value = LyricsState.Success(parsed)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { lyricsProvider?.cacheLyrics(audio.id, parsed, "User") }
        }
        return true
    }

    /**
     * Updates the current playback position and finds the corresponding lyrics line
     * 
     * @param positionMs Current playback position in milliseconds
     */
    fun updatePlaybackPosition(positionMs: Long) {
        val state = _lyricsState.value
        if (state is LyricsState.Success) {
            val newIndex = findCurrentLineIndex(state.lyrics.lines, positionMs)
            if (newIndex != _currentLineIndex.value) {
                _currentLineIndex.value = newIndex
            }
        }
    }
    
    /**
     * Translates the currently loaded lyrics into [targetLang] and persists
     * them offline in Room using the lossless MLX format.
     */
    fun translateCurrentLyrics(
        audio: AudioFile,
        targetLang: AppLanguage,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val current = (_lyricsState.value as? LyricsState.Success)?.lyrics ?: run {
            onComplete(false)
            return
        }
        if (_isTranslating.value) return
        _isTranslating.value = true
        viewModelScope.launch {
            val result = LyricsTranslator.translateLyrics(current, targetLang)
            result.fold(
                onSuccess = { translated ->
                    _lyricsState.value = LyricsState.Success(translated)
                    withContext(Dispatchers.IO) {
                        runCatching {
                            lyricsProvider?.cacheLyrics(
                                audio.id,
                                translated,
                                translated.metadata.source ?: "api",
                            )
                        }
                    }
                    _isTranslating.value = false
                    onComplete(true)
                },
                onFailure = {
                    _isTranslating.value = false
                    onComplete(false)
                },
            )
        }
    }

    /**
     * Retries loading lyrics after an error
     * 
     * @param audio The audio file to retry loading lyrics for
     */
    fun retry(audio: AudioFile) {
        loadLyrics(audio)
    }

    /** Seçilen sürüm adayını ayrıştırır, önbelleğe yazar ve ekrana uygular. */
    fun applyCandidate(audio: AudioFile, candidate: LyricsCandidateItem) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val provider = lyricsProvider ?: return@launch
            _lyricsState.value = LyricsState.Loading
            val parsed = provider.parseAndCacheCandidate(audio.id, audio, candidate)
            if (parsed != null) {
                _lyricsState.value = LyricsState.Success(parsed)
            } else {
                _lyricsState.value = LyricsState.Error(strings.get("lyrics_not_found"))
            }
        }
    }

    /** Kullanıcının Tap-to-Sync ile zamanladığı satırları önbelleğe kaydeder. */
    fun saveManualSyncedLyrics(audio: AudioFile, lines: List<SyncedLyricsLine>, source: String = "manual") {
        if (lines.isEmpty()) return
        val updated = SyncedLyrics(
            lines = lines,
            metadata = LyricsMetadata(
                title = audio.title,
                artist = audio.artist,
                album = audio.albumName,
                source = source,
            ),
        )
        _lyricsState.value = LyricsState.Success(updated)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { lyricsProvider?.cacheLyrics(audio.id, updated, source) }
        }
    }

    /** Çevrim içi aday listesini yükler (çoklu sürüm seçici). */
    suspend fun loadCandidates(audio: AudioFile): List<LyricsCandidateItem> =
        lyricsProvider?.searchCandidates(audio).orEmpty()

    /**
     * Önbelleği atlayarak sözleri yeniden getirir.
     *
     * Farklı bir sağlayıcı seçildikten veya kaynak değiştirildikten sonra
     * kullanıcının "önbelleği yok say" eylemidir.
     */
    fun refresh(audio: AudioFile) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            lyricsProvider?.clearCache(audio.id)
            _lyricsState.value = LyricsState.Loading
            val provider = lyricsProvider
            if (provider == null) {
                _lyricsState.value = LyricsState.Error(strings.get("lyrics_service_unavailable"))
                return@launch
            }
            provider.getLyrics(audio).fold(
                onSuccess = { lyrics ->
                    _lyricsState.value = LyricsState.Success(lyrics)
                },
                onFailure = { error ->
                    _lyricsState.value = LyricsState.Error(error.message ?: strings.get("unknown_error"))
                }
            )
        }
    }
    
    /**
     * Finds the index of the current lyrics line using binary search
     * Returns the highest index where the line's timestamp is <= playback position
     * 
     * @param lines List of synced lyrics lines
     * @param positionMs Current playback position in milliseconds
     * @return Index of the current line
     */
    private fun findCurrentLineIndex(lines: List<SyncedLyricsLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return 0
        
        var left = 0
        var right = lines.size - 1
        var result = 0
        
        while (left <= right) {
            val mid = (left + right) / 2
            if (lines[mid].timestampMs <= positionMs) {
                result = mid
                left = mid + 1
            } else {
                right = mid - 1
            }
        }
        
        return result
    }
}

/**
 * Sealed class representing the state of lyrics loading
 */
sealed class LyricsState {
    object Idle : LyricsState()
    object Loading : LyricsState()
    data class Success(val lyrics: SyncedLyrics) : LyricsState()
    data class Error(val message: String) : LyricsState()
}

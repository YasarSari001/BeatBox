package com.blackstack.beatbox.listentogether

import android.content.Context
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.metadata.SongMetadataCandidate
import com.blackstack.beatbox.metadata.SongMetadataCoreMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class ListenTogetherRole { NONE, HOST, LISTENER }

enum class ListenConnectionState { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING, ERROR }

enum class ListenerPlaybackMode { NONE, LOCAL_MATCH, LIVE_STREAM }

data class ReactionEvent(
    val id: Long,
    val displayName: String,
    val emoji: String,
)

data class ListenTogetherUiState(
    val role: ListenTogetherRole = ListenTogetherRole.NONE,
    val connectionState: ListenConnectionState = ListenConnectionState.DISCONNECTED,
    val roomCode: String = "",
    val pin: String = "",
    val displayName: String = "",
    val activeBrokerUrl: String = "",
    val participants: List<RoomParticipant> = emptyList(),
    val currentTrack: SharedTrackMeta? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val bufferProgress: Float = 0f,
    val playbackMode: ListenerPlaybackMode = ListenerPlaybackMode.NONE,
    val streamVolume: Float = 1f,
    val rttMs: Long = 0L,
    val lastReaction: ReactionEvent? = null,
    val errorKey: String? = null,
    val kicked: Boolean = false,
    val roomClosedByHost: Boolean = false,
) {
    val isActive: Boolean get() = role != ListenTogetherRole.NONE && roomCode.isNotBlank()
}

/**
 * Coordinates worldwide end-to-end encrypted Listen Together sessions.
 *
 * - Host broadcasts metadata + playback state, and streams encrypted 16 KB audio chunks
 *   once on the room's MQTT topic whenever any listener lacks a local copy (1-to-N multicast).
 * - Listener checks local library first via [SongMetadataCoreMatcher.pickBest] for zero-bandwidth
 *   instant sync, and falls back to live encrypted progressive streaming seamlessly.
 */
object ListenTogetherManager {
    private const val PREFS_NAME = "BeatBoxSettings"
    private const val KEY_DISPLAY_NAME = "lt_display_name"
    private const val KEY_CUSTOM_SERVER = "lt_custom_server"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _uiState = MutableStateFlow(ListenTogetherUiState())
    val uiState: StateFlow<ListenTogetherUiState> = _uiState.asStateFlow()

    private var transport: ListenTogetherTransport? = null
    private var streamPlayer: ListenTogetherStreamPlayer? = null
    private var sessionKey: ByteArray? = null
    private var topicBase: String = ""
    private var selfUserId: String = UUID.randomUUID().toString().replace("-", "").take(12)

    private var preparedHostTrackId: String? = null
    private var preparedHostAudio: PreparedBroadcastAudio? = null
    private var preparedHostMeta: SharedTrackMeta? = null
    private var streamJob: Job? = null
    private var pingJob: Job? = null
    private var reactionSeq: Long = 0L

    private val clockSync = ClockSyncTracker()
    private val participantsMap = ConcurrentHashMap<String, RoomParticipant>()
    private val lastStreamedTrackId = java.util.concurrent.atomic.AtomicReference<String?>(null)
    private var lastListenerState: PlaybackSyncState? = null
    private var listenerLibraryProvider: () -> List<AudioFile> = { emptyList() }
    private var listenerPlayLocal: ((AudioFile, Long, Boolean) -> Unit)? = null
    private var listenerPauseLocal: (() -> Unit)? = null
    private var listenerControlLocal: ((Boolean, Long, Boolean) -> Unit)? = null
    private var listenerLocalPos: (() -> Long)? = null
    private var listenerMatchedSongId: Long? = null

    fun savedDisplayName(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DISPLAY_NAME, null)
            .orEmpty()

    fun savedCustomServer(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_SERVER, null)
            .orEmpty()

    fun savePreferences(context: Context, displayName: String, customServer: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_DISPLAY_NAME, displayName.trim())
            .putString(KEY_CUSTOM_SERVER, customServer.trim())
            .apply()
    }

    fun createRoom(
        context: Context,
        displayName: String,
        pin: String,
        customServerUrl: String?,
        currentAudio: AudioFile?,
        isPlaying: Boolean,
        positionMs: Long,
    ) {
        val cleanName = displayName.trim().ifBlank { "Host" }
        val cleanPin = pin.trim()
        savePreferences(context, cleanName, customServerUrl.orEmpty())
        teardownInternal()

        val roomCode = ListenTogetherCrypto.generateRoomCode()
        selfUserId = UUID.randomUUID().toString().replace("-", "").take(12)
        sessionKey = ListenTogetherCrypto.deriveKey(roomCode, cleanPin)
        topicBase = ListenTogetherCrypto.deriveTopicBase(roomCode)
        participantsMap.clear()
        val hostParticipant = RoomParticipant(selfUserId, cleanName, isHost = true, lastSeenMs = System.currentTimeMillis())
        participantsMap[selfUserId] = hostParticipant

        _uiState.value = ListenTogetherUiState(
            role = ListenTogetherRole.HOST,
            connectionState = ListenConnectionState.CONNECTING,
            roomCode = roomCode,
            pin = cleanPin,
            displayName = cleanName,
            participants = listOf(hostParticipant),
        )

        val ctrlTopic = "$topicBase/ctrl"
        val t = ListenTogetherTransport(
            customBrokerUrl = customServerUrl,
            subscribeTopics = listOf(ctrlTopic),
            onConnected = { url ->
                _uiState.update {
                    it.copy(
                        connectionState = ListenConnectionState.CONNECTED,
                        activeBrokerUrl = url,
                        errorKey = null,
                    )
                }
                broadcastRoster()
                if (currentAudio != null) {
                    publishHostPlayback(context, currentAudio, isPlaying, positionMs, forceTrackMeta = true)
                }
            },
            onDisconnected = { reconnecting ->
                _uiState.update {
                    it.copy(
                        connectionState = if (reconnecting) {
                            ListenConnectionState.RECONNECTING
                        } else {
                            ListenConnectionState.DISCONNECTED
                        },
                    )
                }
            },
            onMessage = { topic, payload -> handleIncoming(context, topic, payload) },
            onFatalError = {
                _uiState.update {
                    it.copy(
                        connectionState = ListenConnectionState.ERROR,
                        errorKey = "listen_together_error",
                    )
                }
            },
        )
        transport = t
        t.connect()
    }

    fun joinRoom(
        context: Context,
        roomCodeInput: String,
        pin: String,
        displayName: String,
        customServerUrl: String?,
        localLibraryProvider: () -> List<AudioFile>,
        onPlayLocal: (song: AudioFile, positionMs: Long, isPlaying: Boolean) -> Unit,
        onPauseLocal: () -> Unit,
        onControlLocal: (isPlaying: Boolean, targetPosMs: Long, forceSeek: Boolean) -> Unit,
        getLocalPositionMs: () -> Long,
    ) {
        val code = ListenTogetherCrypto.normalizeRoomCode(roomCodeInput)
        if (!ListenTogetherCrypto.isValidRoomCode(code)) {
            _uiState.update { it.copy(errorKey = "listen_together_invalid_code") }
            return
        }
        val cleanName = displayName.trim().ifBlank { "Listener" }
        val cleanPin = pin.trim()
        savePreferences(context, cleanName, customServerUrl.orEmpty())
        teardownInternal()

        listenerLibraryProvider = localLibraryProvider
        listenerPlayLocal = onPlayLocal
        listenerPauseLocal = onPauseLocal
        listenerControlLocal = onControlLocal
        listenerLocalPos = getLocalPositionMs
        listenerMatchedSongId = null

        selfUserId = UUID.randomUUID().toString().replace("-", "").take(12)
        sessionKey = ListenTogetherCrypto.deriveKey(code, cleanPin)
        topicBase = ListenTogetherCrypto.deriveTopicBase(code)
        clockSync.reset()
        streamPlayer = ListenTogetherStreamPlayer(context.applicationContext) { msg ->
            _uiState.update { it.copy(errorKey = "listen_together_error") }
            android.util.Log.w("ListenTogether", "Stream error: $msg")
        }

        _uiState.value = ListenTogetherUiState(
            role = ListenTogetherRole.LISTENER,
            connectionState = ListenConnectionState.CONNECTING,
            roomCode = code,
            pin = cleanPin,
            displayName = cleanName,
        )

        val ctrlTopic = "$topicBase/ctrl"
        val audioTopic = "$topicBase/audio"
        val t = ListenTogetherTransport(
            customBrokerUrl = customServerUrl,
            subscribeTopics = listOf(ctrlTopic, audioTopic),
            onConnected = { url ->
                _uiState.update {
                    it.copy(
                        connectionState = ListenConnectionState.CONNECTED,
                        activeBrokerUrl = url,
                        errorKey = null,
                    )
                }
                sendControl(ListenControlMessage.JoinAnnounce(selfUserId, cleanName))
                startListenerPings()
            },
            onDisconnected = { reconnecting ->
                _uiState.update {
                    it.copy(
                        connectionState = if (reconnecting) {
                            ListenConnectionState.RECONNECTING
                        } else {
                            ListenConnectionState.DISCONNECTED
                        },
                    )
                }
            },
            onMessage = { topic, payload -> handleIncoming(context, topic, payload) },
            onFatalError = {
                _uiState.update {
                    it.copy(
                        connectionState = ListenConnectionState.ERROR,
                        errorKey = "listen_together_error",
                    )
                }
            },
        )
        transport = t
        t.connect()
    }

    fun publishHostPlayback(
        context: Context,
        audio: AudioFile?,
        isPlaying: Boolean,
        positionMs: Long,
        forceTrackMeta: Boolean = false,
    ) {
        if (_uiState.value.role != ListenTogetherRole.HOST || audio == null) return
        val trackId = trackIdFor(audio)
        scope.launch {
            val needPrep = forceTrackMeta || preparedHostTrackId != trackId || preparedHostMeta == null
            if (needPrep) {
                if (preparedHostTrackId != trackId) {
                    streamJob?.cancel()
                    lastStreamedTrackId.set(null)
                    preparedHostAudio?.file?.let { runCatching { it.delete() } }
                    preparedHostAudio = null
                    preparedHostMeta = null
                    preparedHostTrackId = trackId
                }
                val prep = preparedHostAudio ?: AudioStreamPrep.prepare(context.applicationContext, audio, trackId)
                if (prep != null) {
                    val chunkSize = ListenTogetherProtocol.DEFAULT_CHUNK_SIZE
                    val totalChunks = ((prep.totalBytes + chunkSize - 1L) / chunkSize).toInt().coerceAtLeast(1)
                    val meta = SharedTrackMeta(
                        trackId = trackId,
                        title = audio.title,
                        artist = audio.artist,
                        album = audio.albumName.orEmpty(),
                        durationMs = audio.duration,
                        ext = prep.ext,
                        fileSizeBytes = prep.totalBytes,
                        chunkSize = chunkSize,
                        totalChunks = totalChunks,
                    )
                    preparedHostAudio = prep
                    preparedHostMeta = meta
                    _uiState.update { it.copy(currentTrack = meta, isPlaying = isPlaying, positionMs = positionMs) }
                    sendControl(ListenControlMessage.TrackMeta(meta))
                } else {
                    val meta = SharedTrackMeta(
                        trackId = trackId,
                        title = audio.title,
                        artist = audio.artist,
                        album = audio.albumName.orEmpty(),
                        durationMs = audio.duration,
                        ext = "mp3",
                        fileSizeBytes = 0L,
                        chunkSize = ListenTogetherProtocol.DEFAULT_CHUNK_SIZE,
                        totalChunks = 0,
                    )
                    preparedHostMeta = meta
                    _uiState.update { it.copy(currentTrack = meta, isPlaying = isPlaying, positionMs = positionMs) }
                    sendControl(ListenControlMessage.TrackMeta(meta))
                }
            } else {
                _uiState.update { it.copy(isPlaying = isPlaying, positionMs = positionMs) }
            }

            sendControl(
                ListenControlMessage.HostState(
                    PlaybackSyncState(
                        trackId = trackId,
                        isPlaying = isPlaying,
                        positionMs = positionMs.coerceAtLeast(0L),
                        hostTimeMs = System.currentTimeMillis(),
                    ),
                ),
            )
        }
    }

    fun kickParticipant(targetUserId: String) {
        if (_uiState.value.role != ListenTogetherRole.HOST) return
        if (targetUserId == selfUserId) return
        participantsMap.remove(targetUserId)
        sendControl(ListenControlMessage.KickUser(targetUserId))
        broadcastRoster()
    }

    fun sendReaction(emoji: String) {
        val state = _uiState.value
        if (!state.isActive) return
        sendControl(ListenControlMessage.Reaction(selfUserId, state.displayName, emoji))
    }

    fun setStreamVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _uiState.update { it.copy(streamVolume = clamped) }
        scope.launch { streamPlayer?.setVolume(clamped) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorKey = null, kicked = false, roomClosedByHost = false) }
    }

    fun leaveOrClose() {
        val role = _uiState.value.role
        if (role == ListenTogetherRole.HOST) {
            sendControl(ListenControlMessage.RoomClosed(selfUserId))
        } else if (role == ListenTogetherRole.LISTENER) {
            sendControl(ListenControlMessage.LeaveNotice(selfUserId))
        }
        teardownInternal()
        _uiState.value = ListenTogetherUiState()
    }

    private fun teardownInternal() {
        streamJob?.cancel()
        pingJob?.cancel()
        transport?.disconnect()
        transport = null
        val sp = streamPlayer
        streamPlayer = null
        if (sp != null) {
            scope.launch { sp.release() }
        }
        preparedHostAudio?.file?.let { runCatching { it.delete() } }
        preparedHostAudio = null
        preparedHostMeta = null
        preparedHostTrackId = null
        lastStreamedTrackId.set(null)
        lastListenerState = null
        listenerMatchedSongId = null
        participantsMap.clear()
        sessionKey = null
        topicBase = ""
        clockSync.reset()
    }

    private fun sendControl(msg: ListenControlMessage) {
        val key = sessionKey ?: return
        val t = transport ?: return
        val json = ListenTogetherProtocol.encodeControl(msg)
        val encrypted = ListenTogetherCrypto.encrypt(json.toByteArray(Charsets.UTF_8), key)
        t.publish("$topicBase/ctrl", encrypted)
    }

    private fun broadcastRoster() {
        val list = participantsMap.values.sortedWith(compareByDescending<RoomParticipant> { it.isHost }.thenBy { it.displayName })
        _uiState.update { it.copy(participants = list) }
        sendControl(ListenControlMessage.Roster(selfUserId, list))
    }

    private fun startListenerPings() {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (isActive && _uiState.value.role == ListenTogetherRole.LISTENER) {
                sendControl(ListenControlMessage.Ping(selfUserId, System.currentTimeMillis()))
                delay(10_000L)
            }
        }
    }

    private fun handleIncoming(context: Context, topic: String, rawCiphertext: ByteArray) {
        val key = sessionKey ?: return
        val plain = ListenTogetherCrypto.decrypt(rawCiphertext, key) ?: return
        if (topic.endsWith("/audio")) {
            handleAudioChunk(plain)
            return
        }
        val msg = ListenTogetherProtocol.decodeControl(plain.decodeToString()) ?: return
        val role = _uiState.value.role

        when (msg) {
            is ListenControlMessage.JoinAnnounce -> {
                if (role == ListenTogetherRole.HOST) {
                    participantsMap[msg.userId] = RoomParticipant(msg.userId, msg.displayName, isHost = false, System.currentTimeMillis())
                    broadcastRoster()
                    preparedHostMeta?.let { sendControl(ListenControlMessage.TrackMeta(it)) }
                    val cur = _uiState.value
                    cur.currentTrack?.let { tr ->
                        sendControl(
                            ListenControlMessage.HostState(
                                PlaybackSyncState(tr.trackId, cur.isPlaying, cur.positionMs, System.currentTimeMillis()),
                            ),
                        )
                    }
                }
            }
            is ListenControlMessage.LeaveNotice -> {
                if (role == ListenTogetherRole.HOST) {
                    participantsMap.remove(msg.userId)
                    broadcastRoster()
                }
            }
            is ListenControlMessage.Roster -> {
                _uiState.update { it.copy(participants = msg.participants) }
            }
            is ListenControlMessage.TrackMeta -> {
                if (role == ListenTogetherRole.LISTENER) {
                    handleListenerTrackMeta(msg.meta)
                }
            }
            is ListenControlMessage.HostState -> {
                if (role == ListenTogetherRole.LISTENER) {
                    handleListenerHostState(msg.state)
                }
            }
            is ListenControlMessage.RequestAudio -> {
                if (role == ListenTogetherRole.HOST && msg.trackId == preparedHostTrackId) {
                    maybeStartHostAudioStream(msg.trackId)
                }
            }
            is ListenControlMessage.KickUser -> {
                if (role == ListenTogetherRole.LISTENER && msg.targetUserId == selfUserId) {
                    teardownInternal()
                    _uiState.value = ListenTogetherUiState(kicked = true, errorKey = "listen_together_kicked")
                }
            }
            is ListenControlMessage.RoomClosed -> {
                if (role == ListenTogetherRole.LISTENER) {
                    teardownInternal()
                    _uiState.value = ListenTogetherUiState(roomClosedByHost = true, errorKey = "listen_together_room_closed")
                }
            }
            is ListenControlMessage.Ping -> {
                if (role == ListenTogetherRole.HOST) {
                    sendControl(ListenControlMessage.Pong(msg.userId, msg.clientTimeMs, System.currentTimeMillis()))
                }
            }
            is ListenControlMessage.Pong -> {
                if (role == ListenTogetherRole.LISTENER && msg.targetUserId == selfUserId) {
                    clockSync.recordPong(msg.clientTimeMs, msg.hostTimeMs, System.currentTimeMillis())
                    _uiState.update { it.copy(rttMs = clockSync.rttMs) }
                }
            }
            is ListenControlMessage.Reaction -> {
                reactionSeq++
                _uiState.update {
                    it.copy(lastReaction = ReactionEvent(reactionSeq, msg.displayName, msg.emoji))
                }
            }
        }
    }

    private fun handleListenerTrackMeta(meta: SharedTrackMeta) {
        if (_uiState.value.currentTrack?.trackId == meta.trackId &&
            _uiState.value.playbackMode != ListenerPlaybackMode.NONE
        ) {
            return
        }
        // Check local library first for zero-bandwidth sync
        val localSongs = listenerLibraryProvider()
        val matchCandidate = if (localSongs.isNotEmpty()) {
            val candidates = localSongs.map { s ->
                SongMetadataCandidate(
                    title = s.title,
                    artist = s.artist,
                    durationSeconds = (s.duration / 1000L).toInt(),
                    album = s.albumName,
                )
            }
            val best = SongMetadataCoreMatcher.pickBest(
                queryTitle = meta.title,
                queryArtist = meta.artist,
                queryDurationMs = meta.durationMs,
                candidates = candidates,
            )
            best?.let { picked -> localSongs.firstOrNull { it.title == picked.title && it.artist == picked.artist } }
        } else {
            null
        }

        if (matchCandidate != null) {
            listenerMatchedSongId = matchCandidate.id
            scope.launch { streamPlayer?.release() }
            val state = lastListenerState?.takeIf { it.trackId == meta.trackId }
            val targetPos = state?.let { clockSync.expectedPositionMs(it, System.currentTimeMillis()) } ?: 0L
            val playing = state?.isPlaying ?: false
            _uiState.update {
                it.copy(
                    currentTrack = meta,
                    playbackMode = ListenerPlaybackMode.LOCAL_MATCH,
                    bufferProgress = 1f,
                    isPlaying = playing,
                    positionMs = targetPos,
                )
            }
            listenerPlayLocal?.invoke(matchCandidate, targetPos, playing)
        } else {
            listenerMatchedSongId = null
            listenerPauseLocal?.invoke()
            _uiState.update {
                it.copy(
                    currentTrack = meta,
                    playbackMode = ListenerPlaybackMode.LIVE_STREAM,
                    bufferProgress = 0f,
                )
            }
            if (meta.totalChunks > 0 && meta.fileSizeBytes > 0L) {
                streamPlayer?.createBuffer(meta)
                sendControl(ListenControlMessage.RequestAudio(selfUserId, meta.trackId))
            }
        }
    }

    private fun handleListenerHostState(state: PlaybackSyncState) {
        lastListenerState = state
        val expected = clockSync.expectedPositionMs(state, System.currentTimeMillis())
        _uiState.update { it.copy(isPlaying = state.isPlaying, positionMs = expected) }

        val mode = _uiState.value.playbackMode
        if (mode == ListenerPlaybackMode.LOCAL_MATCH && listenerMatchedSongId != null) {
            val localPos = listenerLocalPos?.invoke() ?: expected
            val needSeek = clockSync.needsSeekCorrection(localPos, expected)
            listenerControlLocal?.invoke(state.isPlaying, expected, needSeek)
        } else if (mode == ListenerPlaybackMode.LIVE_STREAM) {
            scope.launch {
                val sp = streamPlayer ?: return@launch
                val cur = sp.currentPositionMs()
                val needSeek = clockSync.needsSeekCorrection(cur, expected)
                sp.applySync(state.isPlaying, expected, needSeek)
            }
        }
    }

    private fun handleAudioChunk(plain: ByteArray) {
        if (_uiState.value.role != ListenTogetherRole.LISTENER) return
        val chunk = ListenTogetherProtocol.decodeAudioChunk(plain) ?: return
        val meta = _uiState.value.currentTrack?.takeIf { it.trackId == chunk.trackId } ?: return
        val sp = streamPlayer ?: return
        val buf = sp.bufferFor(chunk.trackId) ?: return
        buf.writeChunk(chunk.chunkIndex, chunk.data)
        val frac = buf.fraction
        _uiState.update { it.copy(bufferProgress = frac) }
        scope.launch {
            sp.maybeStartPrepared(meta)
            val st = lastListenerState?.takeIf { it.trackId == meta.trackId }
            if (st != null && sp.isPrepared) {
                val expected = clockSync.expectedPositionMs(st, System.currentTimeMillis())
                sp.applySync(st.isPlaying, expected, forceSeek = false)
            }
        }
    }

    private fun maybeStartHostAudioStream(trackId: String) {
        val meta = preparedHostMeta?.takeIf { it.trackId == trackId } ?: return
        val prep = preparedHostAudio ?: return
        val key = sessionKey ?: return
        val t = transport ?: return
        if (!lastStreamedTrackId.compareAndSet(null, trackId)) return

        streamJob?.cancel()
        streamJob = scope.launch {
            val buf = ByteArray(meta.chunkSize)
            prep.file.inputStream().use { input ->
                var index = 0
                while (isActive && index < meta.totalChunks) {
                    val read = readExactUpTo(input, buf)
                    if (read <= 0) break
                    val payloadBytes = if (read == buf.size) buf else buf.copyOf(read)
                    val framed = ListenTogetherProtocol.encodeAudioChunk(trackId, index, meta.totalChunks, payloadBytes)
                    val encrypted = ListenTogetherCrypto.encrypt(framed, key)
                    t.publish("$topicBase/audio", encrypted)
                    index++
                    delay(145L) // ~110 KB/s smooth worldwide pacing
                }
            }
        }
    }

    private fun readExactUpTo(input: java.io.InputStream, dest: ByteArray): Int {
        var total = 0
        while (total < dest.size) {
            val r = input.read(dest, total, dest.size - total)
            if (r <= 0) break
            total += r
        }
        return total
    }

    private fun trackIdFor(audio: AudioFile): String {
        val raw = "${audio.id}:${audio.uri}:${audio.title}"
        return MessageDigest.getInstance("SHA-1")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
            .take(16)
    }
}

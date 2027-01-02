package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.listentogether.ClockSyncTracker
import com.blackstack.beatbox.listentogether.ListenControlMessage
import com.blackstack.beatbox.listentogether.ListenTogetherCrypto
import com.blackstack.beatbox.listentogether.ListenTogetherProtocol
import com.blackstack.beatbox.listentogether.PlaybackSyncState
import com.blackstack.beatbox.listentogether.RoomParticipant
import com.blackstack.beatbox.listentogether.SharedTrackMeta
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
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import java.util.prefs.Preferences

enum class DesktopListenRole { NONE, HOST, LISTENER }

enum class DesktopListenConnectionState { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING, ERROR }

enum class DesktopListenerMode { NONE, LOCAL_MATCH, LIVE_STREAM }

data class DesktopReactionEvent(
    val id: Long,
    val displayName: String,
    val emoji: String,
)

data class DesktopListenTogetherUiState(
    val role: DesktopListenRole = DesktopListenRole.NONE,
    val connectionState: DesktopListenConnectionState = DesktopListenConnectionState.DISCONNECTED,
    val roomCode: String = "",
    val pin: String = "",
    val displayName: String = "",
    val activeBrokerUrl: String = "",
    val participants: List<RoomParticipant> = emptyList(),
    val currentTrack: SharedTrackMeta? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val bufferProgress: Float = 0f,
    val playbackMode: DesktopListenerMode = DesktopListenerMode.NONE,
    val streamVolume: Float = 1f,
    val rttMs: Long = 0L,
    val lastReaction: DesktopReactionEvent? = null,
    val errorKey: String? = null,
    val kicked: Boolean = false,
    val roomClosedByHost: Boolean = false,
) {
    val isActive: Boolean get() = role != DesktopListenRole.NONE && roomCode.isNotBlank()
}

/**
 * Coordinates worldwide end-to-end encrypted Listen Together sessions on Desktop.
 * Fully protocol-compatible with Android's ListenTogetherManager.
 */
object DesktopListenTogetherManager {
    private const val PREF_NODE = "com/blackstack/beatbox/desktop"
    private const val KEY_DISPLAY_NAME = "lt_display_name"
    private const val KEY_CUSTOM_SERVER = "lt_custom_server"

    private val prefs: Preferences by lazy { Preferences.userRoot().node(PREF_NODE) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _uiState = MutableStateFlow(DesktopListenTogetherUiState())
    val uiState: StateFlow<DesktopListenTogetherUiState> = _uiState.asStateFlow()

    private var transport: DesktopListenTogetherTransport? = null
    private var streamPlayer: DesktopListenStreamPlayer? = null
    private var sessionKey: ByteArray? = null
    private var topicBase: String = ""
    private var selfUserId: String = UUID.randomUUID().toString().replace("-", "").take(12)
    @Volatile private var outputDeviceId: String? = null

    private var preparedHostTrackId: String? = null
    private var preparedHostAudio: DesktopPreparedAudio? = null
    private var preparedHostMeta: SharedTrackMeta? = null
    private var streamJob: Job? = null
    private var pingJob: Job? = null
    private var reactionSeq: Long = 0L

    private val clockSync = ClockSyncTracker()
    private val participantsMap = ConcurrentHashMap<String, RoomParticipant>()
    private val lastStreamedTrackId = AtomicReference<String?>(null)
    private var lastListenerState: PlaybackSyncState? = null
    private var listenerTracksProvider: () -> List<Track> = { emptyList() }
    private var listenerPlayLocal: ((Track, Long, Boolean) -> Unit)? = null
    private var listenerPauseLocal: (() -> Unit)? = null
    private var listenerControlLocal: ((Boolean, Long, Boolean) -> Unit)? = null
    private var listenerLocalPos: (() -> Long)? = null
    private var listenerMatchedFilePath: String? = null

    fun savedDisplayName(): String = prefs.get(KEY_DISPLAY_NAME, "").orEmpty()

    fun savedCustomServer(): String = prefs.get(KEY_CUSTOM_SERVER, "").orEmpty()

    fun savePreferences(displayName: String, customServer: String) {
        prefs.put(KEY_DISPLAY_NAME, displayName.trim())
        prefs.put(KEY_CUSTOM_SERVER, customServer.trim())
    }

    fun setOutputDevice(deviceId: String?) {
        outputDeviceId = deviceId
        streamPlayer?.outputDeviceId = deviceId
    }

    fun createRoom(
        displayName: String,
        pin: String,
        customServerUrl: String?,
        currentTrack: Track?,
        isPlaying: Boolean,
        positionMs: Long,
    ) {
        val cleanName = displayName.trim().ifBlank { "Neuro-PC" }
        val cleanPin = pin.trim()
        savePreferences(cleanName, customServerUrl.orEmpty())
        teardownInternal()

        val roomCode = ListenTogetherCrypto.generateRoomCode()
        selfUserId = UUID.randomUUID().toString().replace("-", "").take(12)
        sessionKey = ListenTogetherCrypto.deriveKey(roomCode, cleanPin)
        topicBase = ListenTogetherCrypto.deriveTopicBase(roomCode)
        participantsMap.clear()
        val hostParticipant = RoomParticipant(
            userId = selfUserId,
            displayName = cleanName,
            isHost = true,
            lastSeenMs = System.currentTimeMillis(),
        )
        participantsMap[selfUserId] = hostParticipant

        _uiState.value = DesktopListenTogetherUiState(
            role = DesktopListenRole.HOST,
            connectionState = DesktopListenConnectionState.CONNECTING,
            roomCode = roomCode,
            pin = cleanPin,
            displayName = cleanName,
            participants = listOf(hostParticipant),
        )

        val ctrlTopic = "$topicBase/ctrl"
        val t = DesktopListenTogetherTransport(
            customBrokerUrl = customServerUrl,
            subscribeTopics = listOf(ctrlTopic),
            onConnected = { url ->
                _uiState.update {
                    it.copy(
                        connectionState = DesktopListenConnectionState.CONNECTED,
                        activeBrokerUrl = url,
                        errorKey = null,
                    )
                }
                broadcastRoster()
                if (currentTrack != null) {
                    publishHostPlayback(currentTrack, isPlaying, positionMs, forceTrackMeta = true)
                }
            },
            onDisconnected = { reconnecting ->
                _uiState.update {
                    it.copy(
                        connectionState = if (reconnecting) {
                            DesktopListenConnectionState.RECONNECTING
                        } else {
                            DesktopListenConnectionState.DISCONNECTED
                        },
                    )
                }
            },
            onMessage = { topic, payload -> handleIncoming(topic, payload) },
            onFatalError = {
                _uiState.update {
                    it.copy(
                        connectionState = DesktopListenConnectionState.ERROR,
                        errorKey = "listen_together_error",
                    )
                }
            },
        )
        transport = t
        t.connect()
    }

    fun joinRoom(
        roomCodeInput: String,
        pin: String,
        displayName: String,
        customServerUrl: String?,
        localTracksProvider: () -> List<Track>,
        onPlayLocal: (track: Track, positionMs: Long, isPlaying: Boolean) -> Unit,
        onPauseLocal: () -> Unit,
        onControlLocal: (isPlaying: Boolean, targetPosMs: Long, forceSeek: Boolean) -> Unit,
        getLocalPositionMs: () -> Long,
    ) {
        val code = ListenTogetherCrypto.normalizeRoomCode(roomCodeInput)
        if (!ListenTogetherCrypto.isValidRoomCode(code)) {
            _uiState.update { it.copy(errorKey = "listen_together_invalid_code") }
            return
        }
        val cleanName = displayName.trim().ifBlank { "Neuro-PC" }
        val cleanPin = pin.trim()
        savePreferences(cleanName, customServerUrl.orEmpty())
        teardownInternal()

        listenerTracksProvider = localTracksProvider
        listenerPlayLocal = onPlayLocal
        listenerPauseLocal = onPauseLocal
        listenerControlLocal = onControlLocal
        listenerLocalPos = getLocalPositionMs
        listenerMatchedFilePath = null

        selfUserId = UUID.randomUUID().toString().replace("-", "").take(12)
        sessionKey = ListenTogetherCrypto.deriveKey(code, cleanPin)
        topicBase = ListenTogetherCrypto.deriveTopicBase(code)
        clockSync.reset()
        streamPlayer = DesktopListenStreamPlayer { msg ->
            System.err.println("[Neuro-LT] Stream error: $msg")
            _uiState.update { it.copy(errorKey = "listen_together_error") }
        }.apply {
            outputDeviceId = this@DesktopListenTogetherManager.outputDeviceId
            setVolume(_uiState.value.streamVolume)
        }

        _uiState.value = DesktopListenTogetherUiState(
            role = DesktopListenRole.LISTENER,
            connectionState = DesktopListenConnectionState.CONNECTING,
            roomCode = code,
            pin = cleanPin,
            displayName = cleanName,
            streamVolume = _uiState.value.streamVolume,
        )

        val ctrlTopic = "$topicBase/ctrl"
        val audioTopic = "$topicBase/audio"
        val t = DesktopListenTogetherTransport(
            customBrokerUrl = customServerUrl,
            subscribeTopics = listOf(ctrlTopic, audioTopic),
            onConnected = { url ->
                _uiState.update {
                    it.copy(
                        connectionState = DesktopListenConnectionState.CONNECTED,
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
                            DesktopListenConnectionState.RECONNECTING
                        } else {
                            DesktopListenConnectionState.DISCONNECTED
                        },
                    )
                }
            },
            onMessage = { topic, payload -> handleIncoming(topic, payload) },
            onFatalError = {
                _uiState.update {
                    it.copy(
                        connectionState = DesktopListenConnectionState.ERROR,
                        errorKey = "listen_together_error",
                    )
                }
            },
        )
        transport = t
        t.connect()
    }

    fun publishHostPlayback(
        track: Track?,
        isPlaying: Boolean,
        positionMs: Long,
        forceTrackMeta: Boolean = false,
    ) {
        if (_uiState.value.role != DesktopListenRole.HOST || track == null || track.kind != MediaKind.AUDIO) return
        val trackId = trackIdFor(track)
        scope.launch {
            val needPrep = forceTrackMeta || preparedHostTrackId != trackId || preparedHostMeta == null
            if (needPrep) {
                if (preparedHostTrackId != trackId) {
                    streamJob?.cancel()
                    lastStreamedTrackId.set(null)
                    cleanupPreparedHostAudio()
                    preparedHostTrackId = trackId
                }
                val prep = preparedHostAudio ?: DesktopAudioStreamPrep.prepare(track.file, trackId)
                if (prep != null) {
                    val chunkSize = ListenTogetherProtocol.DEFAULT_CHUNK_SIZE
                    val totalChunks = ((prep.totalBytes + chunkSize - 1L) / chunkSize).toInt().coerceAtLeast(1)
                    val meta = SharedTrackMeta(
                        trackId = trackId,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        durationMs = (track.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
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
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        durationMs = (track.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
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
        if (_uiState.value.role != DesktopListenRole.HOST || targetUserId == selfUserId) return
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
        streamPlayer?.setVolume(clamped)
    }

    fun clearError() {
        _uiState.update { it.copy(errorKey = null, kicked = false, roomClosedByHost = false) }
    }

    fun leaveOrClose() {
        val role = _uiState.value.role
        if (role == DesktopListenRole.HOST) {
            sendControl(ListenControlMessage.RoomClosed(selfUserId))
        } else if (role == DesktopListenRole.LISTENER) {
            sendControl(ListenControlMessage.LeaveNotice(selfUserId))
        }
        teardownInternal()
        _uiState.value = DesktopListenTogetherUiState()
    }

    private fun cleanupPreparedHostAudio() {
        val prev = preparedHostAudio
        if (prev != null && prev.isTemp) {
            runCatching { prev.file.delete() }
        }
        preparedHostAudio = null
        preparedHostMeta = null
    }

    private fun teardownInternal() {
        streamJob?.cancel()
        pingJob?.cancel()
        transport?.disconnect()
        transport = null
        streamPlayer?.release()
        streamPlayer = null
        cleanupPreparedHostAudio()
        preparedHostTrackId = null
        lastStreamedTrackId.set(null)
        lastListenerState = null
        listenerMatchedFilePath = null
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
        val list = participantsMap.values.sortedWith(
            compareByDescending<RoomParticipant> { it.isHost }.thenBy { it.displayName },
        )
        _uiState.update { it.copy(participants = list) }
        sendControl(ListenControlMessage.Roster(selfUserId, list))
    }

    private fun startListenerPings() {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (isActive && _uiState.value.role == DesktopListenRole.LISTENER) {
                sendControl(ListenControlMessage.Ping(selfUserId, System.currentTimeMillis()))
                delay(10_000L)
            }
        }
    }

    private fun handleIncoming(topic: String, rawCiphertext: ByteArray) {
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
                if (role == DesktopListenRole.HOST) {
                    participantsMap[msg.userId] = RoomParticipant(
                        msg.userId,
                        msg.displayName,
                        isHost = false,
                        lastSeenMs = System.currentTimeMillis(),
                    )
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
                if (role == DesktopListenRole.HOST) {
                    participantsMap.remove(msg.userId)
                    broadcastRoster()
                }
            }
            is ListenControlMessage.Roster -> {
                _uiState.update { it.copy(participants = msg.participants) }
            }
            is ListenControlMessage.TrackMeta -> {
                if (role == DesktopListenRole.LISTENER) {
                    handleListenerTrackMeta(msg.meta)
                }
            }
            is ListenControlMessage.HostState -> {
                if (role == DesktopListenRole.LISTENER) {
                    handleListenerHostState(msg.state)
                }
            }
            is ListenControlMessage.RequestAudio -> {
                if (role == DesktopListenRole.HOST && msg.trackId == preparedHostTrackId) {
                    maybeStartHostAudioStream(msg.trackId)
                }
            }
            is ListenControlMessage.KickUser -> {
                if (role == DesktopListenRole.LISTENER && msg.targetUserId == selfUserId) {
                    teardownInternal()
                    _uiState.value = DesktopListenTogetherUiState(kicked = true, errorKey = "listen_together_kicked")
                }
            }
            is ListenControlMessage.RoomClosed -> {
                if (role == DesktopListenRole.LISTENER) {
                    teardownInternal()
                    _uiState.value = DesktopListenTogetherUiState(
                        roomClosedByHost = true,
                        errorKey = "listen_together_room_closed",
                    )
                }
            }
            is ListenControlMessage.Ping -> {
                if (role == DesktopListenRole.HOST) {
                    sendControl(ListenControlMessage.Pong(msg.userId, msg.clientTimeMs, System.currentTimeMillis()))
                }
            }
            is ListenControlMessage.Pong -> {
                if (role == DesktopListenRole.LISTENER && msg.targetUserId == selfUserId) {
                    clockSync.recordPong(msg.clientTimeMs, msg.hostTimeMs, System.currentTimeMillis())
                    _uiState.update { it.copy(rttMs = clockSync.rttMs) }
                }
            }
            is ListenControlMessage.Reaction -> {
                reactionSeq++
                _uiState.update {
                    it.copy(lastReaction = DesktopReactionEvent(reactionSeq, msg.displayName, msg.emoji))
                }
            }
        }
    }

    private fun handleListenerTrackMeta(meta: SharedTrackMeta) {
        if (_uiState.value.currentTrack?.trackId == meta.trackId &&
            _uiState.value.playbackMode != DesktopListenerMode.NONE
        ) {
            return
        }
        val localTracks = listenerTracksProvider().filter { it.kind == MediaKind.AUDIO }
        val matchTrack = if (localTracks.isNotEmpty()) {
            val candidates = localTracks.map { t ->
                SongMetadataCandidate(
                    title = t.title,
                    artist = t.artist,
                    durationSeconds = t.durationSeconds.toInt(),
                    album = t.album,
                )
            }
            val best = SongMetadataCoreMatcher.pickBest(
                queryTitle = meta.title,
                queryArtist = meta.artist,
                queryDurationMs = meta.durationMs,
                candidates = candidates,
            )
            best?.let { picked -> localTracks.firstOrNull { it.title == picked.title && it.artist == picked.artist } }
        } else {
            null
        }

        if (matchTrack != null) {
            listenerMatchedFilePath = matchTrack.file.absolutePath
            streamPlayer?.release()
            val state = lastListenerState?.takeIf { it.trackId == meta.trackId }
            val targetPos = state?.let { clockSync.expectedPositionMs(it, System.currentTimeMillis()) } ?: 0L
            val playing = state?.isPlaying ?: false
            _uiState.update {
                it.copy(
                    currentTrack = meta,
                    playbackMode = DesktopListenerMode.LOCAL_MATCH,
                    bufferProgress = 1f,
                    isPlaying = playing,
                    positionMs = targetPos,
                )
            }
            listenerPlayLocal?.invoke(matchTrack, targetPos, playing)
        } else {
            listenerMatchedFilePath = null
            listenerPauseLocal?.invoke()
            _uiState.update {
                it.copy(
                    currentTrack = meta,
                    playbackMode = DesktopListenerMode.LIVE_STREAM,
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
        if (mode == DesktopListenerMode.LOCAL_MATCH && listenerMatchedFilePath != null) {
            val localPos = listenerLocalPos?.invoke() ?: expected
            val needSeek = clockSync.needsSeekCorrection(localPos, expected)
            listenerControlLocal?.invoke(state.isPlaying, expected, needSeek)
        } else if (mode == DesktopListenerMode.LIVE_STREAM) {
            val sp = streamPlayer ?: return
            val cur = sp.currentPositionMs()
            val needSeek = clockSync.needsSeekCorrection(cur, expected)
            sp.applySync(state.isPlaying, expected, needSeek)
        }
    }

    private fun handleAudioChunk(plain: ByteArray) {
        if (_uiState.value.role != DesktopListenRole.LISTENER) return
        val chunk = ListenTogetherProtocol.decodeAudioChunk(plain) ?: return
        val meta = _uiState.value.currentTrack?.takeIf { it.trackId == chunk.trackId } ?: return
        val sp = streamPlayer ?: return
        val buf = sp.bufferFor(chunk.trackId) ?: return
        buf.writeChunk(chunk.chunkIndex, chunk.data)
        val frac = buf.fraction
        _uiState.update { it.copy(bufferProgress = frac) }
        sp.maybeStartPrepared(meta)
        val st = lastListenerState?.takeIf { it.trackId == meta.trackId }
        if (st != null && sp.isPrepared) {
            val expected = clockSync.expectedPositionMs(st, System.currentTimeMillis())
            sp.applySync(st.isPlaying, expected, forceSeek = false)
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
                    delay(145L)
                }
            }
        }
    }

    private fun readExactUpTo(input: InputStream, dest: ByteArray): Int {
        var total = 0
        while (total < dest.size) {
            val r = input.read(dest, total, dest.size - total)
            if (r <= 0) break
            total += r
        }
        return total
    }

    private fun trackIdFor(track: Track): String {
        val raw = "${track.file.absolutePath}:${track.file.length()}:${track.title}"
        return MessageDigest.getInstance("SHA-1")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
            .take(16)
    }
}

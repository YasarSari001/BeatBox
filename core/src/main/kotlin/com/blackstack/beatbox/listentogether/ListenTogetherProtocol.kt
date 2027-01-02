package com.blackstack.beatbox.listentogether

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.math.abs

/** Metadata describing the host's currently broadcast track. */
data class SharedTrackMeta(
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val ext: String,
    val fileSizeBytes: Long,
    val chunkSize: Int,
    val totalChunks: Int,
)

/** Snapshot of host playback timing. */
data class PlaybackSyncState(
    val trackId: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val hostTimeMs: Long,
)

data class RoomParticipant(
    val userId: String,
    val displayName: String,
    val isHost: Boolean,
    val lastSeenMs: Long = 0L,
)

data class DecodedAudioChunk(
    val trackId: String,
    val chunkIndex: Int,
    val totalChunks: Int,
    val data: ByteArray,
) {
    override fun equals(other: Any?): Boolean =
        other is DecodedAudioChunk &&
            trackId == other.trackId &&
            chunkIndex == other.chunkIndex &&
            totalChunks == other.totalChunks &&
            data.contentEquals(other.data)

    override fun hashCode(): Int {
        var r = trackId.hashCode()
        r = 31 * r + chunkIndex
        r = 31 * r + totalChunks
        r = 31 * r + data.contentHashCode()
        return r
    }
}

sealed interface ListenControlMessage {
    data class JoinAnnounce(val userId: String, val displayName: String) : ListenControlMessage
    data class LeaveNotice(val userId: String) : ListenControlMessage
    data class Roster(val hostId: String, val participants: List<RoomParticipant>) : ListenControlMessage
    data class TrackMeta(val meta: SharedTrackMeta) : ListenControlMessage
    data class HostState(val state: PlaybackSyncState) : ListenControlMessage
    data class RequestAudio(val userId: String, val trackId: String) : ListenControlMessage
    data class KickUser(val targetUserId: String) : ListenControlMessage
    data class RoomClosed(val hostId: String) : ListenControlMessage
    data class Ping(val userId: String, val clientTimeMs: Long) : ListenControlMessage
    data class Pong(val targetUserId: String, val clientTimeMs: Long, val hostTimeMs: Long) : ListenControlMessage
    data class Reaction(val userId: String, val displayName: String, val emoji: String) : ListenControlMessage
}

/**
 * Pure Kotlin control-message JSON codec & compact binary audio chunk framing
 * for worldwide Listen Together. Zero external JSON library dependencies.
 */
object ListenTogetherProtocol {
    const val DEFAULT_CHUNK_SIZE = 16 * 1024
    const val MAX_STREAM_FILE_BYTES = 14L * 1024L * 1024L

    private val STRING_FIELD = Regex(""""([A-Za-z0-9_]+)"\s*:\s*"([^"\\]*+(?:\\.[^"\\]*+)*+)"""")
    private val NUMBER_FIELD = Regex(""""([A-Za-z0-9_]+)"\s*:\s*(-?\d+(?:\.\d+)?)""")
    private val BOOL_FIELD = Regex(""""([A-Za-z0-9_]+)"\s*:\s*(true|false)""")

    fun encodeControl(msg: ListenControlMessage): String = when (msg) {
        is ListenControlMessage.JoinAnnounce ->
            """{"t":"join","u":"${esc(msg.userId)}","n":"${esc(msg.displayName)}"}"""
        is ListenControlMessage.LeaveNotice ->
            """{"t":"leave","u":"${esc(msg.userId)}"}"""
        is ListenControlMessage.Roster -> {
            val serialized = msg.participants.joinToString(";") { p ->
                listOf(
                    p.userId.replace(';', ' ').replace('|', ' '),
                    p.displayName.replace(';', ' ').replace('|', ' '),
                    if (p.isHost) "1" else "0",
                ).joinToString("|")
            }
            """{"t":"roster","h":"${esc(msg.hostId)}","list":"${esc(serialized)}"}"""
        }
        is ListenControlMessage.TrackMeta -> {
            val m = msg.meta
            """{"t":"meta","id":"${esc(m.trackId)}","title":"${esc(m.title)}","artist":"${esc(m.artist)}","album":"${esc(m.album)}","dur":${m.durationMs},"ext":"${esc(m.ext)}","size":${m.fileSizeBytes},"cs":${m.chunkSize},"tc":${m.totalChunks}}"""
        }
        is ListenControlMessage.HostState -> {
            val s = msg.state
            """{"t":"state","id":"${esc(s.trackId)}","play":${s.isPlaying},"pos":${s.positionMs},"ts":${s.hostTimeMs}}"""
        }
        is ListenControlMessage.RequestAudio ->
            """{"t":"req","u":"${esc(msg.userId)}","id":"${esc(msg.trackId)}"}"""
        is ListenControlMessage.KickUser ->
            """{"t":"kick","target":"${esc(msg.targetUserId)}"}"""
        is ListenControlMessage.RoomClosed ->
            """{"t":"closed","h":"${esc(msg.hostId)}"}"""
        is ListenControlMessage.Ping ->
            """{"t":"ping","u":"${esc(msg.userId)}","c":${msg.clientTimeMs}}"""
        is ListenControlMessage.Pong ->
            """{"t":"pong","target":"${esc(msg.targetUserId)}","c":${msg.clientTimeMs},"h":${msg.hostTimeMs}}"""
        is ListenControlMessage.Reaction ->
            """{"t":"react","u":"${esc(msg.userId)}","n":"${esc(msg.displayName)}","e":"${esc(msg.emoji)}"}"""
    }

    fun decodeControl(json: String): ListenControlMessage? {
        val strings = parseStrings(json)
        val nums = parseNumbers(json)
        val bools = parseBooleans(json)
        return when (strings["t"]) {
            "join" -> {
                val u = strings["u"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.JoinAnnounce(u, strings["n"].orEmpty().ifBlank { "Listener" })
            }
            "leave" -> {
                val u = strings["u"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.LeaveNotice(u)
            }
            "roster" -> {
                val h = strings["h"].orEmpty()
                val raw = strings["list"].orEmpty()
                val list = raw.split(';').mapNotNull { entry ->
                    if (entry.isBlank()) return@mapNotNull null
                    val parts = entry.split('|')
                    if (parts.size < 3) return@mapNotNull null
                    RoomParticipant(
                        userId = parts[0],
                        displayName = parts[1].ifBlank { "Listener" },
                        isHost = parts[2] == "1",
                    )
                }
                ListenControlMessage.Roster(h, list)
            }
            "meta" -> {
                val id = strings["id"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.TrackMeta(
                    SharedTrackMeta(
                        trackId = id,
                        title = strings["title"].orEmpty(),
                        artist = strings["artist"].orEmpty(),
                        album = strings["album"].orEmpty(),
                        durationMs = nums["dur"] ?: 0L,
                        ext = strings["ext"].orEmpty().ifBlank { "mp3" },
                        fileSizeBytes = nums["size"] ?: 0L,
                        chunkSize = (nums["cs"] ?: DEFAULT_CHUNK_SIZE.toLong()).toInt().coerceAtLeast(1024),
                        totalChunks = (nums["tc"] ?: 0L).toInt().coerceAtLeast(0),
                    ),
                )
            }
            "state" -> {
                val id = strings["id"].orEmpty()
                ListenControlMessage.HostState(
                    PlaybackSyncState(
                        trackId = id,
                        isPlaying = bools["play"] ?: false,
                        positionMs = nums["pos"] ?: 0L,
                        hostTimeMs = nums["ts"] ?: 0L,
                    ),
                )
            }
            "req" -> {
                val u = strings["u"]?.takeIf(String::isNotBlank) ?: return null
                val id = strings["id"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.RequestAudio(u, id)
            }
            "kick" -> {
                val target = strings["target"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.KickUser(target)
            }
            "closed" -> ListenControlMessage.RoomClosed(strings["h"].orEmpty())
            "ping" -> {
                val u = strings["u"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.Ping(u, nums["c"] ?: 0L)
            }
            "pong" -> {
                val target = strings["target"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.Pong(target, nums["c"] ?: 0L, nums["h"] ?: 0L)
            }
            "react" -> {
                val u = strings["u"]?.takeIf(String::isNotBlank) ?: return null
                val e = strings["e"]?.takeIf(String::isNotBlank) ?: return null
                ListenControlMessage.Reaction(u, strings["n"].orEmpty(), e)
            }
            else -> null
        }
    }

    /**
     * Binary layout: [magic 1B = 0x4E] [trackIdLen 1B] [trackId UTF-8] [chunkIndex 4B] [totalChunks 4B] [data...]
     */
    fun encodeAudioChunk(trackId: String, chunkIndex: Int, totalChunks: Int, data: ByteArray): ByteArray {
        val idBytes = trackId.toByteArray(Charsets.UTF_8)
        require(idBytes.size in 1..120) { "Invalid trackId length" }
        val out = ByteArrayOutputStream(2 + idBytes.size + 8 + data.size)
        out.write(0x4E)
        out.write(idBytes.size)
        out.write(idBytes)
        val headerNums = ByteBuffer.allocate(8)
        headerNums.putInt(chunkIndex)
        headerNums.putInt(totalChunks)
        out.write(headerNums.array())
        out.write(data)
        return out.toByteArray()
    }

    fun decodeAudioChunk(raw: ByteArray): DecodedAudioChunk? {
        if (raw.size < 10) return null
        if ((raw[0].toInt() and 0xFF) != 0x4E) return null
        val idLen = raw[1].toInt() and 0xFF
        val headerEnd = 2 + idLen + 8
        if (idLen <= 0 || raw.size < headerEnd) return null
        val trackId = String(raw, 2, idLen, Charsets.UTF_8)
        val bb = ByteBuffer.wrap(raw, 2 + idLen, 8)
        val idx = bb.int
        val total = bb.int
        if (idx < 0 || total <= 0 || idx >= total) return null
        val data = raw.copyOfRange(headerEnd, raw.size)
        return DecodedAudioChunk(trackId, idx, total, data)
    }

    private fun parseStrings(json: String): Map<String, String> =
        STRING_FIELD.findAll(json).associate { it.groupValues[1] to unesc(it.groupValues[2]) }

    private fun parseNumbers(json: String): Map<String, Long> =
        NUMBER_FIELD.findAll(json).mapNotNull { m ->
            m.groupValues[2].toDoubleOrNull()?.toLong()?.let { m.groupValues[1] to it }
        }.toMap()

    private fun parseBooleans(json: String): Map<String, Boolean> =
        BOOL_FIELD.findAll(json).associate { it.groupValues[1] to (it.groupValues[2] == "true") }

    private fun esc(value: String): String = buildString(value.length) {
        for (c in value) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
    }

    private fun unesc(raw: String): String {
        if ('\\' !in raw) return raw
        val out = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c != '\\' || i == raw.lastIndex) {
                out.append(c)
                i++
                continue
            }
            i++
            when (val e = raw[i]) {
                'n' -> out.append('\n')
                'r' -> out.append('\r')
                't' -> out.append('\t')
                '"' -> out.append('"')
                '\\' -> out.append('\\')
                '/' -> out.append('/')
                'u' -> {
                    val hex = raw.substring(i + 1, minOf(i + 5, raw.length))
                    val code = hex.toIntOrNull(16)
                    if (code != null) {
                        out.append(code.toChar())
                        i += 4
                    } else {
                        out.append('u')
                    }
                }
                else -> out.append(e)
            }
            i++
        }
        return out.toString()
    }
}

/**
 * Estimates clock offset between listener and host using NTP-style PING/PONG samples.
 */
class ClockSyncTracker(private val maxSamples: Int = 5) {
    private data class Sample(val offsetMs: Long, val rttMs: Long)

    private val samples = ArrayDeque<Sample>()

    var clockOffsetMs: Long = 0L
        private set
    var rttMs: Long = 0L
        private set

    fun recordPong(clientSentMs: Long, hostTimeMs: Long, clientReceivedMs: Long) {
        val rtt = (clientReceivedMs - clientSentMs).coerceAtLeast(0L)
        val midpoint = clientSentMs + rtt / 2L
        val offset = hostTimeMs - midpoint
        if (samples.size >= maxSamples) samples.removeFirst()
        samples.addLast(Sample(offset, rtt))
        val best = samples.minByOrNull { it.rttMs } ?: return
        clockOffsetMs = best.offsetMs
        rttMs = best.rttMs
    }

    fun reset() {
        samples.clear()
        clockOffsetMs = 0L
        rttMs = 0L
    }

    fun expectedPositionMs(state: PlaybackSyncState, localNowMs: Long): Long {
        if (!state.isPlaying) return state.positionMs.coerceAtLeast(0L)
        val estimatedHostNow = localNowMs + clockOffsetMs
        val elapsed = (estimatedHostNow - state.hostTimeMs).coerceAtLeast(0L)
        return (state.positionMs + elapsed).coerceAtLeast(0L)
    }

    fun needsSeekCorrection(localPosMs: Long, expectedPosMs: Long, thresholdMs: Long = 1200L): Boolean =
        abs(localPosMs - expectedPosMs) > thresholdMs
}

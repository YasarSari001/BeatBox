package com.blackstack.beatbox.connect

import java.security.MessageDigest

/** Masaüstü ↔ Android yerel ağ uzaktan kumanda durumu. */
data class ConnectState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val positionSec: Double,
    val durationSec: Double,
    val volume: Float,
    val hostName: String,
)

enum class ConnectAction { PLAY, PAUSE, TOGGLE, NEXT, PREV, SEEK, VOLUME }

data class ConnectCommand(
    val action: ConnectAction,
    val value: Double = 0.0,
)

/** Live playback handoff payload (resume at exact millisecond on another device). */
data class HandoffPayload(
    val title: String,
    val artist: String,
    val fileName: String,
    val positionMs: Long,
    val isPlaying: Boolean,
)

/** Transferable track descriptor shared by Desktop and Android over LAN. */
data class ConnectTrackItem(
    val index: Int,
    val title: String,
    val artist: String,
    val album: String,
    val fileName: String,
    val sizeBytes: Long,
    val durationSec: Double,
)

/**
 * BeatBox Connect ortak protokolü.
 *
 * Ek JSON bağımlılığı olmadan kompakt JSON üretir/ayrıştırır; yalnızca yerel
 * ağ adreslerine (`isPrivateLanHost`) izin verir ve PIN doğrulamasını sabit
 * süreli karşılaştırmayla yapar.
 */
object ConnectProtocol {
    const val DEFAULT_HTTP_PORT = 47821
    const val DISCOVERY_PORT = 47822
    const val PIN_HEADER = "X-BeatBox-Pin"
    const val DISCOVER_REQUEST = "BEATBOX_DISCOVER_V1"
    const val DISCOVER_RESPONSE_PREFIX = "BEATBOX_HOST_V1:"

    private val STRING_FIELD = Regex(""""([A-Za-z_]+)"\s*:\s*"([^"\\]*+(?:\\.[^"\\]*+)*+)"""")
    private val NUMBER_FIELD = Regex(""""([A-Za-z_]+)"\s*:\s*(-?\d+(?:\.\d+)?)""")
    private val BOOL_FIELD = Regex(""""([A-Za-z_]+)"\s*:\s*(true|false)""")

    fun encodeState(state: ConnectState): String = buildString {
        append('{')
        append("\"title\":\"").append(escapeJson(state.title)).append("\",")
        append("\"artist\":\"").append(escapeJson(state.artist)).append("\",")
        append("\"isPlaying\":").append(state.isPlaying).append(',')
        append("\"positionSec\":").append(finiteOrZero(state.positionSec)).append(',')
        append("\"durationSec\":").append(finiteOrZero(state.durationSec)).append(',')
        append("\"volume\":").append(finiteOrZero(state.volume.toDouble()).coerceIn(0.0, 1.0)).append(',')
        append("\"hostName\":\"").append(escapeJson(state.hostName)).append('"')
        append('}')
    }

    fun decodeState(json: String): ConnectState? {
        val strings = parseStrings(json)
        val numbers = parseNumbers(json)
        val bools = parseBooleans(json)
        if ("title" !in strings && "hostName" !in strings) return null
        return ConnectState(
            title = strings["title"].orEmpty(),
            artist = strings["artist"].orEmpty(),
            isPlaying = bools["isPlaying"] ?: false,
            positionSec = numbers["positionSec"] ?: 0.0,
            durationSec = numbers["durationSec"] ?: 0.0,
            volume = (numbers["volume"] ?: 0.8).toFloat().coerceIn(0f, 1f),
            hostName = strings["hostName"].orEmpty(),
        )
    }

    fun encodeCommand(command: ConnectCommand): String =
        "{\"action\":\"${command.action.name}\",\"value\":${finiteOrZero(command.value)}}"

    fun decodeCommand(json: String): ConnectCommand? {
        val strings = parseStrings(json)
        val numbers = parseNumbers(json)
        val actionName = strings["action"] ?: return null
        val action = ConnectAction.entries.firstOrNull { it.name == actionName } ?: return null
        return ConnectCommand(action = action, value = numbers["value"] ?: 0.0)
    }

    fun encodeHandoff(payload: HandoffPayload): String = buildString {
        append('{')
        append("\"title\":\"").append(escapeJson(payload.title)).append("\",")
        append("\"artist\":\"").append(escapeJson(payload.artist)).append("\",")
        append("\"fileName\":\"").append(escapeJson(payload.fileName)).append("\",")
        append("\"positionMs\":").append(payload.positionMs.coerceAtLeast(0L)).append(',')
        append("\"isPlaying\":").append(payload.isPlaying)
        append('}')
    }

    fun decodeHandoff(json: String): HandoffPayload? {
        val strings = parseStrings(json)
        val numbers = parseNumbers(json)
        val bools = parseBooleans(json)
        if ("title" !in strings && "fileName" !in strings) return null
        return HandoffPayload(
            title = strings["title"].orEmpty(),
            artist = strings["artist"].orEmpty(),
            fileName = strings["fileName"].orEmpty(),
            positionMs = (numbers["positionMs"] ?: 0.0).toLong().coerceAtLeast(0L),
            isPlaying = bools["isPlaying"] ?: true,
        )
    }

    fun encodeTrackList(tracks: List<ConnectTrackItem>): String = buildString {
        append('[')
        tracks.forEachIndexed { idx, t ->
            if (idx > 0) append(',')
            append('{')
            append("\"index\":").append(t.index).append(',')
            append("\"title\":\"").append(escapeJson(t.title)).append("\",")
            append("\"artist\":\"").append(escapeJson(t.artist)).append("\",")
            append("\"album\":\"").append(escapeJson(t.album)).append("\",")
            append("\"fileName\":\"").append(escapeJson(t.fileName)).append("\",")
            append("\"sizeBytes\":").append(t.sizeBytes.coerceAtLeast(0L)).append(',')
            append("\"durationSec\":").append(finiteOrZero(t.durationSec))
            append('}')
        }
        append(']')
    }

    fun decodeTrackList(json: String): List<ConnectTrackItem> {
        val result = mutableListOf<ConnectTrackItem>()
        val trimmed = json.trim()
        if (!trimmed.startsWith('[')) return emptyList()
        var pos = 0
        while (pos < trimmed.length) {
            val start = trimmed.indexOf('{', pos)
            if (start < 0) break
            var end = start + 1
            var inStr = false
            while (end < trimmed.length) {
                val c = trimmed[end]
                if (c == '\\' && inStr) {
                    end += 2
                    continue
                }
                if (c == '"') inStr = !inStr
                else if (c == '}' && !inStr) break
                end++
            }
            if (end >= trimmed.length) break
            val obj = trimmed.substring(start, end + 1)
            val strings = parseStrings(obj)
            val numbers = parseNumbers(obj)
            val fileName = strings["fileName"].orEmpty()
            if (fileName.isNotEmpty() || !strings["title"].isNullOrEmpty()) {
                result += ConnectTrackItem(
                    index = (numbers["index"] ?: result.size.toDouble()).toInt(),
                    title = strings["title"].orEmpty(),
                    artist = strings["artist"].orEmpty(),
                    album = strings["album"].orEmpty(),
                    fileName = fileName,
                    sizeBytes = (numbers["sizeBytes"] ?: 0.0).toLong().coerceAtLeast(0L),
                    durationSec = numbers["durationSec"] ?: 0.0,
                )
            }
            pos = end + 1
        }
        return result
    }

    /** Adres yalnızca loopback veya RFC1918 yerel ağ IP'si mi? */
    fun isPrivateLanHost(host: String): Boolean {
        val clean = host.trim().lowercase()
        if (clean == "localhost") return true
        val parts = clean.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        return octets[0] == 127 ||
            octets[0] == 10 ||
            (octets[0] == 192 && octets[1] == 168) ||
            (octets[0] == 172 && octets[1] in 16..31)
    }

    /** PIN doğrulaması için zamanlama saldırısına dayanıklı karşılaştırma. */
    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    private fun finiteOrZero(value: Double): Double = if (value.isFinite()) value else 0.0

    private fun parseStrings(json: String): Map<String, String> =
        STRING_FIELD.findAll(json).associate { it.groupValues[1] to unescapeJson(it.groupValues[2]) }

    private fun parseNumbers(json: String): Map<String, Double> =
        NUMBER_FIELD.findAll(json).mapNotNull { m ->
            m.groupValues[2].toDoubleOrNull()?.let { m.groupValues[1] to it }
        }.toMap()

    private fun parseBooleans(json: String): Map<String, Boolean> =
        BOOL_FIELD.findAll(json).associate { it.groupValues[1] to (it.groupValues[2] == "true") }

    private fun escapeJson(value: String): String = buildString(value.length) {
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

    private fun unescapeJson(raw: String): String {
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
                    } else out.append('u')
                }
                else -> out.append(e)
            }
            i++
        }
        return out.toString()
    }
}

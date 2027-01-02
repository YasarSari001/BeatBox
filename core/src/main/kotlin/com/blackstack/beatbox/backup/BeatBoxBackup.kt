package com.blackstack.beatbox.backup

/** Taşınabilir yedek değer türleri (`format = 1`). */
sealed interface BackupValue {
    data class Str(val value: String) : BackupValue
    data class IntVal(val value: Int) : BackupValue
    data class LongVal(val value: Long) : BackupValue
    data class FloatVal(val value: Float) : BackupValue
    data class Bool(val value: Boolean) : BackupValue
    data class StrSet(val values: Set<String>) : BackupValue
}

/**
 * Android ve masaüstü arasında taşınabilen ortak yedek biçimi (`format = 1`).
 *
 * Biçim: `{"format":1,"data":{"anahtar":{"t":"s|i|l|f|b|a","v":...}}}`.
 * Saf Kotlin'dir; dış JSON bağımlılığı yoktur ve önceki Android yedekleriyle
 * %100 uyumludur.
 */
object BeatBoxBackup {

    const val FORMAT = 1

    private val PORTABLE_EXACT_KEYS = setOf(
        "playlists_v3",
        "favorite_ids",
        "selected_folders",
        "app_lang",
        "shake_to_shuffle",
        "shuffle_least_played",
        "min_duration",
        "eq_preset",
        "eq_custom_low",
        "eq_custom_mid",
        "eq_custom_high",
        "playback_speed",
        "replay_gain_enabled",
        "keep_screen_on",
        "keep_screen_on_mode",
        "player_type",
        "player_background_style",
        "player_thumbnail_style",
        "player_slider_style",
        "player_slider_thickness_dp",
        "show_player_collapse_button",
        "player_actions_at_bottom",
        "immersive_player",
        "rounded_rect_play_button",
        "monochrome_player_controls",
        "swipe_thumbnail",
        "swipe_sensitivity",
        "seek_duration_seconds",
        "seek_extra_seconds",
        "show_lyrics_on_player",
        "active_lyrics_above_artwork",
        "tempo_visualization",
        "visualizer_style",
        "vinyl_mode",
        "ambient_edge_aura",
        "canvas_enabled",
        "canvas_online_enabled",
        "canvas_auto_scan",
        "canvas_disable_mobile_data",
        "performance_mode",
        "daily_goal_plays",
        "weekly_goal_plays",
        "monthly_goal_plays",
        "crossfade_enabled",
        "crossfade_duration_sec",
        "crossfade_curve",
        "silence_trimmer_enabled",
        "audio_dsp_config_v2",
        "spatial_reverb_preset",
        "mono_audio_enabled",
        "night_drc_enabled",
        "smart_folder_watcher",
        "smart_playlist_rules_v1",
    )

    fun isPortableKey(key: String): Boolean =
        key in PORTABLE_EXACT_KEYS ||
            key.startsWith("stats_") ||
            key.startsWith("rating_") ||
            key.startsWith("lyrics_sync_offset_")

    fun encode(entries: Map<String, BackupValue>): String = buildString {
        append("{\"format\":").append(FORMAT).append(",\"data\":{")
        var first = true
        for ((key, value) in entries) {
            if (!isPortableKey(key)) continue
            if (!first) append(',')
            first = false
            append('"').append(escapeJson(key)).append("\":")
            when (value) {
                is BackupValue.Str ->
                    append("{\"t\":\"s\",\"v\":\"").append(escapeJson(value.value)).append("\"}")
                is BackupValue.IntVal ->
                    append("{\"t\":\"i\",\"v\":").append(value.value).append('}')
                is BackupValue.LongVal ->
                    append("{\"t\":\"l\",\"v\":").append(value.value).append('}')
                is BackupValue.FloatVal -> {
                    val safe = if (value.value.isFinite()) value.value.toDouble() else 0.0
                    append("{\"t\":\"f\",\"v\":").append(safe).append('}')
                }
                is BackupValue.Bool ->
                    append("{\"t\":\"b\",\"v\":").append(value.value).append('}')
                is BackupValue.StrSet -> {
                    append("{\"t\":\"a\",\"v\":[")
                    value.values.forEachIndexed { idx, item ->
                        if (idx > 0) append(',')
                        append('"').append(escapeJson(item)).append('"')
                    }
                    append("]}")
                }
            }
        }
        append("}}")
    }

    /** Geçerli `format = 1` JSON'unu anahtar-değer haritasına çözer; bozuksa `null`. */
    fun decode(json: String): Map<String, BackupValue>? = runCatching {
        val parser = JsonParser(json)
        val root = parser.parseObject() ?: return@runCatching null
        val format = (root["format"] as? Number)?.toInt() ?: 0
        if (format != FORMAT) return@runCatching null
        @Suppress("UNCHECKED_CAST")
        val data = root["data"] as? Map<String, Any?> ?: return@runCatching null
        val result = linkedMapOf<String, BackupValue>()
        for ((key, rawEntry) in data) {
            if (!isPortableKey(key)) continue
            @Suppress("UNCHECKED_CAST")
            val entry = rawEntry as? Map<String, Any?> ?: continue
            val type = entry["t"] as? String ?: continue
            val raw = entry["v"]
            val parsed: BackupValue = when (type) {
                "s" -> BackupValue.Str(raw?.toString().orEmpty())
                "i" -> BackupValue.IntVal((raw as? Number)?.toInt() ?: 0)
                "l" -> BackupValue.LongVal((raw as? Number)?.toLong() ?: 0L)
                "f" -> BackupValue.FloatVal((raw as? Number)?.toFloat() ?: 0f)
                "b" -> BackupValue.Bool(raw == true || raw == "true")
                "a" -> {
                    val items = (raw as? List<*>) ?: emptyList<Any?>()
                    val list = items.mapNotNull { item -> item?.toString() }.toSet()
                    BackupValue.StrSet(list)
                }
                else -> continue
            }
            result[key] = parsed
        }
        result
    }.getOrNull()

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (c in value) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
    }

    /** Küçük, tam RFC 8259 uyumlu salt-okunur JSON ayrıştırıcı. */
    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?>? {
            skipWs()
            if (peek() != '{') return null
            pos++
            val map = linkedMapOf<String, Any?>()
            skipWs()
            if (peek() == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = parseString() ?: return null
                skipWs()
                if (peek() != ':') return null
                pos++
                skipWs()
                val value = parseValue()
                map[key] = value
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> return null
                }
            }
            return null
        }

        private fun parseArray(): List<Any?>? {
            if (peek() != '[') return null
            pos++
            val list = mutableListOf<Any?>()
            skipWs()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                skipWs()
                list.add(parseValue())
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> return null
                }
            }
            return null
        }

        private fun parseValue(): Any? = when (peek()) {
            '"' -> parseString()
            '{' -> parseObject()
            '[' -> parseArray()
            't' -> consumeLiteral("true", true)
            'f' -> consumeLiteral("false", false)
            'n' -> consumeLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected token at $pos")
        }

        private fun parseString(): String? {
            if (peek() != '"') return null
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    if (pos >= src.length) return null
                    when (val e = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) return null
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(e)
                    }
                } else {
                    sb.append(c)
                }
            }
            return null
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (peek() == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (peek() == 'e' || peek() == 'E') {
                isFloat = true
                pos++
                if (peek() == '+' || peek() == '-') pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLongOrNull() ?: token.toDouble()
        }

        private fun consumeLiteral(lit: String, value: Any?): Any? {
            if (!src.startsWith(lit, pos)) error("Expected $lit at $pos")
            pos += lit.length
            return value
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
    }
}

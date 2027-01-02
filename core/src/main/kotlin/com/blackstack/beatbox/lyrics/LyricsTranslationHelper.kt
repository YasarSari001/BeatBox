package com.blackstack.beatbox.lyrics

import com.blackstack.beatbox.AppLanguage

/**
 * Pure Kotlin helpers for keyless batched lyrics translation (Google GTX endpoint)
 * shared by Android and Desktop. Zero external JSON dependencies so R8/ProGuard
 * cannot strip fields.
 */
object LyricsTranslationHelper {

    fun targetLanguageCode(lang: AppLanguage): String = when (lang) {
        AppLanguage.ZH -> "zh-CN"
        else -> lang.code
    }

    /**
     * Groups indices of non-blank lines into batches whose newline-joined text
     * stays under [maxChars]. Blank lines are skipped.
     */
    fun buildBatches(lines: List<String>, maxChars: Int = 1400): List<List<Int>> {
        val safeMax = maxChars.coerceAtLeast(100)
        val batches = mutableListOf<List<Int>>()
        var current = mutableListOf<Int>()
        var currentLen = 0
        lines.forEachIndexed { idx, raw ->
            val cleaned = raw.replace('\n', ' ').replace('\r', ' ').trim()
            if (cleaned.isEmpty()) return@forEachIndexed
            val addedLen = if (current.isEmpty()) cleaned.length else cleaned.length + 1
            if (current.isNotEmpty() && currentLen + addedLen > safeMax) {
                batches += current
                current = mutableListOf()
                currentLen = 0
            }
            current += idx
            currentLen += if (current.size == 1) cleaned.length else cleaned.length + 1
        }
        if (current.isNotEmpty()) batches += current
        return batches
    }

    fun joinBatch(texts: List<String>): String =
        texts.joinToString("\n") { it.replace('\n', ' ').replace('\r', ' ').trim() }

    /**
     * Splits translated batch text back into exactly [expectedCount] lines.
     * Returns `null` when line counts diverge so the caller can sub-split the
     * batch instead of misaligning timestamps.
     */
    fun splitBatchTranslation(translatedText: String, expectedCount: Int): List<String>? {
        if (expectedCount <= 0) return emptyList()
        if (expectedCount == 1) return listOf(translatedText.replace("\r\n", "\n").trim())
        val normalized = translatedText.replace("\r\n", "\n").replace('\r', '\n').trimEnd('\n')
        val parts = normalized.split('\n')
        return if (parts.size == expectedCount) {
            parts.map { it.trim() }
        } else {
            null
        }
    }

    /**
     * Parses the translated text from a Google Translate GTX response:
     * `[[["translated","original",...],...],...]`.
     */
    fun parseGtxResponse(json: String): String? {
        val reader = MiniJsonReader(json)
        reader.skipWhitespace()
        if (!reader.consume('[')) return null
        reader.skipWhitespace()
        if (!reader.consume('[')) return null

        val out = StringBuilder()
        while (true) {
            reader.skipWhitespace()
            if (reader.peek() == ']') {
                reader.consume(']')
                break
            }
            if (!reader.consume('[')) return null
            reader.skipWhitespace()
            val segment = reader.readStringOrNull()
            if (segment != null) out.append(segment)
            if (!reader.skipRestOfArray()) return null
            reader.skipWhitespace()
            reader.consume(',')
        }
        return out.toString().takeIf { it.isNotEmpty() }
    }

    private class MiniJsonReader(private val input: String) {
        private var pos = 0

        fun peek(): Char? = if (pos < input.length) input[pos] else null

        fun consume(expected: Char): Boolean {
            if (pos < input.length && input[pos] == expected) {
                pos++
                return true
            }
            return false
        }

        fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        fun readStringOrNull(): String? {
            skipWhitespace()
            if (peek() != '"') {
                skipValue()
                return null
            }
            pos++ // opening quote
            val sb = StringBuilder()
            while (pos < input.length) {
                val c = input[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) return null
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) return null
                                val hex = input.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16) ?: return null
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return null
        }

        /** Assumes opening `[` was already consumed; advances past the matching `]`. */
        fun skipRestOfArray(): Boolean {
            var depth = 1
            while (pos < input.length && depth > 0) {
                val c = input[pos++]
                when (c) {
                    '"' -> {
                        while (pos < input.length) {
                            val sc = input[pos++]
                            if (sc == '\\') {
                                if (pos < input.length) pos++
                            } else if (sc == '"') {
                                break
                            }
                        }
                    }
                    '[' -> depth++
                    ']' -> depth--
                }
            }
            return depth == 0
        }

        private fun skipValue() {
            skipWhitespace()
            when (peek()) {
                '"' -> readStringOrNull()
                '[' -> {
                    consume('[')
                    skipRestOfArray()
                }
                '{' -> {
                    consume('{')
                    var depth = 1
                    while (pos < input.length && depth > 0) {
                        val c = input[pos++]
                        when (c) {
                            '"' -> {
                                while (pos < input.length) {
                                    val sc = input[pos++]
                                    if (sc == '\\') {
                                        if (pos < input.length) pos++
                                    } else if (sc == '"') {
                                        break
                                    }
                                }
                            }
                            '{' -> depth++
                            '}' -> depth--
                        }
                    }
                }
                else -> {
                    while (pos < input.length && input[pos] != ',' && input[pos] != ']' && input[pos] != '}') {
                        pos++
                    }
                }
            }
        }
    }
}

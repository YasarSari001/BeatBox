/*
 * BeatBox (Neuro)
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 */
package com.blackstack.beatbox.lyrics

/**
 * Lossless MLX lyrics codec adapted from Metrolist's `MlxBuilder` / `MlxParser`.
 *
 * Stores rich timing metadata (word start+end timestamps, duet `agent` IDs,
 * inline `[bg:...]` backing vocals, songwriters, translations, and romanizations)
 * inside Room's existing `lrcContent` text column with zero DB schema migration.
 */
object MetrolistMlxCodec {

    private val SECTION_HEADER = Regex("""^\[([a-zA-Z_]+)]$""")
    private val LINE_HEADER = Regex(
        """\[(\d{1,3}:\d{2}(?:[.:]\d{1,3})?)(?:~(\d{1,3}:\d{2}(?:[.:]\d{1,3})?))?(?:\|([^\]|]+))?]"""
    )
    private val WORD_TS = Regex("""<(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?>""")
    private val INLINE_BG = Regex("""\s*\[bg:(.*)]$""")

    fun isMlxFormat(text: String): Boolean {
        val trimmed = text.trimStart()
        if (trimmed.isEmpty()) return false
        return trimmed.startsWith("[meta]") ||
            text.lineSequence().any { it.trim().equals("[lyrics]", ignoreCase = true) }
    }

    fun encode(lyrics: SyncedLyrics): String = buildString {
        val meta = lyrics.metadata
        appendLine("[meta]")
        appendLine("mlx_version=1.0")
        meta.source?.takeIf { it.isNotBlank() }?.let { appendLine("lyric_source=$it") }
        appendLine()

        appendLine("[song]")
        meta.title?.takeIf { it.isNotBlank() }?.let { appendLine("title=$it") }
        meta.artist?.takeIf { it.isNotBlank() }?.let { appendLine("artist=$it") }
        meta.album?.takeIf { it.isNotBlank() }?.let { appendLine("album=$it") }
        if (meta.songwriters.isNotEmpty()) {
            appendLine("songwriters=${meta.songwriters.joinToString(", ")}")
        }
        if (meta.offset != 0L) appendLine("offset=${meta.offset}")
        appendLine()

        if (meta.agents.isNotEmpty()) {
            appendLine("[agents]")
            meta.agents.forEach { (id, type) ->
                appendLine("$id=$type")
            }
            appendLine()
        }

        appendLine("[lyrics]")
        lyrics.lines.forEach { line ->
            val start = (line.timestampMs - meta.offset).coerceAtLeast(0L)
            val end = line.endTimeMs?.let { (it - meta.offset).coerceAtLeast(start) }
            append(formatHeader(start, end, line.agent))
            if (line.isBackground) append("{bg}")
            if (line.words.isNotEmpty()) {
                appendWords(this, line.words, meta.offset)
            } else {
                append(line.text)
            }
            if (line.backgroundWords.isNotEmpty()) {
                append(" [bg:")
                appendWords(this, line.backgroundWords, meta.offset)
                append(']')
            } else if (!line.backgroundText.isNullOrBlank()) {
                append(" [bg:")
                append(line.backgroundText)
                append(']')
            }
            appendLine()
        }

        val hasRoman = lyrics.lines.any { !it.romanization.isNullOrBlank() }
        if (hasRoman) {
            appendLine()
            appendLine("[romanLyrics]")
            lyrics.lines.forEach { line ->
                val rom = line.romanization?.takeIf { it.isNotBlank() } ?: return@forEach
                val start = (line.timestampMs - meta.offset).coerceAtLeast(0L)
                append('[').append(formatMs(start)).append(']').appendLine(rom)
            }
        }

        val hasTrans = lyrics.lines.any { !it.translation.isNullOrBlank() }
        if (hasTrans) {
            appendLine()
            appendLine("[translatedLyrics]")
            lyrics.lines.forEach { line ->
                val tr = line.translation?.takeIf { it.isNotBlank() } ?: return@forEach
                val start = (line.timestampMs - meta.offset).coerceAtLeast(0L)
                append('[').append(formatMs(start)).append(']').appendLine(tr)
            }
        }
    }.trimEnd()

    fun decode(text: String): SyncedLyrics? {
        if (text.isBlank()) return null
        val sections = mutableMapOf<String, MutableList<String>>()
        var current = "lyrics"
        sections[current] = mutableListOf()

        for (rawLine in text.lineSequence()) {
            val trimmed = rawLine.trim()
            val header = SECTION_HEADER.matchEntire(trimmed)?.groupValues?.get(1)?.lowercase()
            if (header != null && header in KNOWN_SECTIONS) {
                current = header
                sections.getOrPut(current) { mutableListOf() }
            } else {
                sections[current]?.add(rawLine)
            }
        }

        val metaKv = parseKeyValue(sections["meta"].orEmpty())
        val songKv = parseKeyValue(sections["song"].orEmpty())
        val agents = parseAgents(sections["agents"].orEmpty())
        val offset = songKv["offset"]?.trim()?.toLongOrNull() ?: 0L
        val songwriters = songKv["songwriters"]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        val rawLines = mutableListOf<SyncedLyricsLine>()
        for (raw in sections["lyrics"].orEmpty()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) continue
            val match = LINE_HEADER.find(line)
            if (match == null || match.range.first != 0) {
                rawLines += SyncedLyricsLine(timestampMs = 0L, text = line)
                continue
            }
            val startMs = (parseTimestamp(match.groupValues[1]) + offset).coerceAtLeast(0L)
            val endMs = match.groupValues[2].takeIf { it.isNotBlank() }?.let {
                (parseTimestamp(it) + offset).coerceAtLeast(startMs)
            }
            val agent = match.groupValues[3].takeIf { it.isNotBlank() }
            var content = line.substring(match.range.last + 1)

            val isBg = content.startsWith("{bg}")
            if (isBg) content = content.removePrefix("{bg}")

            var bgText: String? = null
            var bgWords: List<LyricsWord> = emptyList()
            val bgMatch = INLINE_BG.find(content)
            if (bgMatch != null) {
                val bgRaw = bgMatch.groupValues[1]
                content = content.substring(0, bgMatch.range.first)
                val (parsedBgText, parsedBgWords) = parseWords(bgRaw, startMs, offset, isBackground = true)
                bgText = parsedBgText.takeIf { it.isNotBlank() }
                bgWords = parsedBgWords
            }

            val (mainText, mainWords) = parseWords(content, startMs, offset, isBackground = isBg)
            if (mainText.isBlank() && bgText.isNullOrBlank()) continue

            rawLines += SyncedLyricsLine(
                timestampMs = startMs,
                text = mainText,
                words = mainWords,
                endTimeMs = endMs,
                agent = agent,
                isBackground = isBg,
                backgroundText = bgText,
                backgroundWords = bgWords,
            )
        }

        if (rawLines.isEmpty()) return null

        val romanByTime = parseAuxSection(sections["romanlyrics"].orEmpty(), offset)
        val transByTime = parseAuxSection(sections["translatedlyrics"].orEmpty(), offset)

        val enriched = rawLines
            .sortedBy { it.timestampMs }
            .map { line ->
                line.copy(
                    romanization = romanByTime[line.timestampMs]?.removeFirstOrNull() ?: line.romanization,
                    translation = transByTime[line.timestampMs]?.removeFirstOrNull() ?: line.translation,
                )
            }

        return SyncedLyrics(
            lines = enriched,
            metadata = LyricsMetadata(
                title = songKv["title"]?.takeIf { it.isNotBlank() },
                artist = songKv["artist"]?.takeIf { it.isNotBlank() },
                album = songKv["album"]?.takeIf { it.isNotBlank() },
                offset = offset,
                source = metaKv["lyric_source"]?.takeIf { it.isNotBlank() },
                songwriters = songwriters,
                agents = agents,
            ),
        )
    }

    private val KNOWN_SECTIONS = setOf("meta", "song", "agents", "lyrics", "romanlyrics", "translatedlyrics")

    private fun parseAuxSection(lines: List<String>, offset: Long): Map<Long, ArrayDeque<String>> {
        val map = mutableMapOf<Long, ArrayDeque<String>>()
        for (raw in lines) {
            val line = raw.trim()
            val match = LINE_HEADER.find(line) ?: continue
            if (match.range.first != 0) continue
            val ts = (parseTimestamp(match.groupValues[1]) + offset).coerceAtLeast(0L)
            val value = line.substring(match.range.last + 1).trim()
            if (value.isNotEmpty()) {
                map.getOrPut(ts) { ArrayDeque() }.addLast(value)
            }
        }
        return map
    }

    private fun parseKeyValue(lines: List<String>): Map<String, String> =
        lines.mapNotNull { raw ->
            val idx = raw.indexOf('=')
            if (idx <= 0) null else raw.substring(0, idx).trim().lowercase() to raw.substring(idx + 1).trim()
        }.toMap()

    private fun parseAgents(lines: List<String>): Map<String, String> =
        lines.mapNotNull { raw ->
            val idx = raw.indexOf('=')
            if (idx <= 0) null else raw.substring(0, idx).trim() to raw.substring(idx + 1).trim().substringBefore(',')
        }.toMap()

    private fun appendWords(target: StringBuilder, words: List<LyricsWord>, offset: Long) {
        var lastEmittedEnd: Long? = null
        words.forEachIndexed { idx, w ->
            val s = (w.startMs - offset).coerceAtLeast(0L)
            val e = (w.endMs - offset).coerceAtLeast(s)
            if (lastEmittedEnd != s) {
                target.append('<').append(formatMs(s)).append('>')
            }
            target.append(w.text)
            if (e > s || idx == words.lastIndex) {
                target.append('<').append(formatMs(e)).append('>')
                lastEmittedEnd = e
            } else {
                lastEmittedEnd = null
            }
        }
    }

    private fun parseWords(
        content: String,
        lineStartMs: Long,
        offset: Long,
        isBackground: Boolean,
    ): Pair<String, List<LyricsWord>> {
        val matches = WORD_TS.findAll(content).toList()
        if (matches.isEmpty()) {
            return content.trim() to emptyList()
        }
        val words = mutableListOf<LyricsWord>()
        for (i in matches.indices) {
            val match = matches[i]
            val startMs = (tsToMs(match.groupValues[1], match.groupValues[2], match.groupValues[3]) + offset).coerceAtLeast(0L)
            val textStart = match.range.last + 1
            val nextMatch = matches.getOrNull(i + 1)
            val textEnd = nextMatch?.range?.first ?: content.length
            val rawWord = content.substring(textStart, textEnd)
            if (rawWord.isEmpty()) continue
            val endMs = nextMatch?.let {
                (tsToMs(it.groupValues[1], it.groupValues[2], it.groupValues[3]) + offset).coerceAtLeast(startMs)
            } ?: startMs
            words += LyricsWord(
                text = rawWord,
                startMs = if (startMs > 0L || lineStartMs == 0L) startMs else lineStartMs,
                endMs = endMs,
                isBackground = isBackground,
            )
        }
        val fullText = words.joinToString("") { it.text }.trim()
        return fullText to words
    }

    private fun formatHeader(startMs: Long, endMs: Long?, agent: String?): String = buildString {
        append('[')
        append(formatMs(startMs))
        if (endMs != null && endMs >= startMs) {
            append('~')
            append(formatMs(endMs))
        }
        if (!agent.isNullOrBlank()) {
            append('|')
            append(agent)
        }
        append(']')
    }

    fun formatMs(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val m = safe / 60_000L
        val s = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return "%02d:%02d.%03d".format(m, s, millis)
    }

    private fun parseTimestamp(raw: String): Long {
        val parts = raw.trim().split(':', '.')
        if (parts.size < 2) return 0L
        val m = parts[0]
        val s = parts[1]
        val f = parts.getOrNull(2).orEmpty()
        return tsToMs(m, s, f)
    }

    private fun tsToMs(minutes: String, seconds: String, fraction: String): Long {
        val m = minutes.toLongOrNull() ?: 0L
        val s = seconds.toLongOrNull() ?: 0L
        val ms = when (fraction.length) {
            0 -> 0L
            1 -> (fraction.toLongOrNull() ?: 0L) * 100L
            2 -> (fraction.toLongOrNull() ?: 0L) * 10L
            else -> fraction.take(3).toLongOrNull() ?: 0L
        }
        return m * 60_000L + s * 1_000L + ms
    }
}

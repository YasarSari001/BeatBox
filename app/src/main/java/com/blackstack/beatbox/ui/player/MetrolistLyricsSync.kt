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
package com.blackstack.beatbox.ui.player

import androidx.compose.ui.text.style.TextAlign
import com.blackstack.beatbox.lyrics.LyricsTextAlignment
import com.blackstack.beatbox.lyrics.SyncedLyricsLine

internal const val LINE_SELECTION_LOOK_AHEAD_MS = 100L
internal const val INTERVAL_GAP_THRESHOLD_MS = 5_000L

internal sealed interface LyricsListItem {
    val key: String

    data class Line(
        val index: Int,
        val line: SyncedLyricsLine,
    ) : LyricsListItem {
        override val key: String = "line_${index}_${line.timestampMs}"
    }

    data class Interval(
        val gapStartMs: Long,
        val gapEndMs: Long,
        val afterLineIndex: Int,
    ) : LyricsListItem {
        override val key: String = "interval_${afterLineIndex}_${gapStartMs}"
    }

    data class Credits(
        val provider: String?,
        val songwriters: List<String>,
    ) : LyricsListItem {
        override val key: String = "credits_${provider.orEmpty()}_${songwriters.size}"
    }
}

internal fun LyricsTextAlignment.toComposeTextAlign(): TextAlign = when (this) {
    LyricsTextAlignment.LEFT -> TextAlign.Left
    LyricsTextAlignment.CENTER -> TextAlign.Center
    LyricsTextAlignment.RIGHT -> TextAlign.Right
}

/**
 * Computes the set of currently active line indices (supporting overlapping duet lines)
 * with Metrolist's 100ms look-ahead.
 */
internal fun findActiveLineIndices(
    lines: List<SyncedLyricsLine>,
    positionMs: Long,
): Set<Int> {
    if (lines.isEmpty()) return emptySet()
    val effectivePos = positionMs + LINE_SELECTION_LOOK_AHEAD_MS
    val active = mutableSetOf<Int>()

    for (i in lines.indices) {
        val line = lines[i]
        val start = line.timestampMs
        val nextStart = lines.getOrNull(i + 1)?.timestampMs
        val end = line.endTimeMs?.takeIf { it > start }
            ?: line.words.maxOfOrNull { it.endMs }?.takeIf { it > start }
            ?: nextStart
            ?: Long.MAX_VALUE
        if (effectivePos >= start && effectivePos < end) {
            active += i
        }
    }
    if (active.isNotEmpty()) return active

    // Fallback to the latest line that started at or before effectivePos.
    var fallback = 0
    for (i in lines.indices) {
        if (lines[i].timestampMs <= effectivePos) fallback = i else break
    }
    return setOf(fallback)
}

/**
 * Port of Metrolist's `assignLineAlignments`.
 * Alternates distinct solo singers across Left/Right sides, centers groups (`v1000`),
 * and applies the 85% right-majority safeguard to avoid awkward single-side layouts.
 */
internal fun assignLineAlignments(
    lines: List<SyncedLyricsLine>,
    agents: Map<String, String> = emptyMap(),
    respectAgentPositioning: Boolean = true,
    baseAlignment: TextAlign = TextAlign.Center,
): Map<Int, TextAlign> {
    val assignments = mutableMapOf<Int, TextAlign>()
    var currentSideIsLeft = true
    var lastPersonId: String? = null
    var multipleSingers = false
    var rightCount = 0
    var totalCount = 0

    lines.forEachIndexed { index, line ->
        val singerId = line.agent
        val textAlign = if (singerId != null) {
            val type = agents[singerId]?.lowercase() ?: when {
                singerId == "v1000" || singerId.startsWith("g") -> "group"
                singerId == "v2000" || singerId.startsWith("o") -> "other"
                else -> "person"
            }
            when {
                type == "group" -> TextAlign.Center
                !respectAgentPositioning -> baseAlignment
                else -> {
                    if (lastPersonId == null) {
                        currentSideIsLeft = type != "other"
                    } else if (singerId != lastPersonId) {
                        multipleSingers = true
                        currentSideIsLeft = !currentSideIsLeft
                    }
                    lastPersonId = singerId
                    if (currentSideIsLeft) TextAlign.Left else TextAlign.Right
                }
            }
        } else {
            baseAlignment
        }

        if (singerId != null && textAlign != TextAlign.Center) {
            totalCount++
            if (textAlign == TextAlign.Right) rightCount++
        }
        assignments[index] = textAlign
    }

    if (respectAgentPositioning && totalCount > 0 && (!multipleSingers || rightCount.toFloat() / totalCount >= 0.85f)) {
        assignments.keys.forEach { idx ->
            if (lines[idx].agent == null) return@forEach
            assignments[idx] = when (assignments[idx]) {
                TextAlign.Left -> if (multipleSingers) TextAlign.Right else baseAlignment
                TextAlign.Right -> if (multipleSingers) TextAlign.Left else baseAlignment
                else -> assignments[idx] ?: baseAlignment
            }
        }
    }

    return assignments
}

/**
 * Builds the timeline items list with instrumental [LyricsListItem.Interval] indicators
 * inserted for intro and inter-line gaps >= 5 seconds, plus a [LyricsListItem.Credits] footer.
 */
internal fun buildLyricsTimelineItems(
    lines: List<SyncedLyricsLine>,
    synced: Boolean,
    provider: String? = null,
    songwriters: List<String> = emptyList(),
): List<LyricsListItem> {
    val result = mutableListOf<LyricsListItem>()
    if (lines.isEmpty()) return result

    if (synced && lines.first().timestampMs >= INTERVAL_GAP_THRESHOLD_MS) {
        result += LyricsListItem.Interval(
            gapStartMs = 0L,
            gapEndMs = lines.first().timestampMs,
            afterLineIndex = -1,
        )
    }

    lines.forEachIndexed { index, line ->
        result += LyricsListItem.Line(index = index, line = line)
        if (synced && index < lines.lastIndex) {
            val lineEnd = line.endTimeMs?.takeIf { it > line.timestampMs }
                ?: line.words.maxOfOrNull { it.endMs }?.takeIf { it > line.timestampMs }
                ?: line.timestampMs
            val nextStart = lines[index + 1].timestampMs
            if (nextStart - lineEnd >= INTERVAL_GAP_THRESHOLD_MS) {
                result += LyricsListItem.Interval(
                    gapStartMs = lineEnd,
                    gapEndMs = nextStart,
                    afterLineIndex = index,
                )
            }
        }
    }

    val cleanProvider = provider?.takeIf { it.isNotBlank() }
    val cleanWriters = songwriters.filter { it.isNotBlank() }
    if (cleanProvider != null || cleanWriters.isNotEmpty()) {
        result += LyricsListItem.Credits(provider = cleanProvider, songwriters = cleanWriters)
    }

    return result
}

package com.blackstack.beatbox.lyrics

import java.util.Locale

/** Çevrim içi şarkı sözü sürüm adayı (çoklu sürüm seçici için). */
data class LyricsCandidateItem(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSeconds: Double = 0.0,
    val synced: Boolean = false,
    val source: String = "",
    val rawContent: String = "",
    val lyricsUrl: String? = null,
    val wordSynced: Boolean = false,
)

/**
 * Satırları standart LRC biçimine çevirir.
 *
 * [offsetMs] sıfırdan farklıysa `[offset:+/-ms]` başlığı eklenir.
 */
object LrcSerializer {

    fun formatTimestamp(timestampMs: Long): String {
        val safe = timestampMs.coerceAtLeast(0L)
        val minutes = safe / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val centis = (safe % 1_000L) / 10L
        return String.format(Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, centis)
    }

    fun serialize(
        lines: List<Pair<Long, String>>,
        offsetMs: Long = 0L,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
    ): String = buildString {
        title?.trim()?.takeIf { it.isNotEmpty() }?.let { appendLine("[ti:$it]") }
        artist?.trim()?.takeIf { it.isNotEmpty() }?.let { appendLine("[ar:$it]") }
        album?.trim()?.takeIf { it.isNotEmpty() }?.let { appendLine("[al:$it]") }
        if (offsetMs != 0L) {
            val sign = if (offsetMs > 0L) "+" else ""
            appendLine("[offset:$sign$offsetMs]")
        }
        lines.forEach { (ts, text) ->
            val clean = text.replace('\n', ' ').replace('\r', ' ').trim()
            if (clean.isNotEmpty()) {
                append('[').append(formatTimestamp(ts)).append(']').appendLine(clean)
            }
        }
    }.trimEnd()
}

/**
 * Dalga biçimi zarfından şarkı başındaki yaklaşık sessizlik süresini hesaplar.
 *
 * Çok kısa (< 800 ms) veya çok uzun (> %40) değerler yanıltıcı olmamak için
 * 0 döndürür.
 */
object IntroSilenceEstimator {

    fun estimateLeadingSilenceMs(
        envelope: FloatArray,
        durationMs: Long,
        threshold: Float = 0.08f,
    ): Long {
        if (envelope.isEmpty() || durationMs <= 5_000L) return 0L
        val firstLoud = envelope.indexOfFirst { it >= threshold }
        if (firstLoud <= 0) return 0L
        val silenceMs = (firstLoud.toDouble() / envelope.size.toDouble() * durationMs).toLong()
        if (silenceMs < 800L || silenceMs > (durationMs * 0.40).toLong()) return 0L
        // 250 ms katlarına yuvarla ki öneri kararlı olsun.
        return ((silenceMs + 125L) / 250L) * 250L
    }
}

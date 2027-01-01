package com.blackstack.beatbox.library

import java.util.Locale

/**
 * Kütüphane için kayıtlı akıllı liste kuralı.
 *
 * Her alan isteğe bağlıdır; `0` veya `false` o ölçütün devre dışı olduğu
 * anlamına gelir. Android ve masaüstü ortak kullanabilir.
 */
data class SmartPlaylistRule(
    val id: String,
    val name: String,
    val minRating: Int = 0,
    val minDurationSec: Int = 0,
    val maxDurationSec: Int = 0,
    val addedWithinDays: Int = 0,
    val neverPlayedOnly: Boolean = false,
)

/** Yinelenen şarkı algılama ve akıllı liste kural değerlendiricisi. */
object LibraryInsights {

    private const val SECONDS_PER_DAY = 86_400L
    private const val DUPLICATE_DURATION_TOLERANCE_MS = 5_000L
    private val WHITESPACE = Regex("""\s+""")

    /**
     * Aynı başlık + sanatçıya sahip ve süresi ±5 sn içinde örtüşen şarkıları
     * gruplar. Yalnızca en az 2 kopyası bulunan gruplar döner.
     */
    fun <T> findDuplicates(
        items: List<T>,
        titleOf: (T) -> String,
        artistOf: (T) -> String,
        durationMsOf: (T) -> Long,
    ): List<List<T>> {
        val byKey = linkedMapOf<String, MutableList<T>>()
        for (item in items) {
            val title = normalize(titleOf(item))
            if (title.isEmpty()) continue
            val rawArtist = normalize(artistOf(item))
            val artist = if (rawArtist == "<unknown>") "" else rawArtist
            val key = "$artist\u001F$title"
            byKey.getOrPut(key) { mutableListOf() }.add(item)
        }

        val groups = mutableListOf<List<T>>()
        for (bucket in byKey.values) {
            if (bucket.size < 2) continue
            val sorted = bucket.sortedBy { durationMsOf(it) }
            val current = mutableListOf(sorted.first())
            for (i in 1 until sorted.size) {
                val item = sorted[i]
                val prevDur = durationMsOf(current.last())
                if (kotlin.math.abs(durationMsOf(item) - prevDur) <= DUPLICATE_DURATION_TOLERANCE_MS) {
                    current.add(item)
                } else {
                    if (current.size >= 2) groups.add(current.toList())
                    current.clear()
                    current.add(item)
                }
            }
            if (current.size >= 2) groups.add(current.toList())
        }
        return groups
    }

    /** Tek bir şarkı [rule] ölçütlerinin tamamını sağlıyor mu? */
    fun matches(
        rule: SmartPlaylistRule,
        rating: Int,
        durationMs: Long,
        dateAddedSec: Long,
        playCount: Int,
        nowEpochSec: Long,
    ): Boolean {
        if (rule.minRating > 0 && rating < rule.minRating) return false
        val durationSec = durationMs / 1000L
        if (rule.minDurationSec > 0 && durationSec < rule.minDurationSec) return false
        if (rule.maxDurationSec > 0 && durationSec > rule.maxDurationSec) return false
        if (rule.addedWithinDays > 0) {
            val cutoff = nowEpochSec - rule.addedWithinDays * SECONDS_PER_DAY
            if (dateAddedSec < cutoff) return false
        }
        if (rule.neverPlayedOnly && playCount > 0) return false
        return true
    }

    fun <T> filterByRule(
        rule: SmartPlaylistRule,
        items: List<T>,
        ratingOf: (T) -> Int,
        durationMsOf: (T) -> Long,
        dateAddedSecOf: (T) -> Long,
        playCountOf: (T) -> Int,
        nowEpochSec: Long,
    ): List<T> = items.filter { item ->
        matches(
            rule = rule,
            rating = ratingOf(item),
            durationMs = durationMsOf(item),
            dateAddedSec = dateAddedSecOf(item),
            playCount = playCountOf(item),
            nowEpochSec = nowEpochSec,
        )
    }

    private fun normalize(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(WHITESPACE, " ")
}

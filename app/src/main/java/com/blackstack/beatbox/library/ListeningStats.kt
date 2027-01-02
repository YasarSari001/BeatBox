package com.blackstack.beatbox.library

import android.content.SharedPreferences
import com.blackstack.beatbox.AudioFile
import java.time.DayOfWeek
import java.time.LocalDate

/** Bir şarkının dinleme özeti: çalma sayısı ve son çalınma zamanı. */
data class SongStat(
    val song: AudioFile,
    val plays: Int,
    val lastPlayedMs: Long
)

/**
 * Dinleme özeti ekranının tüm verileri.
 *
 * Veriler tercih dosyasından okunur: toplam saniye (`stats_total_seconds`),
 * şarkı başına sayaç (`stats_count_<id>`), son çalınma (`stats_last_<id>`),
 * geçmiş listesi (`stats_history`) ve günlük çalma sayısı
 * (`stats_day_YYYY-MM-DD`).
 */
data class ListeningStats(
    val totalSeconds: Long,
    val totalPlays: Int,
    val distinctSongs: Int,
    val topSongs: List<SongStat>,
    val recent: List<SongStat>,
    /** Son 7 gün: (tarih, çalma) ikilileri, bugün en sonda. */
    val weekDays: List<Pair<LocalDate, Int>>,
    val weekTotal: Int,
    val busiestDay: LocalDate?,
    val daily: Map<LocalDate, Int>,
    /** Son 12 ay, haftalık sütunlar (Pazartesi ilk satır). */
    val weeks: List<List<Pair<LocalDate, Int>?>>,
    val currentStreak: Int,
    val longestStreak: Int,
    val activeDays: Int,
    val bestDayPlays: Int,
    val rediscover: List<SongStat>,
    val monthTotal: Int = 0,
    val artistPlayCounts: Map<String, Int> = emptyMap(),
) {
    companion object {
        private const val DAY_PREFIX = "stats_day_"

        fun dayKey(date: LocalDate): String = DAY_PREFIX + date

        /** Tercih dosyasından tüm istatistikleri hesaplar. */
        fun from(prefs: SharedPreferences, songs: List<AudioFile>): ListeningStats {
            val today = LocalDate.now()
            val daily = mutableMapOf<LocalDate, Int>()
            for ((key, value) in prefs.all) {
                if (!key.startsWith(DAY_PREFIX)) continue
                val date = runCatching { LocalDate.parse(key.removePrefix(DAY_PREFIX)) }.getOrNull()
                    ?: continue
                val count = (value as? Number)?.toInt() ?: 0
                if (count > 0) daily[date] = count
            }

            val totalPlays = prefs.all.entries
                .filter { it.key.startsWith("stats_count_") }
                .sumOf { (it.value as? Number)?.toInt() ?: 0 }
            val distinctSongs = prefs.all.entries
                .count { it.key.startsWith("stats_count_") && ((it.value as? Number)?.toInt() ?: 0) > 0 }

            val allStats = songs.mapNotNull { song ->
                val plays = prefs.getInt("stats_count_${song.id}", 0)
                if (plays <= 0) null
                else SongStat(song, plays, prefs.getLong("stats_last_${song.id}", 0L))
            }
            val topSongs = allStats.sortedWith(
                compareByDescending<SongStat> { it.plays }.thenByDescending { it.lastPlayedMs }
            )

            val byId = songs.associateBy { it.id }
            val recentIds = prefs.getString("stats_history", "").orEmpty()
                .split(',')
                .asSequence()
                .mapNotNull { it.trim().toLongOrNull() }
                .distinct()
                .toList()
            val recent = if (recentIds.isNotEmpty()) {
                recentIds.mapNotNull { id ->
                    val song = byId[id] ?: return@mapNotNull null
                    SongStat(
                        song = song,
                        plays = prefs.getInt("stats_count_$id", 0),
                        lastPlayedMs = prefs.getLong("stats_last_$id", 0L)
                    )
                }
            } else {
                allStats.sortedByDescending { it.lastPlayedMs }
            }

            val weekDays = (6 downTo 0).map { offset ->
                val date = today.minusDays(offset.toLong())
                date to (daily[date] ?: 0)
            }
            val weekTotal = weekDays.sumOf { it.second }
            val monthTotal = (29 downTo 0).sumOf { offset ->
                daily[today.minusDays(offset.toLong())] ?: 0
            }
            val artistPlayCounts = mutableMapOf<String, Int>()
            allStats.forEach { stat ->
                val artist = stat.song.artist.trim()
                if (artist.isNotEmpty() && !artist.equals("<unknown>", ignoreCase = true)) {
                    artistPlayCounts[artist] = (artistPlayCounts[artist] ?: 0) + stat.plays
                }
            }
            val busiestDay = weekDays.filter { it.second > 0 }
                .maxByOrNull { it.second }?.first

            // Isı haritası: 12 ay geriye, Pazartesi'den başlayan hafta sütunları.
            var start = today.minusMonths(12)
            while (start.dayOfWeek != DayOfWeek.MONDAY) start = start.minusDays(1)
            val weeks = generateSequence(start) { it.plusWeeks(1) }
                .takeWhile { !it.isAfter(today) }
                .map { week ->
                    (0..6).map { day ->
                        val date = week.plusDays(day.toLong())
                        if (date.isAfter(today)) null else date to (daily[date] ?: 0)
                    }
                }
                .toList()

            // Aktif gün serisi: bugün çalma yoksa dünden geriye doğru sayılır.
            var currentStreak = 0
            var cursor = if ((daily[today] ?: 0) > 0) today else today.minusDays(1)
            while ((daily[cursor] ?: 0) > 0) {
                currentStreak++
                cursor = cursor.minusDays(1)
            }

            var longestStreak = 0
            var run = 0
            var lastDate: LocalDate? = null
            for (date in daily.keys.sorted()) {
                run = if (lastDate != null && date == lastDate.plusDays(1)) run + 1 else 1
                if (run > longestStreak) longestStreak = run
                lastDate = date
            }

            val eightWeeksAgo = today.minusDays(30)
            val rediscover = allStats
                .filter { it.lastPlayedMs > 0L && it.lastPlayedMs < eightWeeksAgo.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }
                .sortedWith(compareByDescending<SongStat> { it.plays }.thenBy { it.lastPlayedMs })
                .take(6)

            return ListeningStats(
                totalSeconds = prefs.getLong("stats_total_seconds", 0L),
                totalPlays = totalPlays,
                distinctSongs = distinctSongs,
                topSongs = topSongs,
                recent = recent,
                weekDays = weekDays,
                weekTotal = weekTotal,
                busiestDay = busiestDay,
                daily = daily,
                weeks = weeks,
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                activeDays = daily.count { it.value > 0 },
                bestDayPlays = daily.values.maxOrNull() ?: 0,
                rediscover = rediscover,
                monthTotal = monthTotal,
                artistPlayCounts = artistPlayCounts,
            )
        }
    }
}

/** İstatistikleri tercih dosyasından siler; diğer ayarlar korunur. */
fun clearListeningStats(prefs: SharedPreferences) {
    val statsKeys = prefs.all.keys.filter { it.startsWith("stats_") }
    prefs.edit().apply {
        statsKeys.forEach { remove(it) }
    }.apply()
}

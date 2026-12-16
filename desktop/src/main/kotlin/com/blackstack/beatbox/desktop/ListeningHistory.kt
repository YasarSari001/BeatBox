package com.blackstack.beatbox.desktop

import java.io.File

/**
 * Tek bir parça oynatma kaydı.
 *
 * @property track Oynatılan parça
 * @property playedAt Oynatma başlangıç zamanı (epoch ms)
 * @property durationSeconds Parçanın toplam süresi (saniye)
 * @property playedSeconds Kaç saniye oynatıldı
 * @property completed Parça bitene kadar oynatıldı mı
 */
data class TrackPlay(
    val track: Track,
    val playedAt: Long = System.currentTimeMillis(),
    val durationSeconds: Double = 0.0,
    val playedSeconds: Double = 0.0,
    val completed: Boolean = false,
)

/**
 * Dinleme geçmişi. Dosya tabanlı JSON depolama (`~/.beatbox/listening_history.json`).
 *
 * Maksimum 1000 kayıt tutulur; eski kayıtlar silinir.
 */
object ListeningHistory {
    private val historyFile: File =
        File(System.getProperty("user.home"), ".beatbox/listening_history.json").apply {
            parentFile.mkdirs()
        }
    private val lock = Any()
    private val cache = ConcurrentHashMap<String, TrackPlay>()
    private var loaded = false

    /** Tüm oynatma kayıtlarını (en yeniden eskiye doğru) döner. */
    fun all(): List<TrackPlay> {
        loadIfNeeded()
        return cache.values.sortedByDescending { it.playedAt }.toList()
    }

    /** Son [limit] oynatma kaydını döner. */
    fun recent(limit: Int = 50): List<TrackPlay> = all().take(limit)

    /** En çok oynatılan parçaları (benzersiz dosya yolu bazlı) döner. */
    fun top(limit: Int = 20): List<TrackPlay> {
        val byFile = cache.values.groupBy { it.track.file.absolutePath }
        return byFile.values
            .map { it.maxByOrNull { it.playedAt }!! }
            .sortedByDescending { it.playedAt }
            .take(limit)
    }

    /** Yeni bir oynatma kaydı ekler. */
    fun record(play: TrackPlay) {
        loadIfNeeded()
        synchronized(lock) {
            cache["${play.track.file.absolutePath}|${play.playedAt}"] = play
            save()
        }
    }

    /** Geçmişi temizler. */
    fun clear() {
        synchronized(lock) {
            cache.clear()
            historyFile.delete()
        }
    }

    private fun loadIfNeeded() {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            if (historyFile.exists()) {
                try {
                    val json = historyFile.readText()
                    val entries = parseHistoryJson(json)
                    entries.forEach { cache["${it.track.file.absolutePath}|${it.playedAt}"] = it }
                } catch (_: Exception) {
                    // Bozuk dosya: sıfırdan başla.
                }
            }
            loaded = true
        }
    }

    private fun save() {
        val entries = cache.values.take(1000).sortedByDescending { it.playedAt }
        val json = encodeHistoryJson(entries)
        historyFile.writeText(json)
    }

    // ---------- Basit JSON (ek bağımlılık yok) ----------

    private fun parseHistoryJson(json: String): List<TrackPlay> {
        val result = mutableListOf<TrackPlay>()
        var index = json.indexOf('{')
        while (index >= 0) {
            val end = json.indexOf('}', index)
            if (end < 0) break
            val obj = json.substring(index, end + 1)
            val trackJson = extract(obj, "track")
            val playedAt = extract(obj, "playedAt").toLongOrNull() ?: 0L
            val durationSeconds = extract(obj, "durationSeconds").toDoubleOrNull() ?: 0.0
            val playedSeconds = extract(obj, "playedSeconds").toDoubleOrNull() ?: 0.0
            val completed = extract(obj, "completed") == "true"
            val title = extract(trackJson, "title")
            val artist = extract(trackJson, "artist")
            val album = extract(trackJson, "album")
            val path = extract(trackJson, "path")
            val duration = extract(trackJson, "durationSeconds").toDoubleOrNull() ?: 0.0
            val file = File(path)
            result += TrackPlay(
                track = Track(file, title, artist, album, duration),
                playedAt = playedAt,
                durationSeconds = durationSeconds,
                playedSeconds = playedSeconds,
                completed = completed,
            )
            index = json.indexOf('{', end + 1)
        }
        return result
    }

    private fun extract(obj: String, key: String): String {
        val pattern = "\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"".toRegex()
        return pattern.find(obj)?.groupValues?.get(1) ?: ""
    }

    private fun encodeHistoryJson(entries: List<TrackPlay>): String {
        val sb = StringBuilder("[\n")
        entries.forEachIndexed { index, play ->
            sb.append("  {\n")
            sb.append("    \"track\": {\n")
            sb.append("      \"title\": ${quote(play.track.title)},\n")
            sb.append("      \"artist\": ${quote(play.track.artist)},\n")
            sb.append("      \"album\": ${quote(play.track.album)},\n")
            sb.append("      \"path\": ${quote(play.track.file.absolutePath)},\n")
            sb.append("      \"durationSeconds\": ${play.track.durationSeconds}\n")
            sb.append("    },\n")
            sb.append("    \"playedAt\": ${play.playedAt},\n")
            sb.append("    \"durationSeconds\": ${play.durationSeconds},\n")
            sb.append("    \"playedSeconds\": ${play.playedSeconds},\n")
            sb.append("    \"completed\": ${if (play.completed) "true" else "false"}\n")
            sb.append("  }${if (index < entries.size - 1) "," else ""}\n")
        }
        sb.append("]")
        return sb.toString()
    }

    private fun quote(s: String): String =
        "\"${s.replace("\\", "\\\\").replace("\"", "\\\"")}\""
}

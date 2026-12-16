package com.blackstack.beatbox.library

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Şarkı puanları (1-5 yıldız).
 *
 * Puanlar `BeatBoxSettings` tercih dosyasında `rating_<id>` anahtarıyla
 * saklanır. 0 veya altı puan silinmiş sayılır.
 */
object SongRatings {
    private const val PREFIX = "rating_"

    /** Tüm puanları okur; yalnızca 1-5 arası geçerli puanlar döner. */
    fun load(prefs: SharedPreferences): Map<Long, Int> {
        val result = mutableMapOf<Long, Int>()
        prefs.all.forEach { (key, value) ->
            if (!key.startsWith(PREFIX)) return@forEach
            val id = key.removePrefix(PREFIX).toLongOrNull() ?: return@forEach
            val rating = (value as? Number)?.toInt() ?: return@forEach
            if (rating in 1..5) result[id] = rating
        }
        return result
    }

    fun get(prefs: SharedPreferences, songId: Long): Int =
        prefs.getInt(PREFIX + songId, 0).coerceIn(0, 5)

    fun set(prefs: SharedPreferences, songId: Long, rating: Int) {
        val value = rating.coerceIn(0, 5)
        prefs.edit {
            if (value == 0) remove(PREFIX + songId) else putInt(PREFIX + songId, value)
        }
    }
}

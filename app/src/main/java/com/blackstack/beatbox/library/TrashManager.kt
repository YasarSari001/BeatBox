package com.blackstack.beatbox.library

import android.content.Context
import androidx.core.content.edit
import com.blackstack.beatbox.AudioFile

data class TrashedSongEntry(
    val id: Long,
    val title: String,
    val artist: String,
    val trashedAtMs: Long,
)

/**
 * Lightweight soft-delete Trash Bin that hides removed songs from the library
 * so users can recover them anytime without destructive filesystem deletion.
 */
object TrashManager {
    private const val PREFS = "BeatBoxTrash"
    private const val PREFIX = "item_"

    fun moveToTrash(context: Context, audio: AudioFile) {
        val safeTitle = audio.title.replace('|', ' ')
        val safeArtist = audio.artist.replace('|', ' ')
        val payload = "${audio.id}|$safeTitle|$safeArtist|${System.currentTimeMillis()}"
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit {
                putString("$PREFIX${audio.id}", payload)
            }
    }

    fun restore(context: Context, songId: Long) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit {
                remove("$PREFIX$songId")
            }
    }

    fun restoreAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit {
                clear()
            }
    }

    fun getTrashedIds(context: Context): Set<Long> =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .all.keys
            .mapNotNull { key ->
                if (key.startsWith(PREFIX)) key.removePrefix(PREFIX).toLongOrNull() else null
            }
            .toSet()

    fun getTrashedItems(context: Context): List<TrashedSongEntry> =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .all.values
            .mapNotNull { raw ->
                val parts = (raw as? String)?.split('|') ?: return@mapNotNull null
                if (parts.size < 4) return@mapNotNull null
                val id = parts[0].toLongOrNull() ?: return@mapNotNull null
                TrashedSongEntry(
                    id = id,
                    title = parts[1],
                    artist = parts[2],
                    trashedAtMs = parts[3].toLongOrNull() ?: 0L,
                )
            }
            .sortedByDescending { it.trashedAtMs }
}

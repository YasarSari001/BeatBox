package com.blackstack.beatbox.library

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Playlist
import com.blackstack.beatbox.playlist.M3uEntry
import com.blackstack.beatbox.playlist.M3uPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android tarafında M3U / M3U8 dosyalarını `ContentResolver` üzerinden
 * dışa ve içe aktarır. Eşleştirme mantığı `:core` içindeki [M3uPlaylist]
 * sınıfından gelir; masaüstü uygulamasıyla aynı kurallar kullanılır.
 */
object M3uAndroidHelper {

    fun suggestedFileName(playlistName: String): String {
        val cleaned = playlistName
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .trim()
            .ifBlank { "playlist" }
        return "$cleaned.m3u8"
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        songs: List<AudioFile>,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val fileNames = queryAudioDisplayNames(context)
            val entries = songs.map { song ->
                val artist = song.artist.trim().takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                val location = fileNames[song.id]
                    ?: listOfNotNull(artist, song.title).joinToString(" - ").ifBlank { "${song.id}" } + ".mp3"
                M3uEntry(
                    location = location,
                    title = song.title,
                    artist = artist,
                    durationSeconds = (song.duration / 1000L).toInt().coerceAtLeast(0),
                )
            }
            val payload = M3uPlaylist.format(entries)
            val stream = context.contentResolver.openOutputStream(uri) ?: error("Output stream unavailable")
            stream.bufferedWriter(Charsets.UTF_8).use { it.write(payload) }
            true
        }.getOrDefault(false)
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        allSongs: List<AudioFile>,
    ): Playlist? = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
            val content = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val entries = M3uPlaylist.parse(content)
            if (entries.isEmpty()) return@runCatching null
            val fileNames = queryAudioDisplayNames(context)
            val matchedIds = LinkedHashSet<Long>()
            for (entry in entries) {
                val match = M3uPlaylist.matchLocation(
                    entry = entry,
                    candidates = allSongs,
                    fileNameOf = { fileNames[it.id].orEmpty() },
                    titleOf = { it.title },
                    artistOf = { it.artist },
                )
                if (match != null) matchedIds.add(match.id)
            }
            val rawName = queryDocumentName(context, uri)
                ?.substringBeforeLast('.')
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "M3U"
            Playlist(name = rawName, songIds = matchedIds.toMutableList())
        }.getOrNull()
    }

    private fun queryDocumentName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    private fun queryAudioDisplayNames(context: Context): Map<Long, String> = runCatching {
        val map = HashMap<Long, String>()
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME)
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            null,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            if (idCol >= 0 && nameCol >= 0) {
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol)
                    if (!name.isNullOrBlank()) map[cursor.getLong(idCol)] = name
                }
            }
        }
        map
    }.getOrDefault(emptyMap())
}

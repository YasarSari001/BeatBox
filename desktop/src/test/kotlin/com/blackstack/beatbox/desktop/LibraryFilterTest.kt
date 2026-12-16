package com.blackstack.beatbox.desktop

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryFilterTest {
    private fun audio(name: String, duration: Double) = Track(
        file = File("C:/music/$name.mp3"),
        title = name,
        artist = "Artist",
        album = "Album",
        durationSeconds = duration,
        kind = MediaKind.AUDIO,
    )

    private fun video(name: String) = Track(
        file = File("C:/music/$name.mp4"),
        title = name,
        artist = "",
        album = "",
        durationSeconds = 0.0,
        kind = MediaKind.VIDEO,
    )

    @Test
    fun minDurationFiltersOnlyKnownAudio() {
        val tracks = listOf(
            audio("short", 15.0),
            audio("exact", 30.0),
            audio("long", 200.0),
            audio("unknown", 0.0),
            video("clip"),
        )
        val result = filterTracks(
            tracks = tracks,
            kind = null,
            albumName = { it.album },
            albumFilter = null,
            minDurationSeconds = 30,
            query = "",
        )
        assertEquals(listOf("exact", "long", "unknown", "clip"), result.map { it.title })
    }

    @Test
    fun minDurationZeroKeepsEverything() {
        val tracks = listOf(audio("short", 5.0), audio("long", 200.0))
        val result = filterTracks(tracks, null, { it.album }, null, 0, "")
        assertEquals(listOf("short", "long"), result.map { it.title })
    }

    @Test
    fun kindAlbumAndQueryCombineWithMinDuration() {
        val tracks = listOf(
            audio("alpha", 10.0),
            audio("beta", 90.0),
            video("clip"),
        )
        val result = filterTracks(
            tracks = tracks,
            kind = MediaKind.AUDIO,
            albumName = { it.album },
            albumFilter = "Album",
            minDurationSeconds = 30,
            query = "BE",
        )
        assertEquals(listOf("beta"), result.map { it.title })
    }
}

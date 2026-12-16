package com.blackstack.beatbox.desktop

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopShareTest {
    @Test
    fun shareTextContainsTitleArtistAlbumAndPath() {
        val track = Track(
            file = File("C:/music/song.mp3"),
            title = "Song",
            artist = "Artist",
            album = "Album",
            durationSeconds = 120.0,
        )
        assertEquals(
            "Song — Artist · Album\n" + track.file.absolutePath,
            DesktopShare.shareText(track),
        )
    }

    @Test
    fun shareTextOmitsBlankArtistAndAlbum() {
        val track = Track(
            file = File("C:/music/track.wav"),
            title = "Track",
            artist = "",
            album = "",
            durationSeconds = 10.0,
        )
        val text = DesktopShare.shareText(track)
        assertTrue(text.startsWith("Track\n"))
        assertTrue(text.endsWith(File("C:/music/track.wav").absolutePath))
    }
}

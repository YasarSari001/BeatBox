package com.blackstack.beatbox.metadata

import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SongMetadataCoreTest {

    @Test
    fun `cleans distribution tags bitrate and splits artist`() {
        val (title, artist) = SongMetadataCoreMatcher.cleanQueryPair(
            "01 - Mavi_Gri - Duy_Beni (Official Video) [320kbps].mp3",
            "<unknown>",
        )
        artist shouldBe "Mavi Gri"
        title shouldBe "Duy Beni"
    }

    @Test
    fun `buildCleanQuery preserves explicit artist without duplicating`() {
        SongMetadataCoreMatcher.buildCleanQuery("Duy Beni (Lyrics)", "Mavi Gri") shouldBe "Mavi Gri Duy Beni"
        SongMetadataCoreMatcher.buildCleanQuery("Mavi Gri - Duy Beni", "Mavi Gri") shouldBe "Mavi Gri - Duy Beni"
    }

    @Test
    fun `pickBest accepts clean candidate parsed from noisy filename`() {
        val candidate = SongMetadataCandidate(
            title = "Duy Beni",
            artist = "Mavi Gri",
            durationSeconds = 210,
            album = "Test Album",
            year = "2024",
            isrc = "TR1234567890",
            source = "deezer",
        )
        val picked = SongMetadataCoreMatcher.pickBest(
            queryTitle = "02 - Mavi Gri - Duy Beni (Official Audio) [FLAC].flac",
            queryArtist = null,
            queryDurationMs = 211_000L,
            candidates = listOf(candidate),
        )
        picked shouldBe candidate
        SongMetadataCoreMatcher.score("Duy Beni", "Mavi Gri", 211_000L, candidate) shouldBeGreaterThan 0.9
    }
}

package com.blackstack.beatbox.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class DesktopMetadataFetcherTest {

    @Test
    fun parsesDeezerMetadataFieldsSafely() {
        val json = """
            {"data":[{
                "title":"Duy Beni",
                "duration":212,
                "release_date":"2024-03-14",
                "track_position":3,
                "isrc":"TRABC2400001",
                "artist":{"name":"Mavi Gri"},
                "album":{"title":"İlham","cover_big":"https://example.com/big.jpg"}
            }]}
        """.trimIndent()
        val list = DesktopMetadataFetcher.parseDeezerCandidates(json)
        assertEquals(1, list.size)
        val item = list.first()
        assertEquals("Duy Beni", item.title)
        assertEquals("Mavi Gri", item.artist)
        assertEquals("İlham", item.album)
        assertEquals("2024", item.year)
        assertEquals("3", item.trackNumber)
        assertEquals("TRABC2400001", item.isrc)
        assertEquals("https://example.com/big.jpg", item.artworkUrl)
    }

    @Test
    fun parsesItunesMetadataFieldsSafely() {
        val json = """
            {"results":[{
                "trackName":"Test Song",
                "artistName":"Test Artist",
                "collectionName":"Test Album",
                "primaryGenreName":"Rock",
                "releaseDate":"2022-07-01T07:00:00Z",
                "trackNumber":5,
                "trackTimeMillis":185000,
                "artworkUrl100":"https://example.com/100x100bb.jpg"
            }]}
        """.trimIndent()
        val item = DesktopMetadataFetcher.parseItunesCandidates(json).firstOrNull()
        assertNotNull(item)
        assertEquals("Rock", item.genre)
        assertEquals("2022", item.year)
        assertEquals("5", item.trackNumber)
        assertEquals(185, item.durationSeconds)
        assertEquals("https://example.com/600x600bb.jpg", item.artworkUrl)
    }
}

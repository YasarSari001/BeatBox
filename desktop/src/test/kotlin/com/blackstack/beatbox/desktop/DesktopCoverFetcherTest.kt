package com.blackstack.beatbox.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class DesktopCoverFetcherTest {
    @Test
    fun parsesAndUpscalesArtworkUrl() {
        val json = """{"resultCount":1,"results":[{"trackName":"Song","artworkUrl100":"https:\/\/is1-ssl.mzstatic.com\/image\/thumb\/abc\/100x100bb.jpg"}]}"""
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/abc/600x600bb.jpg",
            DesktopCoverFetcher.parseArtworkUrl(json),
        )
    }

    @Test
    fun returnsNullWhenNoArtwork() {
        assertNull(DesktopCoverFetcher.parseArtworkUrl("""{"resultCount":0,"results":[]}"""))
        assertNull(DesktopCoverFetcher.parseArtworkUrl("""{"results":[{"artworkUrl100":"not-a-url"}]}"""))
    }

    @Test
    fun cacheKeyIsCaseInsensitiveAndNormalized() {
        assertEquals(
            DesktopCoverFetcher.cacheKey("  Hello World ", "Artist"),
            DesktopCoverFetcher.cacheKey("hello world", " artist "),
        )
        assertNotEquals(
            DesktopCoverFetcher.cacheKey("A", "B"),
            DesktopCoverFetcher.cacheKey("B", "A"),
        )
    }
}

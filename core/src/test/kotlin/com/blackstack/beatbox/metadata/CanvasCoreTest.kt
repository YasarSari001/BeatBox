package com.blackstack.beatbox.metadata

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.util.Base64

class CanvasCoreTest : StringSpec({

    "Spotify track ID extractor parses URI and web links" {
        CanvasCore.extractSpotifyTrackId("spotify:track:0VjIjW4GlUZAMYd2vXMi3b") shouldBe "0VjIjW4GlUZAMYd2vXMi3b"
        CanvasCore.extractSpotifyTrackId("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=abc") shouldBe "4uLU6hMCjMI75M1A2tKUQC"
        CanvasCore.extractSpotifyTrackId("https://open.spotify.com/intl-tr/track/4uLU6hMCjMI75M1A2tKUQC") shouldBe "4uLU6hMCjMI75M1A2tKUQC"
        CanvasCore.extractSpotifyTrackId("https://example.com/track/short") shouldBe null
    }

    "remote Canvas URL validator only accepts trusted HTTPS hosts" {
        CanvasCore.isTrustedRemoteCanvasUrl("https://canvaz.scdn.co/upload/video/abc.cnvs.mp4") shouldBe true
        CanvasCore.isTrustedRemoteCanvasUrl("https://mvod.itunes.apple.com/itunes-assets/P123.m3u8") shouldBe true
        CanvasCore.isTrustedRemoteCanvasUrl("https://is1-ssl.mzstatic.com/video/clip.mp4") shouldBe true

        CanvasCore.isTrustedRemoteCanvasUrl("http://canvaz.scdn.co/video.mp4") shouldBe false
        CanvasCore.isTrustedRemoteCanvasUrl("https://user:pass@canvaz.scdn.co/video.mp4") shouldBe false
        CanvasCore.isTrustedRemoteCanvasUrl("https://canvaz.scdn.co:8443/video.mp4") shouldBe false
        CanvasCore.isTrustedRemoteCanvasUrl("https://evil-scdn.co/video.mp4") shouldBe false
        CanvasCore.isTrustedRemoteCanvasUrl("file:///sdcard/video.mp4") shouldBe false
    }

    "Apple Music JS JWT extractor chooses longest-lived valid AMPWebPlay token" {
        val now = 1_700_000_000L
        val padHeader = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"ES256","kid":"ABCDEF1234567890"}""".toByteArray())
        fun fullJwt(iss: String, exp: Long): String {
            val body = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"iss":"$iss","exp":$exp}""".toByteArray())
            return "$padHeader.$body.signature_part_012345"
        }

        val bundle = """
            var a = "${fullJwt("AMPWebPlay", now + 60)}";
            var b = "${fullJwt("OtherIssuer", now + 90000)}";
            var c = "${fullJwt("AMPWebPlay", now + 3600)}";
            var d = "${fullJwt("AMPWebPlay", now + 86400)}";
        """.trimIndent()

        CanvasCore.extractAmpTokenFromJs(bundle, now) shouldBe (fullJwt("AMPWebPlay", now + 86400) to (now + 86400))
    }

    "Apple Music collection ranking prioritizes album match and rejects remix mismatch" {
        val candidates = listOf(
            CanvasTrackCandidate(
                collectionId = 100L,
                title = "Blinding Lights (Remix)",
                artist = "The Weeknd",
                album = "After Hours (Remix)",
                durationMs = 200_000L,
            ),
            CanvasTrackCandidate(
                collectionId = 200L,
                title = "Blinding Lights",
                artist = "The Weeknd",
                album = "The Highlights",
                durationMs = 200_000L,
            ),
            CanvasTrackCandidate(
                collectionId = 300L,
                title = "Blinding Lights",
                artist = "The Weeknd",
                album = "After Hours",
                durationMs = 200_040L,
            ),
        )
        CanvasCore.rankAppleMusicCollections(
            rawTitle = "Blinding Lights",
            rawArtist = "The Weeknd",
            rawAlbum = "After Hours",
            durationMs = 200_000L,
            candidates = candidates,
        ).shouldContainExactly(300L, 200L)
    }

    "HLS variant selector chooses capped H.264 stream and resolves relative path" {
        val master = "https://mvod.itunes.apple.com/itunes-assets/v4/test/P100_default.m3u8"
        val body = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=900000,RESOLUTION=480x640,CODECS="avc1.4d401f"
            P100_480.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2400000,RESOLUTION=720x960,CODECS="avc1.4d4029"
            P100_720.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=5500000,RESOLUTION=1080x1440,CODECS="avc1.64002a"
            https://mvod.itunes.apple.com/itunes-assets/v4/test/P100_1080.m3u8
        """.trimIndent()

        CanvasCore.selectBestHlsVariant(master, body, maxShortEdgePx = 720) shouldBe
            "https://mvod.itunes.apple.com/itunes-assets/v4/test/P100_720.m3u8"
    }

    "Spotify TOTP generator produces deterministic 6-digit code matching reference vector" {
        CanvasCore.generateSpotifyTotp(1_700_000_000_000L) shouldBe "371599"
    }

    "Spotify track ranking prioritizes album match and rejects remixes or invalid IDs" {
        val candidates = listOf(
            SpotifyTrackCandidate(
                id = "bad_id",
                title = "Houdini",
                artist = "Dua Lipa",
                album = "Radical Optimism",
                durationMs = 186_000L,
            ),
            SpotifyTrackCandidate(
                id = "1111111111111111111111",
                title = "Houdini (Remix)",
                artist = "Dua Lipa",
                album = "Houdini Remixes",
                durationMs = 186_000L,
            ),
            SpotifyTrackCandidate(
                id = "2222222222222222222222",
                title = "Houdini",
                artist = "Dua Lipa",
                album = "Hits Collection",
                durationMs = 186_000L,
            ),
            SpotifyTrackCandidate(
                id = "6D8y7Bck8h11byRY88Pt2z",
                title = "Houdini",
                artist = "Dua Lipa",
                album = "Radical Optimism",
                durationMs = 185_900L,
            ),
        )
        CanvasCore.rankSpotifyTrackIds(
            rawTitle = "Houdini",
            rawArtist = "Dua Lipa",
            rawAlbum = "Radical Optimism",
            durationMs = 186_000L,
            candidates = candidates,
        ).shouldContainExactly("6D8y7Bck8h11byRY88Pt2z", "2222222222222222222222")
    }
})

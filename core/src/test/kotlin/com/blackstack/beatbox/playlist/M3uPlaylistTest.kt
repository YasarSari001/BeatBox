package com.blackstack.beatbox.playlist

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class M3uPlaylistTest : StringSpec({

    data class FakeSong(val file: String, val title: String, val artist: String)

    "format ve parse dongusu veriyi korur" {
        val entries = listOf(
            M3uEntry(location = "C:\\Music\\Sezen - Gulumse.mp3", title = "Gülümse", artist = "Sezen Aksu", durationSeconds = 245),
            M3uEntry(location = "/storage/emulated/0/Music/NoArtist.flac", title = "Intro", artist = null, durationSeconds = 90),
        )
        val text = M3uPlaylist.format(entries)
        val parsed = M3uPlaylist.parse(text)

        parsed.size shouldBe 2
        parsed[0].artist shouldBe "Sezen Aksu"
        parsed[0].title shouldBe "Gülümse"
        parsed[0].durationSeconds shouldBe 245
        parsed[0].location shouldBe "C:\\Music\\Sezen - Gulumse.mp3"
        parsed[1].artist shouldBe null
        parsed[1].title shouldBe "Intro"
        parsed[1].durationSeconds shouldBe 90
    }

    "satir sonu iceren baslik ve sanatci temizlenir" {
        val text = M3uPlaylist.format(
            listOf(M3uEntry(location = "track.mp3", title = "A\nB", artist = "X\r\nY", durationSeconds = 12))
        )
        val parsed = M3uPlaylist.parse(text)
        parsed.size shouldBe 1
        parsed[0].artist shouldBe "X Y"
        parsed[0].title shouldBe "A B"
    }

    "bom ve yorum satirlari guvenle atlanir" {
        val raw = "\uFEFF#EXTM3U\r\n# yorum\r\n#EXTINF:180,Sanatci - Sarki\r\nD:\\Muzik\\sarki.mp3\r\n"
        val parsed = M3uPlaylist.parse(raw)
        parsed.size shouldBe 1
        parsed[0].location shouldBe "D:\\Muzik\\sarki.mp3"
        parsed[0].durationSeconds shouldBe 180
        parsed[0].artist shouldBe "Sanatci"
        parsed[0].title shouldBe "Sarki"
    }

    "windows ve android yollari dosya adi ve metadata ile eslesir" {
        val library = listOf(
            FakeSong("Gulumse.flac", "Gülümse", "Sezen Aksu"),
            FakeSong("Track02.mp3", "Yalnızlık", "Tarkan"),
            FakeSong("CopyA.mp3", "Ortak", "A"),
            FakeSong("CopyB.mp3", "Ortak", "B"),
        )
        val byStem = M3uPlaylist.matchLocation(
            M3uEntry("C:\\Users\\Ali\\Music\\Gulumse.mp3"),
            library,
            { it.file }, { it.title }, { it.artist },
        )
        byStem?.title shouldBe "Gülümse"

        val byMeta = M3uPlaylist.matchLocation(
            M3uEntry("different_name.mp3", title = "Ortak", artist = "B"),
            library,
            { it.file }, { it.title }, { it.artist },
        )
        byMeta?.file shouldBe "CopyB.mp3"

        val ambiguousTitle = M3uPlaylist.matchLocation(
            M3uEntry("unknown.mp3", title = "Ortak", artist = null),
            library,
            { it.file }, { it.title }, { it.artist },
        )
        ambiguousTitle shouldBe null
    }
})

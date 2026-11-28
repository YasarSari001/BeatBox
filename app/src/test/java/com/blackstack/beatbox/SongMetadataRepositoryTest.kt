package com.blackstack.beatbox

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import com.blackstack.beatbox.metadata.SongMetadataRepository

/**
 * Otomatik meta veri uygulamasının "mevcut değeri koru" kuralını doğrular.
 */
class SongMetadataRepositoryTest : StringSpec({

    "çözülen sanatçı yalnızca bilinmeyen alana yazılır" {
        val unknown = song(1, "<unknown>")
        val known = song(2, "Mevcut Sanatçı")

        val result = SongMetadataRepository.applyResolved(
            songs = listOf(unknown, known),
            id = 1,
            artist = "Mavi Gri",
            artworkPath = "/art/1.jpg"
        )

        result[0].artist shouldBe "Mavi Gri"
        result[0].artworkPath shouldBe "/art/1.jpg"
        result[1].artist shouldBe "Mevcut Sanatçı"
        result[1].artworkPath shouldBe null
    }

    "yerel kapak çevrim içi kapakla ezilmez" {
        val withLocalArt = song(1, "<unknown>", artworkPath = "/local/cover.jpg")

        val result = SongMetadataRepository.applyResolved(
            songs = listOf(withLocalArt),
            id = 1,
            artist = "Mavi Gri",
            artworkPath = "/online/cover.jpg"
        )

        result.single().artworkPath shouldBe "/local/cover.jpg"
    }

    "çözülen albüm yalnızca boş alana yazılır" {
        val noAlbum = song(1, "Mevcut Sanatçı")
        val withAlbum = song(2, "Mevcut Sanatçı", albumName = "Yerel Albüm")

        val result = SongMetadataRepository.applyResolved(
            songs = listOf(noAlbum, withAlbum),
            id = 1,
            artist = "Çevrim İçi Sanatçı",
            artworkPath = null,
            album = "Çevrim İçi Albüm"
        )
        val untouched = SongMetadataRepository.applyResolved(
            songs = listOf(withAlbum),
            id = 2,
            artist = "Çevrim İçi Sanatçı",
            artworkPath = null,
            album = "Çevrim İçi Albüm"
        )

        result[0].albumName shouldBe "Çevrim İçi Albüm"
        result[1].albumName shouldBe "Yerel Albüm"
        untouched.single().albumName shouldBe "Yerel Albüm"
    }

    "ayar anahtarı BeatBoxSettings tercihlerinden okunur" {
        val context = mockk<Context>()
        val settings = mockk<SharedPreferences>()
        every {
            context.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
        } returns settings
        every { settings.getBoolean("auto_song_metadata", true) } returns false

        SongMetadataRepository.isEnabled(context) shouldBe false
    }

    "eşleşmeyen şarkı değişmeden kalır" {
        val song = song(1, "<unknown>")

        val result = SongMetadataRepository.applyResolved(
            songs = listOf(song),
            id = 99,
            artist = "Başka Sanatçı",
            artworkPath = "/art/99.jpg"
        )

        result.single() shouldBe song
    }
})

private fun song(
    id: Long,
    artist: String,
    artworkPath: String? = null,
    albumName: String? = null
) = AudioFile(
    id = id,
    title = "Şarkı $id",
    artist = artist,
    duration = 180_000L,
    uri = mockk<Uri>(relaxed = true),
    albumId = 0L,
    folderName = "Music",
    dateAdded = 0L,
    artworkPath = artworkPath,
    albumName = albumName
)

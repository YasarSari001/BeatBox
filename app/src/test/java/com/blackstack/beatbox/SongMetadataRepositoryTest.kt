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

    "kirli başlık ve klasör adı albümü düzeltilir ama temiz veriler korunur" {
        val dirty = AudioFile(
            id = 10L,
            title = "01 - Mavi Gri - Duy Beni (Official Video)",
            artist = "<unknown>",
            duration = 210_000L,
            uri = mockk<Uri>(relaxed = true),
            albumId = 0L,
            folderName = "Download",
            dateAdded = 0L,
            artworkPath = null,
            albumName = "Download",
        )
        val clean = song(11L, "Mavi Gri", albumName = "Gerçek Albüm").copy(title = "Temiz Şarkı")

        val fixed = SongMetadataRepository.applyResolved(
            songs = listOf(dirty, clean),
            id = 10L,
            artist = "Mavi Gri",
            artworkPath = "/art/10.jpg",
            album = "Duy Beni EP",
            title = "Duy Beni",
        )
        val untouched = SongMetadataRepository.applyResolved(
            songs = listOf(clean),
            id = 11L,
            artist = "Başka",
            artworkPath = "/art/11.jpg",
            album = "Başka Albüm",
            title = "Başka Başlık",
        )

        fixed[0].title shouldBe "Duy Beni"
        fixed[0].artist shouldBe "Mavi Gri"
        fixed[0].albumName shouldBe "Duy Beni EP"
        untouched.single().title shouldBe "Temiz Şarkı"
        untouched.single().albumName shouldBe "Gerçek Albüm"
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

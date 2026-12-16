package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.desktop.lyrics.SyncedLyricsLine
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ShareCardTest {

    @Test
    fun cardHeightMatchesFormatRatio() {
        assertEquals(1350, cardHeight(1080, ShareCardFormat.FEED))
        assertEquals(1920, cardHeight(1080, ShareCardFormat.STORY))
        assertEquals(1280, cardHeight(720, ShareCardFormat.STORY))
    }

    @Test
    fun rendersFeedAndStoryAtRequestedWidth() {
        val spec = ShareCardSpec(title = "Song", artist = "Artist", lines = listOf("Hello world"))
        val feed = renderShareCard(spec, 540)
        assertEquals(540, feed.width)
        assertEquals(675, feed.height)
        val story = renderShareCard(spec.copy(format = ShareCardFormat.STORY), 360)
        assertEquals(360, story.width)
        assertEquals(640, story.height)
    }

    @Test
    fun paperTemplateHasLightOpaqueBackground() {
        val image = renderShareCard(
            ShareCardSpec(
                title = "Song",
                artist = "Artist",
                lines = listOf("A line"),
                template = ShareCardTemplate.PAPER,
            ),
            1080,
        )
        assertEquals(0xFFF4EFE6.toInt(), image.getRGB(4, 4))
    }

    @Test
    fun nightTemplateDrawsAccentStripOnDarkBackground() {
        val accent = 0xFFFF3366.toInt()
        val image = renderShareCard(
            ShareCardSpec(
                title = "Song",
                artist = "Artist",
                lines = listOf("A line"),
                template = ShareCardTemplate.NIGHT,
                accent = accent,
            ),
            1080,
        )
        assertEquals(accent, image.getRGB(540, 2))
        assertEquals(0xFF0A0A0D.toInt(), image.getRGB(4, 40))
    }

    @Test
    fun progressBarIsDrawnAtBottom() {
        val accent = 0xFFFF3366.toInt()
        val base = ShareCardSpec(
            title = "Song",
            artist = "Artist",
            lines = listOf("A line"),
            template = ShareCardTemplate.NIGHT,
            accent = accent,
        )
        val full = renderShareCard(base.copy(progress = 1f), 1080)
        // İlerleme çubuğu: y = h - 60, yükseklik 6, x = 120..960 (1080 genişlikte).
        assertEquals(accent, full.getRGB(540, 1350 - 57))

        val quarter = renderShareCard(base.copy(progress = 0.25f), 1080)
        assertEquals(accent, quarter.getRGB(200, 1350 - 57))
        assertFalse(quarter.getRGB(540, 1350 - 57) == accent)
    }

    @Test
    fun rendersWithoutArtworkOrLyrics() {
        val spec = ShareCardSpec(title = "Only title", artist = "", lines = emptyList())
        val image = renderShareCard(spec, 270)
        assertEquals(270, image.width)
        assertEquals(cardHeight(270, ShareCardFormat.FEED), image.height)
        // Zemin boyanmış olmalı (tamamen saydam kalmamalı).
        assertTrue(((image.getRGB(2, 2) ushr 24) and 0xFF) > 0)
    }

    @Test
    fun rendersWithArtworkAndPhotoWithoutError() {
        val artwork = BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB).apply {
            val g = createGraphics()
            g.color = Color(20, 140, 220)
            g.fillRect(0, 0, 64, 64)
            g.dispose()
        }
        val photo = BufferedImage(80, 120, BufferedImage.TYPE_INT_RGB).apply {
            val g = createGraphics()
            g.color = Color(10, 50, 30)
            g.fillRect(0, 0, 80, 120)
            g.dispose()
        }
        ShareCardTemplate.values().forEach { template ->
            val image = renderShareCard(
                ShareCardSpec(
                    title = "Song",
                    artist = "Artist",
                    lines = listOf("One", "Two"),
                    template = template,
                    artwork = artwork,
                    photo = if (template == ShareCardTemplate.AURORA) photo else null,
                ),
                270,
            )
            assertEquals(270, image.width)
            assertEquals(cardHeight(270, ShareCardFormat.FEED), image.height)
        }
        // Fotoğraflı kartta yazılar açık renkli olur; köşe koyu perdeyle kaplanır.
        val withPhoto = renderShareCard(
            ShareCardSpec(
                title = "Song",
                artist = "Artist",
                lines = listOf("One"),
                template = ShareCardTemplate.PAPER,
                photo = photo,
            ),
            270,
        )
        val corner = withPhoto.getRGB(2, 2)
        assertTrue(((corner shr 16) and 0xFF) < 60)
    }

    @Test
    fun videoFrameSpecFollowsLyricsTimeline() {
        val base = ShareCardSpec(
            title = "Song",
            artist = "Artist",
            lines = listOf("Static"),
            accent = 0xFFAA00FF.toInt(),
        )
        val lines = listOf(
            ShareCardLine("First", 0L),
            ShareCardLine("Second", 1000L),
        )
        val first = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 0, frameCount = 48)
        assertEquals(listOf("First"), first.lines)
        assertClose(0f, first.lyricReveal)
        assertClose(1f / 48, first.progress!!)
        assertClose(1f, first.artScale)
        assertClose(0f, first.sweep)

        val secondLine = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 24, frameCount = 48)
        assertEquals(listOf("Second"), secondLine.lines)
        assertClose(0f, secondLine.lyricReveal)
        assertClose(25f / 48, secondLine.progress!!)
        assertClose(1f + 0.05f * 24 / 48, secondLine.artScale)
        assertClose(0.5f, secondLine.sweep)

        // 25. kare: t = 1041 ms, ikinci satır 41 ms önce başladı.
        val entering = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 25, frameCount = 48)
        val entered = 41f / 350f
        assertClose(1f - (1f - entered) * (1f - entered), entering.lyricReveal, 0.001f)

        // 36. kare: t = 1500 ms, giriş animasyonu tamamlandı.
        val settled = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 36, frameCount = 48)
        assertEquals(listOf("Second"), settled.lines)
        assertClose(1f, settled.lyricReveal)
    }

    @Test
    fun videoFrameBeforeFirstLineKeepsSelectedLines() {
        val base = ShareCardSpec(title = "Song", artist = "Artist", lines = listOf("Chosen"))
        val lines = listOf(ShareCardLine("Later", 500L))
        val before = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 0, frameCount = 24)
        assertEquals(listOf("Chosen"), before.lines)
        val after = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 12, frameCount = 24)
        assertEquals(listOf("Later"), after.lines)
    }

    @Test
    fun unsyncedLinesStayStaticInVideoFrames() {
        val base = ShareCardSpec(title = "Song", artist = "Artist", lines = listOf("One", "Two"))
        val lines = listOf(ShareCardLine("One", 0L), ShareCardLine("Two", 0L))
        val start = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 0, frameCount = 24)
        assertEquals(listOf("One", "Two"), start.lines)
        assertClose(0f, start.lyricReveal)
        val middle = cardVideoFrameSpec(base, lines, fromMs = 0L, fps = 24, index = 12, frameCount = 24)
        assertEquals(listOf("One", "Two"), middle.lines)
        assertClose(1f, middle.lyricReveal)
        assertClose(13f / 24, middle.progress!!)
    }

    @Test
    fun cardVideoFrameCountUsesDurationAndFps() {
        assertEquals(72, cardVideoFrameCount(3))
        assertEquals(144, cardVideoFrameCount(6))
        assertEquals(240, cardVideoFrameCount(10))
        assertEquals(360, cardVideoFrameCount(15))
        assertEquals(24, cardVideoFrameCount(0))
    }

    @Test
    fun usableLinesSkipBlankAndPunctuationAndSortByTime() {
        val raw = listOf(
            SyncedLyricsLine(timestampMs = 2000L, text = "  Second line  "),
            SyncedLyricsLine(timestampMs = 0L, text = "..."),
            SyncedLyricsLine(timestampMs = 1000L, text = "   "),
            SyncedLyricsLine(timestampMs = 500L, text = "First line"),
            SyncedLyricsLine(timestampMs = 1500L, text = "♪"),
        )
        val usable = cardUsableLines(raw)
        assertEquals(listOf("First line", "Second line"), usable.map { it.text })
        assertEquals(listOf(500L, 2000L), usable.map { it.startMs })
    }

    @Test
    fun initialLineFollowsPositionAndHandlesUnsynced() {
        val lines = listOf(
            ShareCardLine("A", 0L),
            ShareCardLine("B", 1000L),
            ShareCardLine("C", 2000L),
        )
        assertEquals(0, initialCardLineIndex(lines, positionMs = 0L))
        assertEquals(0, initialCardLineIndex(lines, positionMs = 999L))
        assertEquals(1, initialCardLineIndex(lines, positionMs = 1500L))
        assertEquals(2, initialCardLineIndex(lines, positionMs = 99_000L))
        // İlk satır henüz başlamadıysa ilk satır seçilir.
        val later = listOf(ShareCardLine("A", 500L), ShareCardLine("B", 900L))
        assertEquals(0, initialCardLineIndex(later, positionMs = 100L))
        // Senkronsuz sözlerde tüm zamanlar sıfırdır; ilk satır seçilir.
        val unsynced = listOf(ShareCardLine("A", 0L), ShareCardLine("B", 0L), ShareCardLine("C", 0L))
        assertEquals(0, initialCardLineIndex(unsynced, positionMs = 50_000L))
        assertEquals(-1, initialCardLineIndex(emptyList(), positionMs = 0L))
    }

    @Test
    fun savePngWritesReadableImageIntoGivenDirectory() {
        val dir = Files.createTempDirectory("beatbox-card-test").toFile()
        try {
            val image = renderShareCard(
                ShareCardSpec(title = "Title", artist = "Artist", lines = listOf("Line")),
                width = 270,
            )
            val result = ShareCardIO.savePng(image, dir, "card.png")
            val file = result.getOrThrow()
            assertTrue(file.isFile)
            assertTrue(file.length() > 0)
            val decoded = ImageIO.read(file)
            assertNotNull(decoded)
            assertEquals(270, decoded.width)
            assertEquals(cardHeight(270, ShareCardFormat.FEED), decoded.height)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun cleanupOldFilesRemovesOnlyOldFiles() {
        val dir = Files.createTempDirectory("beatbox-card-cleanup").toFile()
        try {
            val old = File(dir, "old.png").apply { writeText("x") }
            val fresh = File(dir, "fresh.png").apply { writeText("x") }
            val longAgo = System.currentTimeMillis() - 40L * 24 * 60 * 60 * 1000
            assertTrue(old.setLastModified(longAgo))
            ShareCardIO.cleanupOldFiles(dir)
            assertFalse(old.exists())
            assertTrue(fresh.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun assertClose(expected: Float, actual: Float, tolerance: Float = 1e-4f) {
        assertTrue(
            abs(expected - actual) <= tolerance,
            "Beklenen $expected, bulunan $actual",
        )
    }
}

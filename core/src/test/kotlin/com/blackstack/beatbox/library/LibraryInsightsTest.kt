package com.blackstack.beatbox.library

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

class LibraryInsightsTest : StringSpec({

    data class Track(
        val id: Long,
        val title: String,
        val artist: String,
        val durationMs: Long,
        val rating: Int = 0,
        val dateAddedSec: Long = 0L,
        val plays: Int = 0,
    )

    "yinelenen sarki bulucu yakin sureli kopyalari gruplar" {
        val tracks = listOf(
            Track(1, "Gülümse", "Sezen Aksu", 240_000L),
            Track(2, "  gülümse ", "Sezen  Aksu", 242_000L),
            Track(3, "Gülümse", "Sezen Aksu", 360_000L), // extended mix -> ayri
            Track(4, "Tekil", "Tarkan", 200_000L),
        )

        val groups = LibraryInsights.findDuplicates(
            tracks, { it.title }, { it.artist }, { it.durationMs }
        )

        groups shouldHaveSize 1
        groups.first().map { it.id } shouldBe listOf(1L, 2L)
    }

    "akilli liste kurali tum kosullari birlikte uygular" {
        val now = 1_700_000_000L
        val tracks = listOf(
            Track(1, "A", "X", 210_000L, rating = 5, dateAddedSec = now - 86_400L, plays = 0),
            Track(2, "B", "X", 210_000L, rating = 5, dateAddedSec = now - 86_400L, plays = 3),
            Track(3, "C", "X", 400_000L, rating = 5, dateAddedSec = now - 86_400L, plays = 0),
            Track(4, "D", "X", 210_000L, rating = 3, dateAddedSec = now - 86_400L, plays = 0),
            Track(5, "E", "X", 210_000L, rating = 4, dateAddedSec = now - 40L * 86_400L, plays = 0),
        )
        val rule = SmartPlaylistRule(
            id = "r1",
            name = "Yeni Kesif",
            minRating = 4,
            minDurationSec = 180,
            maxDurationSec = 300,
            addedWithinDays = 30,
            neverPlayedOnly = true,
        )

        val result = LibraryInsights.filterByRule(
            rule = rule,
            items = tracks,
            ratingOf = { it.rating },
            durationMsOf = { it.durationMs },
            dateAddedSecOf = { it.dateAddedSec },
            playCountOf = { it.plays },
            nowEpochSec = now,
        )

        result.map { it.id } shouldBe listOf(1L)
    }
})

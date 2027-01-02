package com.blackstack.beatbox

import android.net.Uri
import com.blackstack.beatbox.ui.home.buildSpeedDialSongs
import com.blackstack.beatbox.ui.home.greetingKeyForHour
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk

/**
 * Ana sayfa selamlamasının saat sınırlarını ve hızla erişim sıralamasını doğrular.
 */
class HomeGreetingTest : StringSpec({

    fun fakeSong(id: Long, dateAdded: Long) = AudioFile(
        id = id,
        title = "Song $id",
        artist = "Artist $id",
        duration = 180_000L,
        uri = mockk<Uri>(relaxed = true),
        albumId = 0L,
        folderName = "Music",
        dateAdded = dateAdded,
    )

    "morning starts at 05:00" {
        greetingKeyForHour(4) shouldBe "good_evening"
        greetingKeyForHour(5) shouldBe "good_morning"
        greetingKeyForHour(11) shouldBe "good_morning"
    }

    "afternoon covers 12:00 to 17:59" {
        greetingKeyForHour(12) shouldBe "good_afternoon"
        greetingKeyForHour(17) shouldBe "good_afternoon"
    }

    "evening covers the remaining hours" {
        greetingKeyForHour(18) shouldBe "good_evening"
        greetingKeyForHour(23) shouldBe "good_evening"
        greetingKeyForHour(0) shouldBe "good_evening"
    }

    "speed dial prioritizes play frequency then recency favorites and newest" {
        val songs = (1L..12L).map { fakeSong(it, dateAdded = it * 10L) }
        val ranked = buildSpeedDialSongs(
            allAudioList = songs,
            playCounts = mapOf(3L to 12, 7L to 5, 2L to 5),
            lastPlayedMs = mapOf(7L to 200L, 2L to 500L),
            historyIds = listOf(10L),
            favoriteIds = setOf("5"),
            limit = 9,
        )
        ranked.size shouldBe 9
        ranked.map { it.id }.take(5) shouldBe listOf(3L, 2L, 7L, 10L, 5L)
    }
})

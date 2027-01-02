package com.blackstack.beatbox

import com.blackstack.beatbox.audio.ReverbEnvironment
import com.blackstack.beatbox.audio.SpatialAudioMath
import com.blackstack.beatbox.library.AchievementBadgeId
import com.blackstack.beatbox.library.ListeningAchievements
import com.blackstack.beatbox.library.MasteryTier
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeGreaterThan as shouldDoubleBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

class SpatialAndAchievementsTest : StringSpec({

    "spatial math downmixes mono and compresses night DRC safely" {
        SpatialAudioMath.applyMonoDownmix(0.8, -0.2) shouldBe 0.30000000000000004
        SpatialAudioMath.applyNightDrcSample(1.0) shouldBeLessThanOrEqual 0.85
        SpatialAudioMath.applyNightDrcSample(0.1) shouldDoubleBeGreaterThan 0.1
        ReverbEnvironment.fromName("CONCERT_HALL") shouldBe ReverbEnvironment.CONCERT_HALL
        ReverbEnvironment.fromName("unknown") shouldBe ReverbEnvironment.NONE
    }

    "evaluates artist mastery tiers and achievement badges" {
        ListeningAchievements.tierForPlays(9) shouldBe null
        ListeningAchievements.tierForPlays(10) shouldBe MasteryTier.BRONZE
        ListeningAchievements.tierForPlays(25) shouldBe MasteryTier.SILVER
        ListeningAchievements.tierForPlays(50) shouldBe MasteryTier.GOLD
        ListeningAchievements.tierForPlays(100) shouldBe MasteryTier.PLATINUM

        val report = ListeningAchievements.evaluate(
            totalSeconds = 12 * 3600L,
            totalPlays = 150,
            distinctSongs = 60,
            currentStreak = 8,
            longestStreak = 12,
            weekPlays = 40,
            monthPlays = 140,
            artistPlayCounts = mapOf("Alpha" to 110, "Beta" to 30, "Gamma" to 5),
            weeklyGoal = 50,
            monthlyGoal = 200,
        )
        report.artistMasteries.size shouldBe 2
        report.artistMasteries.first().tier shouldBe MasteryTier.PLATINUM
        report.badges.first { it.id == AchievementBadgeId.STREAK_7 }.unlocked shouldBe true
        report.badges.first { it.id == AchievementBadgeId.STREAK_30 }.unlocked shouldBe false
        report.badges.first { it.id == AchievementBadgeId.MARATHON_10H }.unlocked shouldBe true
        report.badges.first { it.id == AchievementBadgeId.SUPERFAN }.unlocked shouldBe true
        report.badges.first { it.id == AchievementBadgeId.AUDIOPHILE_100H }.progress shouldBeGreaterThan 0.1f
    }
})

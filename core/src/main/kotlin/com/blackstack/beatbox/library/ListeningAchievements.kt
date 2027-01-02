package com.blackstack.beatbox.library

enum class MasteryTier {
    BRONZE,
    SILVER,
    GOLD,
    PLATINUM,
}

data class ArtistMasteryBadge(
    val artist: String,
    val plays: Int,
    val tier: MasteryTier,
    val nextTierPlays: Int?,
)

enum class AchievementBadgeId {
    FIRST_STEPS,
    STREAK_7,
    STREAK_30,
    EXPLORER_50,
    MARATHON_10H,
    AUDIOPHILE_100H,
    SUPERFAN,
}

data class AchievementBadge(
    val id: AchievementBadgeId,
    val unlocked: Boolean,
    val progress: Float,
)

data class ListeningGoalsProgress(
    val weeklyPlays: Int,
    val weeklyGoal: Int,
    val monthlyPlays: Int,
    val monthlyGoal: Int,
)

data class ListeningAchievementsReport(
    val goals: ListeningGoalsProgress,
    val badges: List<AchievementBadge>,
    val artistMasteries: List<ArtistMasteryBadge>,
)

/** Evaluates weekly/monthly goals, achievement badges, and artist mastery tiers. */
object ListeningAchievements {

    fun tierForPlays(plays: Int): MasteryTier? = when {
        plays >= 100 -> MasteryTier.PLATINUM
        plays >= 50 -> MasteryTier.GOLD
        plays >= 25 -> MasteryTier.SILVER
        plays >= 10 -> MasteryTier.BRONZE
        else -> null
    }

    private fun nextThreshold(tier: MasteryTier): Int? = when (tier) {
        MasteryTier.BRONZE -> 25
        MasteryTier.SILVER -> 50
        MasteryTier.GOLD -> 100
        MasteryTier.PLATINUM -> null
    }

    fun evaluate(
        totalSeconds: Long,
        totalPlays: Int,
        distinctSongs: Int,
        currentStreak: Int,
        longestStreak: Int,
        weekPlays: Int,
        monthPlays: Int,
        artistPlayCounts: Map<String, Int>,
        weeklyGoal: Int = 50,
        monthlyGoal: Int = 200,
    ): ListeningAchievementsReport {
        val safeWeeklyGoal = weeklyGoal.coerceAtLeast(1)
        val safeMonthlyGoal = monthlyGoal.coerceAtLeast(1)
        val bestStreak = maxOf(currentStreak, longestStreak)
        val maxArtistPlays = artistPlayCounts.values.maxOrNull() ?: 0

        val badges = listOf(
            badge(AchievementBadgeId.FIRST_STEPS, totalPlays, 10),
            badge(AchievementBadgeId.STREAK_7, bestStreak, 7),
            badge(AchievementBadgeId.STREAK_30, bestStreak, 30),
            badge(AchievementBadgeId.EXPLORER_50, distinctSongs, 50),
            badge(AchievementBadgeId.MARATHON_10H, (totalSeconds / 3600L).toInt(), 10),
            badge(AchievementBadgeId.AUDIOPHILE_100H, (totalSeconds / 3600L).toInt(), 100),
            badge(AchievementBadgeId.SUPERFAN, maxArtistPlays, 50),
        )

        val masteries = artistPlayCounts.entries
            .mapNotNull { (artist, plays) ->
                val tier = tierForPlays(plays) ?: return@mapNotNull null
                ArtistMasteryBadge(
                    artist = artist,
                    plays = plays,
                    tier = tier,
                    nextTierPlays = nextThreshold(tier),
                )
            }
            .sortedByDescending { it.plays }
            .take(10)

        return ListeningAchievementsReport(
            goals = ListeningGoalsProgress(
                weeklyPlays = weekPlays.coerceAtLeast(0),
                weeklyGoal = safeWeeklyGoal,
                monthlyPlays = monthPlays.coerceAtLeast(0),
                monthlyGoal = safeMonthlyGoal,
            ),
            badges = badges,
            artistMasteries = masteries,
        )
    }

    private fun badge(id: AchievementBadgeId, value: Int, target: Int): AchievementBadge {
        val safeTarget = target.coerceAtLeast(1)
        return AchievementBadge(
            id = id,
            unlocked = value >= safeTarget,
            progress = (value.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f),
        )
    }
}

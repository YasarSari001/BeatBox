package com.blackstack.beatbox.ui.dialogs

import com.blackstack.beatbox.*
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.LinearProgressIndicator
import com.blackstack.beatbox.library.AchievementBadgeId
import com.blackstack.beatbox.library.ListeningAchievements
import com.blackstack.beatbox.library.MasteryTier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.blackstack.beatbox.library.ListeningStats
import com.blackstack.beatbox.library.SongStat
import com.blackstack.beatbox.library.clearListeningStats
import com.blackstack.beatbox.ui.components.AlbumArtImage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Dinleme özeti ("Wrapped") ekranı.
 *
 * Tam ekran açar; üstte toplam dinleme süresi, altında Genel / En çok / Son
 * sekmeleri bulunur. Veriler [ListeningStats] üzerinden tercih dosyasından
 * hesaplanır; bileşen yalnızca gösterimden sorumludur.
 */
@Composable
fun WrappedDialog(
    strings: Strings,
    ctx: Context,
    prefs: SharedPreferences,
    allAudioList: List<AudioFile>,
    currentLang: AppLanguage,
    onPlaySong: (AudioFile, List<AudioFile>) -> Unit,
    onPlayPlaylist: (List<AudioFile>) -> Unit,
    onAddToQueue: (List<AudioFile>) -> Unit,
    onDismiss: () -> Unit
) {
    val locale = remember(currentLang) { Locale.forLanguageTag(currentLang.code) }
    var tab by remember { mutableStateOf(0) }
    var version by remember { mutableStateOf(0) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showShareCard by remember { mutableStateOf(false) }
    val stats = remember(prefs, allAudioList, version) { ListeningStats.from(prefs, allAudioList) }
    // Günlük, haftalık ve aylık çalma hedefleri.
    val dailyGoal = remember(prefs) { prefs.getInt("daily_goal_plays", 10) }
    val weeklyGoal = remember(prefs) { prefs.getInt("weekly_goal_plays", 50) }
    val monthlyGoal = remember(prefs) { prefs.getInt("monthly_goal_plays", 200) }

    BackHandler(onBack = onDismiss)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // Üst başlık: toplam dinleme süresi ve sayılar.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            ) {
                Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            strings.get("stats_listen_time"),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showShareCard = true }) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = strings.get("share_summary"),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = strings.get("close"),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatDuration(stats.totalSeconds, strings),
                        color = Color.White,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 48.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${stats.totalPlays} ${strings.get("stats_plays_word")} · " +
                            "${stats.distinctSongs} ${strings.get("stats_distinct_word")}",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp
                    )
                }
            }

            // Sekmeler: Genel / En çok / Son.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(4.dp)
            ) {
                listOf("stats_tab_overview", "stats_tab_top", "stats_tab_recent").forEachIndexed { index, key ->
                    val selected = tab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                else Color.Transparent
                            )
                            .clickable { tab = index }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            strings.get(key),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                        )
                    }
                }
            }

            when (tab) {
                0 -> StatsOverviewTab(
                    strings = strings,
                    stats = stats,
                    locale = locale,
                    dailyGoal = dailyGoal,
                    weeklyGoal = weeklyGoal,
                    monthlyGoal = monthlyGoal,
                    onPlaySong = onPlaySong
                )
                1 -> StatsTopTab(
                    strings = strings,
                    stats = stats,
                    locale = locale,
                    onPlaySong = onPlaySong,
                    onPlayPlaylist = onPlayPlaylist,
                    onAddToQueue = onAddToQueue,
                    onReset = { showResetConfirm = true }
                )
                else -> StatsRecentTab(
                    strings = strings,
                    stats = stats,
                    locale = locale,
                    onPlaySong = onPlaySong
                )
            }
        }
    }

    if (showShareCard) {
        WrappedShareCardSheet(
            stats = stats,
            strings = strings,
            onShareText = { shareStats(ctx, strings, stats) },
            onDismiss = { showShareCard = false },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(strings.get("stats_reset"), fontWeight = FontWeight.Bold) },
            text = { Text(strings.get("stats_reset_confirm")) },
            confirmButton = {
                TextButton(onClick = {
                    clearListeningStats(prefs)
                    version++
                    showResetConfirm = false
                }) {
                    Text(strings.get("ok"), color = Color(0xFFE5484D), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(strings.get("cancel"))
                }
            }
        )
    }
}

/** Genel sekmesi: 1 numara, seri, son 7 gün grafiği, yeniden keşfet. */
@Composable
private fun GoalsAndBadgesCard(
    strings: Strings,
    report: com.blackstack.beatbox.library.ListeningAchievementsReport,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.get("goals_and_badges"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            val weeklyFrac = (report.goals.weeklyPlays.toFloat() / report.goals.weeklyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            val monthlyFrac = (report.goals.monthlyPlays.toFloat() / report.goals.monthlyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.get("weekly_goal"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${report.goals.weeklyPlays} / ${report.goals.weeklyGoal}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { weeklyFrac },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.get("monthly_goal"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${report.goals.monthlyPlays} / ${report.goals.monthlyGoal}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { monthlyFrac },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(report.badges, key = { it.id.name }) { badge ->
                    val labelKey = when (badge.id) {
                        AchievementBadgeId.FIRST_STEPS -> "badge_first_steps"
                        AchievementBadgeId.STREAK_7 -> "badge_streak_7"
                        AchievementBadgeId.STREAK_30 -> "badge_streak_30"
                        AchievementBadgeId.EXPLORER_50 -> "badge_explorer_50"
                        AchievementBadgeId.MARATHON_10H -> "badge_marathon_10h"
                        AchievementBadgeId.AUDIOPHILE_100H -> "badge_audiophile_100h"
                        AchievementBadgeId.SUPERFAN -> "badge_superfan"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (badge.unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Flag,
                                null,
                                tint = if (badge.unlocked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.get(labelKey),
                                fontSize = 11.sp,
                                fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Normal,
                                color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsOverviewTab(
    strings: Strings,
    stats: ListeningStats,
    locale: Locale,
    dailyGoal: Int,
    weeklyGoal: Int = 50,
    monthlyGoal: Int = 200,
    onPlaySong: (AudioFile, List<AudioFile>) -> Unit
) {
    val report = remember(stats, weeklyGoal, monthlyGoal) {
        ListeningAchievements.evaluate(
            totalSeconds = stats.totalSeconds,
            totalPlays = stats.totalPlays,
            distinctSongs = stats.distinctSongs,
            currentStreak = stats.currentStreak,
            longestStreak = stats.longestStreak,
            weekPlays = stats.weekTotal,
            monthPlays = stats.monthTotal,
            artistPlayCounts = stats.artistPlayCounts,
            weeklyGoal = weeklyGoal,
            monthlyGoal = monthlyGoal,
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (dailyGoal > 0) {
            item {
                DailyGoalCard(
                    strings = strings,
                    todayPlays = stats.weekDays.lastOrNull()?.second ?: 0,
                    goal = dailyGoal
                )
            }
        }
        item {
            GoalsAndBadgesCard(strings = strings, report = report)
        }
        if (report.artistMasteries.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.get("artist_mastery"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(report.artistMasteries, key = { "mastery_${it.artist}" }) { badge ->
                            val (tierColor, tierKey) = when (badge.tier) {
                                MasteryTier.BRONZE -> Color(0xFFCD7F32) to "tier_bronze"
                                MasteryTier.SILVER -> Color(0xFFC0C0C0) to "tier_silver"
                                MasteryTier.GOLD -> Color(0xFFFFD700) to "tier_gold"
                                MasteryTier.PLATINUM -> Color(0xFF7DD3FC) to "tier_platinum"
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = tierColor.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, null, tint = tierColor, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = badge.artist,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${strings.get(tierKey)} · ${badge.plays} ${strings.get("stats_plays_word")}",
                                            fontSize = 10.5.sp,
                                            color = tierColor,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (stats.totalPlays == 0) {
            item { EmptyStatsCard(strings) }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val top = stats.topSongs.firstOrNull()
                    if (top != null) {
                        Surface(
                            modifier = Modifier.weight(1.4f),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArtImage(
                                    top.song,
                                    Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        strings.get("stats_number_one"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        top.song.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${top.plays} ${strings.get("stats_plays_word")}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    stats.currentStreak.toString(),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                strings.get("stats_streak_word"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Son 7 gün çubuk grafiği.
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                strings.get("stats_last_7_days"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${stats.weekTotal} ${strings.get("stats_plays_word")}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        val maxCount = stats.weekDays.maxOfOrNull { it.second } ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            stats.weekDays.forEach { (date, count) ->
                                val highlighted = date == stats.busiestDay && count > 0
                                val ratio = if (maxCount > 0) count.toFloat() / maxCount else 0f
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        count.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                                        color = if (highlighted) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier.height(96.dp).fillMaxWidth(),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.62f)
                                                .height(
                                                    if (count <= 0) 3.dp
                                                    else (96f * ratio).coerceAtLeast(8f).dp
                                                )
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (highlighted) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                )
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        weekdayShort(date, locale),
                                        fontSize = 10.sp,
                                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                                        color = if (highlighted) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                        stats.busiestDay?.let { day ->
                            Spacer(Modifier.height(12.dp))
                            Text(
                                strings.get("stats_busiest_day").replace("%s", weekdayShort(day, locale)),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }

            if (stats.rediscover.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    strings.get("stats_rediscover"),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    strings.get("stats_rediscover_desc"),
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.End,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    modifier = Modifier.widthIn(max = 150.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            val list = stats.rediscover.map { it.song }
                            stats.rediscover.forEach { stat ->
                                SongStatRow(
                                    strings = strings,
                                    stat = stat,
                                    locale = locale,
                                    onClick = { onPlaySong(stat.song, list) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Günlük hedef kartı: bugünkü çalma sayısı ve hedefe kalan miktar. */
@Composable
private fun DailyGoalCard(
    strings: Strings,
    todayPlays: Int,
    goal: Int
) {
    val reached = todayPlays >= goal
    val ratio = (todayPlays.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    strings.get("daily_goal"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "$todayPlays / $goal",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (reached) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (reached) strings.get("daily_goal_done")
                else strings.get("daily_goal_remaining").replace("%s", (goal - todayPlays).toString()),
                fontSize = 12.sp,
                fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                color = if (reached) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            )
        }
    }
}

/** En çok sekmesi: en çok dinlenen şarkılar, düğmeler, ısı haritası, kutular, sıfırlama. */
@Composable
private fun StatsTopTab(
    strings: Strings,
    stats: ListeningStats,
    locale: Locale,
    onPlaySong: (AudioFile, List<AudioFile>) -> Unit,
    onPlayPlaylist: (List<AudioFile>) -> Unit,
    onAddToQueue: (List<AudioFile>) -> Unit,
    onReset: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (stats.topSongs.isEmpty()) {
            item { EmptyStatsCard(strings) }
        } else {
            val top = stats.topSongs.take(10)
            val topList = top.map { it.song }
            items(top, key = { it.song.id }) { stat ->
                SongStatRow(
                    strings = strings,
                    stat = stat,
                    locale = locale,
                    onClick = { onPlaySong(stat.song, topList) }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onPlayPlaylist(topList) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.get("play_all"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { onAddToQueue(topList) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.get("stats_add_queue"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            item { HeatmapCard(strings, stats, locale) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(
                        value = "${stats.longestStreak} ${strings.get("stats_days_unit")}",
                        label = strings.get("stats_longest_streak"),
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        value = stats.activeDays.toString(),
                        label = strings.get("stats_active_days"),
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        value = stats.bestDayPlays.toString(),
                        label = strings.get("stats_best_day"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onReset)
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = Color(0xFFE5484D),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        strings.get("stats_reset"),
                        color = Color(0xFFE5484D),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

/** Son sekmesi: dinleme geçmişi sırasıyla son çalınan şarkılar. */
@Composable
private fun StatsRecentTab(
    strings: Strings,
    stats: ListeningStats,
    locale: Locale,
    onPlaySong: (AudioFile, List<AudioFile>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (stats.recent.isEmpty()) {
            item { EmptyStatsCard(strings) }
        } else {
            val list = stats.recent.map { it.song }
            items(stats.recent, key = { it.song.id }) { stat ->
                SongStatRow(
                    strings = strings,
                    stat = stat,
                    locale = locale,
                    onClick = { onPlaySong(stat.song, list) }
                )
            }
        }
    }
}

/** Şarkı satırı: kapak, ad, sanatçı ve çalma sayısı, sağda son çalınma tarihi. */
@Composable
private fun SongStatRow(
    strings: Strings,
    stat: SongStat,
    locale: Locale,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtImage(stat.song, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stat.song.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${stat.song.artist} · ${stat.plays} ${strings.get("stats_plays_word")}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (stat.lastPlayedMs > 0L) {
            Spacer(Modifier.width(8.dp))
            Text(
                formatDay(stat.lastPlayedMs, locale),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

/** Son 12 ay ısı haritası kartı. */
@Composable
private fun HeatmapCard(strings: Strings, stats: ListeningStats, locale: Locale) {
    val maxCount = stats.weeks.flatten().filterNotNull().maxOfOrNull { it.second } ?: 0
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.get("stats_last_12_months"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                // Renk ölçeği: Az → Çok.
                Text(
                    strings.get("stats_less"),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(Modifier.width(6.dp))
                for (level in 1..4) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .size(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f + 0.8f * level / 4f))
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    strings.get("stats_more"),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Spacer(Modifier.height(12.dp))
            // Ay etiketleri: son 12 ay.
            val today = LocalDate.now()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                (11 downTo 0).forEach { back ->
                    val date = today.minusMonths(back.toLong())
                    Text(
                        date.month.getDisplayName(TextStyle.SHORT, locale),
                        fontSize = 9.sp,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                stats.weeks.forEach { week ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        week.forEach { cell ->
                            val count = cell?.second ?: 0
                            val color = when {
                                cell == null -> Color.Transparent
                                count <= 0 -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                else -> {
                                    val level = ((count * 4f / maxCount.coerceAtLeast(1)).toInt() + 1).coerceIn(1, 4)
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f + 0.75f * level / 4f)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(color)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun EmptyStatsCard(strings: Strings) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
            Text(
                strings.get("stats_empty"),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Toplam süreyi "33sa 57dk" biçiminde yazar. */
internal fun formatDuration(totalSeconds: Long, strings: Strings): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return "${hours}${strings.get("stats_hours_short")} ${minutes}${strings.get("stats_minutes_short")}"
}

private fun weekdayShort(date: LocalDate, locale: Locale): String {
    val name = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
    return name.replaceFirstChar { it.uppercase(locale) }
}

private fun formatDay(millis: Long, locale: Locale): String {
    val date = java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    return date.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
}

/** Özeti paylaşım metni olarak dışa aktarır. */
private fun shareStats(ctx: Context, strings: Strings, stats: ListeningStats) {
    val topSong = stats.topSongs.firstOrNull()
    val totalMinutes = stats.totalSeconds / 60
    val shareText = buildString {
        append(strings.get("wrapped_title")).append("\n\n")
        append("⏱️ ").append(strings.get("total_listen")).append(": ")
        append(totalMinutes).append(' ').append(strings.get("minutes")).append('\n')
        append("▶️ ").append(stats.totalPlays).append(' ').append(strings.get("stats_plays_word"))
            .append(" · ").append(stats.distinctSongs).append(' ')
            .append(strings.get("stats_distinct_word")).append('\n')
        append("🏆 ").append(strings.get("most_played_song")).append(": ")
        append('"').append(topSong?.song?.title ?: "N/A").append("\" - ")
        append(topSong?.song?.artist ?: "N/A").append('\n')
        append("🔥 ").append(stats.currentStreak).append(' ')
            .append(strings.get("stats_streak_word")).append("\n\n")
        append(strings.get("app_name"))
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, strings.get("wrapped_title"))
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    ctx.startActivity(Intent.createChooser(intent, strings.get("share_summary")))
}

/** Son dinlenen şarkılar. */
@Composable
fun HistoryDialog(
    strings: Strings,
    prefs: SharedPreferences,
    allAudioList: List<AudioFile>,
    onSongClick: (AudioFile, List<AudioFile>) -> Unit,
    onDismiss: () -> Unit
) {
    val historyRaw = prefs.getString("stats_history", "") ?: ""
    val historyIds = historyRaw.split(",").filter { it.isNotBlank() }
    val historySongs = historyIds.mapNotNull { idStr -> allAudioList.find { it.id.toString() == idStr } }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        confirmButton = {
            if (historySongs.isNotEmpty()) {
                TextButton(onClick = {
                    prefs.edit { remove("stats_history") }
                    onDismiss()
                }) {
                    Text(strings.get("clear_history"), color = Color.Red)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismiss() }) {
                Text(strings.get("cancel"))
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text(strings.get("listening_history"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            if (historySongs.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text(strings.get("no_history"), color = Color.Gray)
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 350.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(historySongs, key = { it.id }) { song ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSongClick(song, historySongs)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(0.3f)
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                AlbumArtImage(song, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                                    Text(song.artist, fontSize = 11.sp, color = Color.Gray, maxLines = 1)
                                }
                                Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    )
}

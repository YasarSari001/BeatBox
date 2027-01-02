package com.blackstack.beatbox.ui.dialogs

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.library.ListeningStats
import com.blackstack.beatbox.ui.lyrics.ShareCardFormat
import com.blackstack.beatbox.ui.lyrics.ShareCardSpec
import com.blackstack.beatbox.ui.lyrics.ShareCardTemplate
import com.blackstack.beatbox.ui.lyrics.isInstagramInstalled
import com.blackstack.beatbox.ui.lyrics.loadCardArtwork
import com.blackstack.beatbox.ui.lyrics.renderShareCard
import com.blackstack.beatbox.ui.lyrics.saveCardToGallery
import com.blackstack.beatbox.ui.lyrics.shareCardImage
import com.blackstack.beatbox.ui.lyrics.shareCardToInstagramStory
import com.blackstack.beatbox.ui.theme.AuroraBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dinleme özeti ("Wrapped") paylaşım kartı.
 *
 * Var olan [renderShareCard] çizicisini yeniden kullanarak Tüm zamanlar /
 * Bu hafta özetlerini görsel olarak üretir; paylaşma, Instagram story,
 * galeriye kaydetme ve düz metin paylaşımı sunar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrappedShareCardSheet(
    stats: ListeningStats,
    strings: Strings,
    onShareText: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    var weekly by remember { mutableStateOf(false) }
    var template by remember { mutableStateOf(ShareCardTemplate.AURORA) }
    var format by remember { mutableStateOf(ShareCardFormat.FEED) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val topSong = stats.topSongs.firstOrNull()
    var artwork by remember(topSong?.song?.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(topSong?.song?.id) {
        artwork = topSong?.let { loadCardArtwork(context, it.song) }
    }

    val title = if (weekly) {
        "${strings.get("wrapped_title")} · ${strings.get("wrapped_period_week")}"
    } else {
        strings.get("wrapped_title")
    }
    val subtitle = if (weekly) {
        "${stats.weekTotal} ${strings.get("stats_plays_word")}"
    } else {
        "${formatDuration(stats.totalSeconds, strings)} · ${stats.totalPlays} ${strings.get("stats_plays_word")}"
    }
    val lines = remember(stats, weekly, strings) {
        val achievements = com.blackstack.beatbox.library.ListeningAchievements.evaluate(
            totalSeconds = stats.totalSeconds,
            totalPlays = stats.totalPlays,
            distinctSongs = stats.distinctSongs,
            currentStreak = stats.currentStreak,
            longestStreak = stats.longestStreak,
            weekPlays = stats.weekTotal,
            monthPlays = stats.monthTotal,
            artistPlayCounts = stats.artistPlayCounts,
        )
        val unlockedCount = achievements.badges.count { it.unlocked }
        val topMastery = achievements.artistMasteries.firstOrNull()
        buildList {
            if (weekly) {
                add("📅 ${stats.weekTotal} ${strings.get("stats_plays_word")}")
                if (stats.activeDays > 0) add("🔥 ${stats.currentStreak} ${strings.get("stats_streak_word")}")
                topSong?.let { add("🏆 ${it.song.title} — ${it.song.artist}") }
            } else {
                topSong?.let { add("🏆 ${it.song.title} — ${it.song.artist}") }
                add("🎵 ${stats.distinctSongs} ${strings.get("stats_distinct_word")}")
                if (stats.currentStreak > 0) add("🔥 ${stats.currentStreak} ${strings.get("stats_streak_word")}")
            }
            if (unlockedCount > 0 || topMastery != null) {
                val masteryLabel = topMastery?.artist ?: strings.get("app_name")
                add("🎖️ ${strings.get("wrapped_story_badges").format(unlockedCount, masteryLabel)}")
            }
        }
    }

    val spec = ShareCardSpec(
        title = title,
        artist = subtitle,
        lines = lines,
        template = template,
        format = format,
        accent = accent.toArgb(),
        artwork = artwork,
        footer = strings.get("app_name"),
    )

    val card by produceState<Bitmap?>(initialValue = null, spec) {
        value = withContext(Dispatchers.Default) { renderShareCard(spec) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AuroraBlack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.get("wrapped_share_card"),
                color = ComposeColor.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentAlignment = Alignment.Center,
            ) {
                val preview = card
                if (preview == null) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                } else {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = strings.get("wrapped_share_card"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .aspectRatio(spec.format.ratioW.toFloat() / spec.format.ratioH)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                }
            }

            // Dönem: Tüm zamanlar / Bu hafta.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WrappedChip(
                    label = strings.get("wrapped_period_all"),
                    selected = !weekly,
                    accent = accent,
                    onClick = { weekly = false; statusMessage = null },
                    modifier = Modifier.weight(1f),
                )
                WrappedChip(
                    label = strings.get("wrapped_period_week"),
                    selected = weekly,
                    accent = accent,
                    onClick = { weekly = true; statusMessage = null },
                    modifier = Modifier.weight(1f),
                )
            }

            // Biçim: Gönderi 4:5 / Story 9:16.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardFormat.entries.forEach { item ->
                    WrappedChip(
                        label = strings.get(item.labelKey),
                        selected = item == format,
                        accent = accent,
                        onClick = { format = item; statusMessage = null },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardTemplate.entries.forEach { item ->
                    WrappedChip(
                        label = strings.get(item.labelKey),
                        selected = item == template,
                        accent = accent,
                        onClick = { template = item; statusMessage = null },
                    )
                }
            }

            statusMessage?.let { text ->
                Text(
                    text = text,
                    color = if (statusIsError) MaterialTheme.colorScheme.error else accent,
                    fontSize = 13.sp,
                )
            }

            val currentCard = card
            Button(
                onClick = {
                    val bitmap = currentCard ?: return@Button
                    val failure = shareCardImage(
                        context = context,
                        bitmap = bitmap,
                        text = title,
                        chooserTitle = strings.get("share_card_action"),
                    )
                    if (failure != null) {
                        statusIsError = true
                        statusMessage = strings.get("share_card_share_failed")
                    }
                },
                enabled = currentCard != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.get("share_card_action"), fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isInstagramInstalled(context)) {
                    OutlinedButton(
                        onClick = {
                            val bitmap = currentCard ?: return@OutlinedButton
                            if (format == ShareCardFormat.STORY) {
                                shareCardToInstagramStory(context, bitmap, title, strings.get("share_card_action"))
                            } else {
                                scope.launch {
                                    val storyBitmap = withContext(Dispatchers.Default) {
                                        renderShareCard(spec.copy(format = ShareCardFormat.STORY))
                                    }
                                    shareCardToInstagramStory(context, storyBitmap, title, strings.get("share_card_action"))
                                }
                            }
                        },
                        enabled = currentCard != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.get("share_card_instagram"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val bitmap = currentCard ?: return@OutlinedButton
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                saveCardToGallery(context, bitmap, "neuro_wrapped_${System.currentTimeMillis()}")
                            }
                            statusIsError = !ok
                            statusMessage = strings.get(if (ok) "share_card_saved" else "share_card_save_failed")
                        }
                    },
                    enabled = currentCard != null,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("share_card_save"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            TextButton(
                onClick = onShareText,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(strings.get("lyrics_share_text"), color = ComposeColor.White.copy(alpha = 0.78f))
            }
        }
    }
}

@Composable
private fun WrappedChip(
    label: String,
    selected: Boolean,
    accent: ComposeColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else ComposeColor.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, if (selected) accent else ComposeColor.White.copy(alpha = 0.14f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = if (selected) accent else ComposeColor.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

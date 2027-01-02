package com.blackstack.beatbox.ui.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.lyrics.LyricsCandidateItem
import com.blackstack.beatbox.lyrics.LyricsViewModel
import java.util.Locale

/** Çevrim içi söz sürümlerini sağlayıcı, hassasiyet (kelime/satır/düz) ve süre farkıyla listeler. */
@Composable
fun LyricsCandidatesDialog(
    audio: AudioFile,
    viewModel: LyricsViewModel,
    strings: Strings,
    onSelect: (LyricsCandidateItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var loading by remember(audio.id) { mutableStateOf(true) }
    var items by remember(audio.id) { mutableStateOf<List<LyricsCandidateItem>>(emptyList()) }
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(audio.id) {
        loading = true
        items = viewModel.loadCandidates(audio)
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(26.dp),
        title = { Text(strings.get("lyrics_pick_version"), fontWeight = FontWeight.Bold) },
        text = {
            when {
                loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
                items.isEmpty() -> Text(strings.get("lyrics_not_found"), fontSize = 13.sp)
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items, key = { it.id }) { candidate ->
                        val deltaSec = if (audio.duration > 0L && candidate.durationSeconds > 0.0) {
                            candidate.durationSeconds - (audio.duration / 1000.0)
                        } else null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(scheme.surfaceContainer)
                                .clickable { onSelect(candidate) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = candidate.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = listOfNotNull(
                                        candidate.artist.takeIf { it.isNotBlank() },
                                        candidate.album,
                                    ).joinToString(" · "),
                                    fontSize = 11.sp,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (candidate.source.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = scheme.primary.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = candidate.source,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val badgeText = when {
                                    candidate.wordSynced -> strings.get("lyrics_badge_word_synced")
                                    candidate.synced -> strings.get("lyrics_badge_synced")
                                    else -> strings.get("lyrics_badge_plain")
                                }
                                val badgeColor = when {
                                    candidate.wordSynced -> scheme.tertiary
                                    candidate.synced -> scheme.primary
                                    else -> scheme.onSurfaceVariant
                                }
                                Text(
                                    text = badgeText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                )
                                if (deltaSec != null) {
                                    Text(
                                        text = String.format(Locale.US, "%+.1fs", deltaSec),
                                        fontSize = 10.sp,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.get("close"))
            }
        },
    )
}

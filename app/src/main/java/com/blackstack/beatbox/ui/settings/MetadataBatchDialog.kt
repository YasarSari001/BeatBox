package com.blackstack.beatbox.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.metadata.SongMetadataRepository
import kotlinx.coroutines.launch

/**
 * Eksik sanatçı / albüm / kapak bilgilerini topluca tarar, eski → yeni farkını
 * güven puanıyla gösterir ve yalnızca kullanıcının seçtiklerini uygular.
 */
@Composable
fun MetadataBatchDialog(
    context: Context,
    songs: List<AudioFile>,
    strings: Strings,
    onApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(true) }
    var applying by remember { mutableStateOf(false) }
    var doneCount by remember { mutableIntStateOf(0) }
    var totalCount by remember { mutableIntStateOf(0) }
    var proposals by remember { mutableStateOf<List<SongMetadataRepository.MetadataProposal>>(emptyList()) }
    val selected = remember { mutableStateMapOf<Long, Boolean>() }

    LaunchedEffect(songs) {
        scanning = true
        val targets = SongMetadataRepository.findMissingTargets(songs)
        totalCount = targets.size.coerceAtMost(100)
        val found = SongMetadataRepository.scanCandidates(
            context = context,
            songs = songs,
            maxItems = 100,
            onProgress = { done, total ->
                doneCount = done
                totalCount = total
            },
        )
        proposals = found
        found.forEach { selected[it.audio.id] = it.confidencePercent >= 80 }
        scanning = false
    }

    val selectedCount = proposals.count { selected[it.audio.id] == true }

    AlertDialog(
        onDismissRequest = { if (!applying) onDismiss() },
        title = { Text(strings.get("metadata_bulk_title"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    scanning -> {
                        Text(
                            text = strings.get("metadata_bulk_scanning")
                                .replace("%1\$d", doneCount.toString())
                                .replace("%2\$d", totalCount.coerceAtLeast(1).toString()),
                            fontSize = 13.sp,
                        )
                        LinearProgressIndicator(
                            progress = {
                                if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    proposals.isEmpty() -> {
                        Text(strings.get("metadata_bulk_empty"), fontSize = 13.sp)
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(proposals, key = { it.audio.id }) { item ->
                                val checked = selected[item.audio.id] == true
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !applying) {
                                            selected[item.audio.id] = !checked
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { selected[item.audio.id] = it },
                                        enabled = !applying,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.audio.title} (${item.confidencePercent}%)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val details = buildList {
                                            if (item.fillsTitle) {
                                                add("${item.audio.title} → ${item.candidate.title}")
                                            }
                                            if (item.fillsArtist) {
                                                add("${item.audio.artist} → ${item.candidate.artist}")
                                            }
                                            if (item.fillsAlbum) {
                                                add("${item.audio.albumName.orEmpty()} → ${item.candidate.album.orEmpty()}")
                                            }
                                            item.candidate.year?.let { add(it) }
                                            item.candidate.genre?.let { add(it) }
                                            if (item.fillsArtwork) add(strings.get("metadata_bulk_cover"))
                                        }.joinToString(" · ")
                                        Text(
                                            text = details,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (applying) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            if (!scanning && proposals.isNotEmpty()) {
                TextButton(
                    enabled = selectedCount > 0 && !applying,
                    onClick = {
                        applying = true
                        scope.launch {
                            val chosen = proposals.filter { selected[it.audio.id] == true }
                            chosen.forEach { SongMetadataRepository.applyProposal(context, it) }
                            Toast.makeText(
                                context,
                                strings.get("metadata_bulk_applied").replace("%s", chosen.size.toString()),
                                Toast.LENGTH_SHORT,
                            ).show()
                            onApplied()
                            onDismiss()
                        }
                    },
                ) {
                    Text(strings.get("metadata_bulk_apply").replace("%s", selectedCount.toString()))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !applying, onClick = onDismiss) {
                Text(strings.get("close"))
            }
        },
    )
}

package com.blackstack.beatbox.ui.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.lyrics.LrcSerializer
import com.blackstack.beatbox.lyrics.SyncedLyricsLine

/**
 * Canlı "Vur / Eşitle" (Tap-to-Sync) penceresi.
 *
 * Şarkı çalarken kullanıcı her satır başladığında tek tuşla zaman damgası
 * basar. Tüm satırlar tamamlandığında (veya erken kaydedildiğinde) senkron
 * sözler cihaza kaydedilir.
 */
@Composable
fun TapToSyncDialog(
    initialLines: List<SyncedLyricsLine>,
    positionProvider: () -> Long,
    strings: Strings,
    onSave: (List<SyncedLyricsLine>) -> Unit,
    onDismiss: () -> Unit,
) {
    val rawTexts = remember(initialLines) {
        initialLines.map { it.text }.filter { it.isNotBlank() }
    }
    val stamped = remember(rawTexts) { mutableStateListOf<SyncedLyricsLine>() }
    var index by remember(rawTexts) { mutableIntStateOf(0) }
    val done = index >= rawTexts.size
    val currentText = rawTexts.getOrNull(index)
    val nextText = rawTexts.getOrNull(index + 1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.get("lyrics_tap_sync"),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${index.coerceAtMost(rawTexts.size)} / ${rawTexts.size}  ·  ${LrcSerializer.formatTimestamp(positionProvider())}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = currentText ?: strings.get("lyrics_tap_sync_done"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!nextText.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = nextText,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = index > 0,
                        onClick = {
                            if (index > 0 && stamped.isNotEmpty()) {
                                stamped.removeAt(stamped.lastIndex)
                                index--
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.get("lyrics_tap_sync_undo"), maxLines = 1)
                    }
                    Button(
                        enabled = !done,
                        onClick = {
                            val text = currentText ?: return@Button
                            val ts = positionProvider().coerceAtLeast(0L)
                            stamped.add(SyncedLyricsLine(ts, text))
                            index++
                        },
                        modifier = Modifier.weight(1.4f),
                    ) {
                        Text(strings.get("lyrics_tap_sync_mark"), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                if (stamped.isNotEmpty()) {
                    val last = stamped.last()
                    Text(
                        text = "[${LrcSerializer.formatTimestamp(last.timestampMs)}] ${last.text}",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = stamped.isNotEmpty(),
                onClick = {
                    onSave(stamped.toList())
                    onDismiss()
                },
            ) {
                Text(strings.get("save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.get("cancel"))
            }
        },
    )
}

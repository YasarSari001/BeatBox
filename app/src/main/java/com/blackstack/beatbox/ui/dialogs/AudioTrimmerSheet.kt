package com.blackstack.beatbox.ui.dialogs

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.audio.TrimSelection
import com.blackstack.beatbox.playback.AudioTrimmer
import com.blackstack.beatbox.playback.WaveformExtractor
import com.blackstack.beatbox.ui.components.formatTime
import kotlinx.coroutines.launch

/** Waveform audio trimmer & ringtone cutter modal bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioTrimmerSheet(
    audio: AudioFile,
    strings: Strings,
    onPreviewFrom: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val durationMs = audio.duration.coerceAtLeast(1_000L)
    val defaultEnd = minOf(durationMs, 30_000L)
    var range by remember(audio.id) { mutableStateOf(0f..defaultEnd.toFloat()) }
    var waveform by remember(audio.id) { mutableStateOf<FloatArray?>(null) }
    var exporting by remember { mutableStateOf(false) }

    LaunchedEffect(audio.id, audio.uri) {
        waveform = WaveformExtractor.load(context, audio.id, audio.uri, durationMs)
    }

    val selection = remember(range, durationMs) {
        TrimSelection(range.start.toLong(), range.endInclusive.toLong(), durationMs).clamped()
    }
    val primary = MaterialTheme.colorScheme.primary
    val dimBar = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)

    fun export(asRingtone: Boolean) {
        if (exporting) return
        exporting = true
        scope.launch {
            val result = AudioTrimmer.exportTrimmedWav(
                context = context,
                sourceUri = audio.uri,
                outputTitle = audio.title,
                selection = selection,
                asRingtone = asRingtone,
            )
            exporting = false
            result.fold(
                onSuccess = { uri ->
                    if (asRingtone) {
                        val applied = AudioTrimmer.applyAsDefaultRingtone(context, uri)
                        if (applied) {
                            Toast.makeText(context, strings.get("trim_ringtone_set"), Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, strings.get("trim_ringtone_saved_only"), Toast.LENGTH_LONG).show()
                            runCatching {
                                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        }
                    } else {
                        Toast.makeText(context, strings.get("trim_saved"), Toast.LENGTH_SHORT).show()
                    }
                    onDismiss()
                },
                onFailure = {
                    Toast.makeText(context, strings.get("trim_failed"), Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ContentCut, null, tint = primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(strings.get("audio_trimmer"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = audio.title,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            // Waveform visual with highlighted trim window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val bars = waveform ?: FloatArray(48) { idx ->
                        0.3f + 0.55f * kotlin.math.abs(kotlin.math.sin(idx * 0.42f))
                    }
                    val count = bars.size
                    val slotW = size.width / count
                    val barW = (slotW * 0.62f).coerceAtLeast(2f)
                    val startFrac = selection.startFraction
                    val endFrac = selection.endFraction
                    for (i in 0 until count) {
                        val frac = i.toFloat() / count.coerceAtLeast(1)
                        val active = frac in startFrac..endFrac
                        val h = (bars[i].coerceIn(0.12f, 1f) * size.height)
                        val x = i * slotW + (slotW - barW) / 2f
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            color = if (active) primary else dimBar,
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f),
                        )
                    }
                }
            }

            RangeSlider(
                value = range,
                onValueChange = { next ->
                    if (next.endInclusive - next.start >= TrimSelection.MIN_CLIP_MS) {
                        range = next
                    }
                },
                valueRange = 0f..durationMs.toFloat(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatTime(selection.startMs), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = strings.get("trim_clip_length").format(formatTime(selection.clipDurationMs)),
                    fontSize = 12.sp,
                    color = primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(formatTime(selection.endMs), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            if (exporting) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onPreviewFrom(selection.startMs) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.get("trim_preview"), fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { export(asRingtone = false) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.get("trim_save_clip"), fontSize = 12.sp, maxLines = 1)
                    }
                }
                Button(
                    onClick = { export(asRingtone = true) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("trim_save_ringtone"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

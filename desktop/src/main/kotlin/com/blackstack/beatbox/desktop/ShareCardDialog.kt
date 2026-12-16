package com.blackstack.beatbox.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.desktop.lyrics.SyncedLyrics
import com.blackstack.beatbox.desktop.lyrics.SyncedLyricsLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.image.BufferedImage

/** Önizleme yarım çözünürlükte çizilir; kaydetme/kopyalama tam çözünürlüktedir. */
private const val CARD_PREVIEW_WIDTH = 540

/** Kartta seçilebilecek en fazla söz satırı (APK ile aynı). */
private const val CARD_MAX_LINES = 4

/**
 * Paylaşım kartında gösterilebilecek zamanlı söz satırları.
 *
 * Boş ya da yalnızca noktalama içeren satırlar atlanır; satırlar zamana göre
 * sıralanır. Senkronsuz sözlerde tüm satırların zamanı sıfırdır.
 */
fun cardUsableLines(lines: List<SyncedLyricsLine>): List<ShareCardLine> =
    lines.sortedBy { it.timestampMs }
        .map { ShareCardLine(text = it.text.trim(), startMs = it.timestampMs.coerceAtLeast(0L)) }
        .filter { line -> line.text.any { ch -> ch.isLetterOrDigit() } }

/**
 * Kart açıldığında seçili gelecek satır: çalma konumundaki satır, henüz hiçbir
 * satır başlamadıysa ilk satır. Senkronsuz sözlerde (tüm zamanlar aynı) ilk
 * satır seçilir.
 */
fun initialCardLineIndex(lines: List<ShareCardLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    val firstStart = lines.first().startMs
    if (lines.all { it.startMs == firstStart }) return 0
    val index = lines.indexOfLast { it.startMs <= positionMs }
    return if (index >= 0) index else 0
}

private data class CardNotice(val text: String, val error: Boolean)

/**
 * Söz kartı ve söz videosu penceresi (APK'daki `LyricsShareCardSheet`'in
 * masaüstü karşılığı).
 *
 * Soldaki önizleme, kaydedilen PNG ve panoya kopyalanan görüntü aynı
 * [renderShareCard] çizicisinden gelir. Video [createCardVideo] ile üretilir;
 * kaydedilen dosyalar `~/Pictures/BeatBox` ve `~/Videos/BeatBox` altına yazılır.
 */
@Composable
fun ShareCardDialog(
    strings: Strings,
    track: Track,
    lyrics: SyncedLyrics,
    positionMs: Long,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val themeAccent = MaterialTheme.colorScheme.primary
    val usableLines = remember(lyrics) { cardUsableLines(lyrics.lines) }

    var template by remember { mutableStateOf(ShareCardTemplate.AURORA) }
    var format by remember { mutableStateOf(ShareCardFormat.FEED) }
    var font by remember { mutableStateOf(ShareCardFont.SANS) }
    var align by remember { mutableStateOf(ShareCardAlign.CENTER) }
    var accentOverride by remember { mutableStateOf<Int?>(null) }
    var photo by remember { mutableStateOf<BufferedImage?>(null) }
    var artwork by remember(track.file) { mutableStateOf<BufferedImage?>(null) }
    var selected by remember(track.file, usableLines) {
        val start = initialCardLineIndex(usableLines, positionMs)
        mutableStateOf(if (start >= 0) setOf(start) else emptySet())
    }
    var videoLength by remember { mutableStateOf(CardVideoLength.MEDIUM) }
    var quality by remember { mutableStateOf(CardVideoQuality.HD) }
    var smartCrop by remember { mutableStateOf(false) }
    var notice by remember(track.file) { mutableStateOf<CardNotice?>(null) }
    var photoError by remember(track.file) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var videoState by remember(track.file) { mutableStateOf<CardVideoState>(CardVideoState.Idle) }

    val accentArgb = accentOverride ?: themeAccent.toArgb()
    val accent = Color(accentArgb)
    val title = track.title.ifBlank { track.file.nameWithoutExtension }
    val artist = track.artist.takeIf { it.isNotBlank() && it != "<unknown>" }
        ?: strings.get("unknown_artist")
    val videoWorking = videoState is CardVideoState.Working

    // Kapak gömülü etikette yoksa (izin varsa) internetten indirilir.
    LaunchedEffect(track.file) {
        artwork = withContext(Dispatchers.IO) { AlbumArt.coverImage(track) }
    }

    val selectedLines = selected.sorted().mapNotNull { usableLines.getOrNull(it) }
    val spec = ShareCardSpec(
        title = title,
        artist = artist,
        lines = selectedLines.map { it.text }.ifEmpty { listOf(title) },
        template = template,
        format = format,
        accent = accentArgb,
        artwork = artwork,
        footer = strings.get("app_name"),
        font = font,
        align = align,
        photo = photo,
    )

    // Önizleme: kaydedilecek kartın aynısı, arka planda çizilir.
    val preview by produceState<ImageBitmap?>(initialValue = null, spec) {
        value = withContext(Dispatchers.Default) {
            runCatching { renderShareCard(spec, CARD_PREVIEW_WIDTH).toComposeImageBitmap() }.getOrNull()
        }
    }

    val startVideo: () -> Unit = {
        if (videoState !is CardVideoState.Working) {
            notice = null
            val earliest = selectedLines.minOfOrNull { it.startMs } ?: 0L
            // Akıllı kırpma: en uzun seçili satır en iyi söz kabul edilir.
            val startMs = if (smartCrop) {
                selectedLines.maxByOrNull { it.text.length }?.startMs ?: earliest
            } else {
                earliest
            }
            val videoSpec = spec.copy(format = ShareCardFormat.STORY)
            val timedLines = usableLines
            val seconds = videoLength.seconds
            val videoWidth = quality.width
            val videoHeight = quality.height
            videoState = CardVideoState.Working(0f)
            var lastReported = -1f
            scope.launch {
                val result = withContext(Dispatchers.Default) {
                    createCardVideo(
                        track = track,
                        spec = videoSpec,
                        lines = timedLines,
                        startMs = startMs,
                        seconds = seconds,
                        width = videoWidth,
                        height = videoHeight,
                        outputDir = ShareCardIO.defaultVideoDir(),
                        onProgress = { value ->
                            // İlerleme ana iş parçacığına aktarılır; geç gelen
                            // yüzde "hazır" durumunu ezmez.
                            if (value - lastReported >= 0.01f || value >= 1f) {
                                lastReported = value
                                scope.launch {
                                    if (videoState is CardVideoState.Working) {
                                        videoState = CardVideoState.Working(value)
                                    }
                                }
                            }
                        },
                    )
                }
                videoState = result.fold(
                    onSuccess = { file ->
                        val readyText = strings.dt("share_card_video_ready")
                            .replace("%s", file.name)
                        notice = CardNotice(readyText, error = false)
                        DesktopNotifications.showNotification(
                            strings.get("app_name"),
                            readyText,
                        )
                        CardVideoState.Ready(file)
                    },
                    onFailure = { error -> CardVideoState.Failed(error.message) },
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy && !videoWorking) onDismiss() },
        title = {
            Column {
                Text(
                    text = strings.dt("share_card_title"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "$title — $artist",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .width(540.dp)
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Önizleme: yalnızca kartın kendisi görünür.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val shown = preview
                    if (shown == null) {
                        CircularProgressIndicator(
                            color = accent,
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Image(
                            bitmap = shown,
                            contentDescription = strings.dt("share_card_title"),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(format.ratioW.toFloat() / format.ratioH)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }
                }

                // Biçim: gönderi (4:5) ya da hikâye (9:16).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShareCardFormat.values().forEach { item ->
                        CardChip(
                            label = strings.dt(item.labelKey),
                            selected = item == format,
                            accent = accent,
                            onClick = { format = item },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                CardSectionLabel(strings.dt("share_card_template"))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShareCardTemplate.values().forEach { item ->
                        CardChip(
                            label = strings.dt(item.labelKey),
                            selected = item == template,
                            accent = accent,
                            onClick = { template = item },
                        )
                    }
                }

                CardSectionLabel(strings.dt("card_font_title"))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShareCardFont.values().forEach { item ->
                        CardFontChip(
                            label = strings.dt(item.labelKey),
                            family = item.sampleFamily(),
                            selected = item == font,
                            accent = accent,
                            onClick = { font = item },
                        )
                    }
                }

                // Görünüm: vurgu rengi, hiza ve arka plan fotoğrafı.
                CardSectionLabel(strings.dt("card_style_title"))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val accentChoices = listOf(
                        themeAccent.toArgb(),
                        0xFF22D3EE.toInt(),
                        0xFFA855F7.toInt(),
                        0xFFF472B6.toInt(),
                        0xFF4ADE80.toInt(),
                        0xFFFBBF24.toInt(),
                    )
                    accentChoices.forEach { argb ->
                        val selectedColor = accentArgb == argb
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selectedColor) 3.dp else 1.dp,
                                    color = if (selectedColor) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                    },
                                    shape = CircleShape,
                                )
                                .clickable { accentOverride = argb },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShareCardAlign.values().forEach { item ->
                        CardChip(
                            label = strings.dt(item.labelKey),
                            selected = align == item,
                            accent = accent,
                            onClick = { align = item },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    CardChip(
                        label = strings.dt("card_style_photo"),
                        selected = photo != null,
                        accent = accent,
                        onClick = {
                            photoError = null
                            // Yerel dosya seçici penceresi; seçim yoksa null.
                            val file = ShareCardIO.chooseImageFile()
                            if (file != null) {
                                scope.launch {
                                    val loaded = withContext(Dispatchers.IO) {
                                        ShareCardIO.loadImage(file)
                                    }
                                    if (loaded != null) {
                                        photo = loaded
                                    } else {
                                        photoError = strings.dt("share_card_photo_failed")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1.5f),
                    )
                }
                if (photo != null) {
                    OutlinedButton(
                        onClick = { photo = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.dt("card_style_photo_clear"), fontSize = 12.sp)
                    }
                }
                photoError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                    )
                }

                // Söz satırı seçimi: en fazla dört satır.
                CardSectionLabel(
                    strings.dt("share_card_select_lines").replace("%d", "$CARD_MAX_LINES"),
                )
                if (usableLines.isEmpty()) {
                    Text(
                        text = strings.dt("share_card_no_lyrics"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                    ) {
                        itemsIndexed(usableLines) { index, line ->
                            val isSelected = index in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selected = if (isSelected) {
                                            selected - index
                                        } else {
                                            // Beşinci seçimde en eski seçim düşer.
                                            val ordered = selected.toList() + index
                                            val trimmed = if (ordered.size > CARD_MAX_LINES) {
                                                ordered.drop(ordered.size - CARD_MAX_LINES)
                                            } else {
                                                ordered
                                            }
                                            trimmed.toSet()
                                        }
                                    }
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.16f)
                                        else Color.Transparent,
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = line.text,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Panoya kopyalama ve PNG kaydetme.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            if (busy) return@Button
                            busy = true
                            notice = null
                            scope.launch {
                                val result = runCatching {
                                    val image = withContext(Dispatchers.Default) {
                                        renderShareCard(spec)
                                    }
                                    withContext(Dispatchers.IO) {
                                        ShareCardIO.copyImageToClipboard(image)
                                    }
                                }
                                busy = false
                                if (result.getOrDefault(false)) {
                                    val copied = strings.dt("share_card_copied")
                                    notice = CardNotice(copied, error = false)
                                    DesktopNotifications.showNotification(
                                        strings.get("app_name"),
                                        copied,
                                    )
                                } else {
                                    notice = CardNotice(
                                        strings.dt("share_card_share_failed"),
                                        error = true,
                                    )
                                }
                            }
                        },
                        enabled = !busy && preview != null,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.dt("share_card_copy"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (busy) return@OutlinedButton
                            busy = true
                            notice = null
                            scope.launch {
                                val result = runCatching {
                                    val image = withContext(Dispatchers.Default) {
                                        renderShareCard(spec)
                                    }
                                    withContext(Dispatchers.IO) {
                                        ShareCardIO.savePng(image).getOrThrow()
                                    }
                                }
                                busy = false
                                result.fold(
                                    onSuccess = { file ->
                                        notice = CardNotice(
                                            strings.dt("share_card_saved_file")
                                                .replace("%s", file.absolutePath),
                                            error = false,
                                        )
                                        DesktopNotifications.showNotification(
                                            strings.get("app_name"),
                                            strings.dt("share_card_saved_file")
                                                .replace("%s", file.name),
                                        )
                                    },
                                    onFailure = {
                                        notice = CardNotice(
                                            strings.dt("share_card_save_failed"),
                                            error = true,
                                        )
                                    },
                                )
                            }
                        },
                        enabled = !busy && preview != null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.dt("share_card_save_png"),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                notice?.let { item ->
                    Text(
                        text = item.text,
                        fontSize = 12.sp,
                        color = if (item.error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }

                // Senkron söz videosu.
                CardSectionLabel(strings.dt("share_card_video_length"))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CardVideoLength.values().forEach { item ->
                        CardChip(
                            label = strings.dt("share_card_seconds")
                                .replace("%d", "${item.seconds}"),
                            selected = item == videoLength,
                            accent = accent,
                            onClick = { if (!videoWorking) videoLength = item },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CardVideoQuality.values().forEach { item ->
                        CardChip(
                            label = strings.dt(item.labelKey),
                            selected = item == quality,
                            accent = accent,
                            onClick = { if (!videoWorking) quality = item },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    CardChip(
                        label = strings.dt(
                            if (smartCrop) "card_smart_crop_on" else "card_smart_crop",
                        ),
                        selected = smartCrop,
                        accent = accent,
                        onClick = { if (!videoWorking) smartCrop = !smartCrop },
                        modifier = Modifier.weight(1.7f),
                    )
                }

                when (val state = videoState) {
                    CardVideoState.Idle -> VideoCreateButton(
                        enabled = preview != null && !busy,
                        label = strings.dt("share_card_video"),
                        onClick = startVideo,
                    )
                    is CardVideoState.Working -> {
                        Text(
                            text = strings.dt("share_card_video_working")
                                .replace("%s", "${(state.progress * 100).toInt()}%"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = accent,
                        )
                    }
                    is CardVideoState.Ready -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (!ShareCardIO.openInExplorer(state.file)) {
                                        notice = CardNotice(
                                            strings.dt("share_card_share_failed"),
                                            error = true,
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.dt("share_card_show_folder"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = startVideo,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Rounded.Movie,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.dt("share_card_video"),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = state.file.absolutePath,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    is CardVideoState.Failed -> {
                        val detail = state.detail?.takeIf { it.isNotBlank() }
                        val failureText = if (detail == null) {
                            strings.dt("share_card_video_failed")
                        } else {
                            "${strings.dt("share_card_video_failed")} ($detail)"
                        }
                        Text(
                            text = failureText,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                        )
                        VideoCreateButton(
                            enabled = preview != null && !busy,
                            label = strings.dt("share_card_video"),
                            onClick = startVideo,
                        )
                    }
                }
                Text(
                    text = strings.dt("share_card_video_hint"),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy && !videoWorking,
            ) {
                Text(strings.get("close"))
            }
        },
    )
}

@Composable
private fun CardSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Seçilebilir küçük etiket düğmesi (şablon, biçim, süre, hiza çipleri). */
@Composable
private fun CardChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            )
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.75f) else Color.Transparent,
                shape = shape,
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Yazı tipi seçim kutusu: "Aa" örneği ve adı. */
@Composable
private fun CardFontChip(
    label: String,
    family: FontFamily,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            )
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.75f) else Color.Transparent,
                shape = shape,
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Aa",
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun VideoCreateButton(enabled: Boolean, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            Icons.Rounded.Movie,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Kart yazı tipinin önizlemedeki karşılığı (Java2D ailelerine yakın). */
private fun ShareCardFont.sampleFamily(): FontFamily = when (this) {
    ShareCardFont.SANS -> FontFamily.SansSerif
    ShareCardFont.SERIF -> FontFamily.Serif
    ShareCardFont.MONO -> FontFamily.Monospace
    ShareCardFont.CONDENSED -> FontFamily.SansSerif
}

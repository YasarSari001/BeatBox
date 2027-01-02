package com.blackstack.beatbox.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import com.blackstack.beatbox.lyrics.LyricsTranslationHelper
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.lyrics.LrcSerializer
import com.blackstack.beatbox.lyrics.LyricsCandidateItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.prefs.Preferences
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.desktop.lyrics.LyricsProvider
import com.blackstack.beatbox.desktop.lyrics.LyricsRequest
import com.blackstack.beatbox.desktop.lyrics.LyricsState
import com.blackstack.beatbox.desktop.lyrics.SyncedLyrics
import com.blackstack.beatbox.desktop.lyrics.SyncedLyricsLine

/**
 * Şarkı sözleri sayfası (APK'daki karaoke ekranının masaüstü karşılığı).
 *
 * - Satırlar oynatma konumuna göre otomatik kaydırılır.
 * - Geçerli satır vurgulanır; kelime zamanları varsa kelimeler sırayla renklenir.
 * - Bir satıra tıklamak o ana atlar.
 * - Gecikme (offset) ±0,5 sn adımlarla ayarlanabilir.
 */
@Composable
fun LyricsPage(
    strings: Strings,
    track: Track?,
    positionSeconds: Double,
    onSeek: (Double) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val prefs = remember { Preferences.userNodeForPackage(LyricsProvider::class.java) }
    val offsetKey = remember(track?.file) {
        track?.file?.absolutePath?.let { path ->
            val sha = MessageDigest.getInstance("SHA-1").digest(path.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }.take(16)
            "lyrics_sync_offset_$sha"
        }
    }
    var refreshToken by remember { mutableStateOf(0) }
    var state by remember(track?.file) {
        mutableStateOf<LyricsState>(if (track == null) LyricsState.Idle else LyricsState.Loading)
    }
    var offsetMs by remember(track?.file) {
        mutableStateOf(offsetKey?.let { prefs.getLong(it, 0L) } ?: 0L)
    }
    fun updateOffset(next: Long) {
        offsetMs = next
        offsetKey?.let {
            if (next == 0L) prefs.remove(it) else prefs.putLong(it, next)
        }
    }
    var shareOpen by remember(track?.file) { mutableStateOf(false) }
    var versionPickerOpen by remember(track?.file) { mutableStateOf(false) }
    var searchOpen by remember(track?.file) { mutableStateOf(false) }
    var searchQuery by remember(track?.file) { mutableStateOf("") }
    var statusNotice by remember(track?.file) { mutableStateOf<String?>(null) }
    var translating by remember(track?.file) { mutableStateOf(false) }
    var showTranslations by remember(track?.file) { mutableStateOf(false) }
    var translationsMap by remember(track?.file) { mutableStateOf<Map<Int, String>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(statusNotice) {
        if (statusNotice != null) {
            kotlinx.coroutines.delay(1_800)
            statusNotice = null
        }
    }

    LaunchedEffect(track?.file, refreshToken) {
        val current = track ?: return@LaunchedEffect
        state = LyricsState.Loading
        state = LyricsProvider.load(
            LyricsRequest(
                title = current.title,
                artist = current.artist,
                album = current.album,
                durationSeconds = current.durationSeconds,
                file = current.file,
            ),
            refresh = refreshToken > 0,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f))
            .padding(horizontal = 28.dp, vertical = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = strings.dt("lyrics"),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = track?.let { "${it.title} — ${it.artist.ifBlank { strings.get("artist") }}" }
                        ?: strings.dt("nothing_playing"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            val lyrics = (state as? LyricsState.Success)?.lyrics
            if (lyrics != null) {
                if (lyrics.synced) {
                    OffsetButton("−0.5") { updateOffset(offsetMs - 500) }
                    Spacer(Modifier.width(4.dp))
                    OffsetButton("−0.1") { updateOffset(offsetMs - 100) }
                    Text(
                        text = offsetLabel(offsetMs),
                        fontSize = 11.sp,
                        fontWeight = if (offsetMs != 0L) FontWeight.Bold else FontWeight.Normal,
                        color = if (offsetMs != 0L) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable(enabled = offsetMs != 0L) { updateOffset(0L) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                    OffsetButton("+0.1") { updateOffset(offsetMs + 100) }
                    Spacer(Modifier.width(4.dp))
                    OffsetButton("+0.5") { updateOffset(offsetMs + 500) }
                    Spacer(Modifier.width(8.dp))
                }
                SourceChip(lyrics.metadata.source ?: strings.dt("lyrics_source"))
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = { versionPickerOpen = true }, enabled = track != null) {
                    Icon(
                        Icons.Rounded.LibraryMusic,
                        contentDescription = strings.get("lyrics_pick_version"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                }) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = strings.get("lyrics_search_in"),
                        tint = if (searchOpen) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = {
                    val currentTrack = track ?: return@IconButton
                    val lrc = LrcSerializer.serialize(
                        lines = lyrics.lines.map { it.timestampMs to it.text },
                        offsetMs = offsetMs,
                        title = currentTrack.title,
                        artist = currentTrack.artist,
                        album = currentTrack.album,
                    )
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            runCatching {
                                val chooser = JFileChooser().apply {
                                    fileFilter = FileNameExtensionFilter("LRC (*.lrc)", "lrc")
                                    val safe = currentTrack.title.replace(Regex("""[\\/:*?"<>|]"""), "_").ifBlank { "lyrics" }
                                    selectedFile = File(currentTrack.file.parentFile, "$safe.lrc")
                                }
                                if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                                    val target = chooser.selectedFile.let { f ->
                                        if (f.extension.equals("lrc", true)) f else File(f.parentFile, "${f.name}.lrc")
                                    }
                                    target.writeText(lrc, Charsets.UTF_8)
                                    true
                                } else false
                            }.getOrDefault(false)
                        }
                        if (saved) statusNotice = strings.get("lyrics_export_saved")
                    }
                }) {
                    Icon(
                        Icons.Rounded.SaveAlt,
                        contentDescription = strings.get("lyrics_export_lrc"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = {
                    val plain = lyrics.lines.joinToString("\n") { it.text }
                    if (plain.isNotBlank()) {
                        runCatching {
                            Toolkit.getDefaultToolkit().systemClipboard
                                .setContents(StringSelection(plain), null)
                            statusNotice = strings.get("lyrics_copied")
                        }
                    }
                }) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = strings.get("lyrics_copy"),
                        tint = if (statusNotice == strings.get("lyrics_copied")) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { shareOpen = true }) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = strings.dt("share_card_title"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    enabled = !translating,
                    onClick = {
                        if (translationsMap.isNotEmpty()) {
                            showTranslations = !showTranslations
                            return@IconButton
                        }
                        translating = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                translateDesktopLyrics(lyrics.lines.map { it.text }, strings.lang)
                            }
                            translating = false
                            if (result != null && result.isNotEmpty()) {
                                translationsMap = result
                                showTranslations = true
                                statusNotice = strings.get("lyrics_translated_saved")
                            } else {
                                statusNotice = strings.get("lyrics_translate_failed")
                            }
                        }
                    },
                ) {
                    if (translating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = strings.get("lyrics_translate"),
                            tint = if (showTranslations) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            IconButton(onClick = { refreshToken++ }, enabled = track != null) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = strings.dt("lyrics_refresh"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        AnimatedVisibility(visible = searchOpen && state is LyricsState.Success) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.get("lyrics_search_in")) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.get("close"))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(14.dp),
            )
        }

        statusNotice?.let { notice ->
            Text(
                text = notice,
                fontSize = 12.sp,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        when (val snapshot = state) {
            LyricsState.Idle -> CenterMessage(strings.dt("lyrics_find_hint"), null)
            LyricsState.Loading -> CenterMessage(strings.dt("lyrics_loading")) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
            }
            is LyricsState.Error -> CenterMessage(
                message = strings.dt(snapshot.message),
                trailing = {
                    Icon(
                        Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(34.dp),
                    )
                },
            )
            is LyricsState.Success -> LyricsBody(
                lyrics = snapshot.lyrics,
                positionMs = (positionSeconds * 1000).toLong() + offsetMs,
                searchQuery = searchQuery,
                translations = if (showTranslations) translationsMap else emptyMap(),
                autoScrollLabel = strings.get("lyrics_auto_scroll"),
                onSeek = onSeek,
                unsyncedLabel = strings.dt("lyrics_unsynced"),
            )
        }
    }

    val activeLyrics = (state as? LyricsState.Success)?.lyrics
    if (shareOpen && track != null && activeLyrics != null) {
        ShareCardDialog(
            strings = strings,
            track = track,
            lyrics = activeLyrics,
            positionMs = (positionSeconds * 1000).toLong() + offsetMs,
            onDismiss = { shareOpen = false },
        )
    }

    if (versionPickerOpen && track != null) {
        val request = remember(track.file) {
            LyricsRequest(
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationSeconds = track.durationSeconds,
                file = track.file,
            )
        }
        var loading by remember(track.file) { mutableStateOf(true) }
        var candidates by remember(track.file) { mutableStateOf<List<LyricsCandidateItem>>(emptyList()) }
        LaunchedEffect(track.file) {
            loading = true
            candidates = LyricsProvider.searchCandidates(request)
            loading = false
        }
        AlertDialog(
            onDismissRequest = { versionPickerOpen = false },
            title = { Text(strings.get("lyrics_pick_version"), fontWeight = FontWeight.Bold) },
            text = {
                when {
                    loading -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                    candidates.isEmpty() -> Text(strings.dt("lyrics_not_found"), fontSize = 13.sp)
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(candidates, key = { _, c -> c.id }) { _, c ->
                            val delta = if (track.durationSeconds > 0.0 && c.durationSeconds > 0.0) {
                                c.durationSeconds - track.durationSeconds
                            } else null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable {
                                        LyricsProvider.saveCandidate(request, c)?.let { saved ->
                                            state = LyricsState.Success(saved)
                                        }
                                        versionPickerOpen = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        listOfNotNull(c.artist.takeIf { it.isNotBlank() }, c.album).joinToString(" · "),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        if (c.synced) strings.get("lyrics_badge_synced") else strings.get("lyrics_badge_plain"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (c.synced) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (delta != null) {
                                        Text(
                                            String.format(Locale.US, "%+.1fs", delta),
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { versionPickerOpen = false }) { Text(strings.get("close")) }
            },
        )
    }
}

@Composable
private fun LyricsBody(
    lyrics: SyncedLyrics,
    positionMs: Long,
    searchQuery: String,
    translations: Map<Int, String> = emptyMap(),
    autoScrollLabel: String,
    onSeek: (Double) -> Unit,
    unsyncedLabel: String,
) {
    val listState = rememberLazyListState()
    val accent = MaterialTheme.colorScheme.primary
    val normal = MaterialTheme.colorScheme.onSurfaceVariant
    var autoScroll by remember(lyrics) { mutableStateOf(lyrics.synced) }
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    val query = searchQuery.trim()
    val filteredLines = remember(lyrics, query) {
        if (query.isEmpty()) {
            lyrics.lines.mapIndexed { idx, line -> idx to line }
        } else {
            val lower = query.lowercase(Locale.ROOT)
            lyrics.lines.mapIndexedNotNull { idx, line ->
                if (line.text.lowercase(Locale.ROOT).contains(lower)) idx to line else null
            }
        }
    }
    val currentIndex = remember(lyrics, positionMs) {
        if (lyrics.synced) currentLineIndex(lyrics.lines, positionMs) else -1
    }

    LaunchedEffect(dragged) {
        if (dragged) autoScroll = false
    }

    LaunchedEffect(currentIndex, lyrics, autoScroll, query) {
        if (lyrics.synced && autoScroll && query.isEmpty() && currentIndex >= 0) {
            listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (!lyrics.synced) {
                Text(
                    text = unsyncedLabel,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(
                    items = filteredLines,
                    key = { _, (origIndex, line) -> "${line.timestampMs}_$origIndex" },
                ) { _, (origIndex, line) ->
                    val isCurrent = origIndex == currentIndex
                    val baseColor = when {
                        !lyrics.synced -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        isCurrent -> accent
                        line.timestampMs <= positionMs -> normal.copy(alpha = 0.75f)
                        else -> normal.copy(alpha = 0.45f)
                    }

                    val content: AnnotatedString = if (isCurrent && line.words.isNotEmpty()) {
                        buildKaraokeLine(line, positionMs, accent, normal)
                    } else {
                        AnnotatedString(line.text)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = lyrics.synced) {
                                autoScroll = true
                                onSeek(line.timestampMs / 1000.0)
                            }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                    ) {
                        Text(
                            text = content,
                            fontSize = if (isCurrent) 21.sp else 17.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = baseColor,
                            textAlign = TextAlign.Start,
                        )
                        val translatedLine = translations[origIndex]
                        if (!translatedLine.isNullOrBlank()) {
                            Text(
                                text = translatedLine,
                                fontSize = if (isCurrent) 14.sp else 12.sp,
                                color = if (isCurrent) accent.copy(alpha = 0.85f) else normal.copy(alpha = 0.65f),
                                textAlign = TextAlign.Start,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(120.dp)) }
            }
        }

        if (lyrics.synced && !autoScroll && query.isEmpty()) {
            FilledTonalButton(
                onClick = { autoScroll = true },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(autoScrollLabel)
            }
        }
    }
}

/** Geçerli satırın kelimelerini söylenme sırasına göre renklendirir. */
private fun buildKaraokeLine(
    line: SyncedLyricsLine,
    positionMs: Long,
    accent: Color,
    idle: Color,
): AnnotatedString = buildAnnotatedString {
    line.words.forEach { word ->
        val spoken = word.startMs <= positionMs
        withStyle(SpanStyle(color = if (spoken) accent else idle.copy(alpha = 0.55f))) {
            append(word.text)
        }
    }
}

/** İkili arama ile o anki satırı bulur; hiçbiri başlamadıysa -1 döner. */
private fun currentLineIndex(lines: List<SyncedLyricsLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    var low = 0
    var high = lines.lastIndex
    var result = -1
    while (low <= high) {
        val mid = (low + high) / 2
        if (lines[mid].timestampMs <= positionMs) {
            result = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return result
}

@Composable
private fun OffsetButton(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.06f),
        modifier = Modifier.clickable { onClick() },
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        )
    }
}

private fun translateDesktopLyrics(
    lines: List<String>,
    targetLang: com.blackstack.beatbox.AppLanguage,
): Map<Int, String>? = runCatching {
    val targetCode = LyricsTranslationHelper.targetLanguageCode(targetLang)
    val batches = LyricsTranslationHelper.buildBatches(lines, maxChars = 1_200)
    if (batches.isEmpty()) return@runCatching emptyMap()
    val result = HashMap<Int, String>(lines.size)

    fun translateRecursive(indices: List<Int>) {
        if (indices.isEmpty()) return
        val payload = LyricsTranslationHelper.joinBatch(indices.map { lines[it] })
        val encoded = URLEncoder.encode(payload, "UTF-8")
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetCode&dt=t&q=$encoded"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "Mozilla/5.0 NeuroDesktop/1.0")
        }
        val body = try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            runCatching { conn.disconnect() }
        }
        val parsed = LyricsTranslationHelper.parseGtxResponse(body) ?: error("Empty response")
        val split = LyricsTranslationHelper.splitBatchTranslation(parsed, indices.size)
        if (split != null) {
            indices.forEachIndexed { pos, idx ->
                val tr = split[pos]
                if (!tr.equals(lines[idx].trim(), ignoreCase = true)) {
                    result[idx] = tr
                }
            }
        } else if (indices.size > 1) {
            val mid = indices.size / 2
            translateRecursive(indices.subList(0, mid))
            translateRecursive(indices.subList(mid, indices.size))
        } else {
            val tr = parsed.trim()
            if (!tr.equals(lines[indices.first()].trim(), ignoreCase = true)) {
                result[indices.first()] = tr
            }
        }
    }

    batches.forEach { translateRecursive(it) }
    result
}.getOrNull()

@Composable
private fun SourceChip(source: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        modifier = Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            shape = RoundedCornerShape(10.dp),
        ),
    ) {
        Text(
            text = source,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun CenterMessage(message: String, trailing: (@Composable () -> Unit)? = null) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            trailing?.invoke()
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(460.dp),
            )
        }
    }
}

private fun offsetLabel(offsetMs: Long): String {
    val seconds = offsetMs / 1000.0
    val sign = if (seconds >= 0) "+" else "−"
    return String.format(Locale.ROOT, "%.1fs", kotlin.math.abs(seconds)).let { "$sign$it" }
}

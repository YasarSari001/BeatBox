package com.blackstack.beatbox.ui.player

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.BottomSheetDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.metadata.stripParentheticals
import com.blackstack.beatbox.ui.lyrics.ShareCardFont
import com.blackstack.beatbox.ui.lyrics.ShareCardFormat
import com.blackstack.beatbox.ui.lyrics.ShareCardSpec
import com.blackstack.beatbox.ui.lyrics.ShareCardTemplate
import com.blackstack.beatbox.ui.lyrics.isInstagramInstalled
import com.blackstack.beatbox.ui.lyrics.loadCardArtwork
import com.blackstack.beatbox.ui.lyrics.renderShareCard
import com.blackstack.beatbox.ui.lyrics.saveCardToGallery
import com.blackstack.beatbox.ui.lyrics.shareCardImage
import com.blackstack.beatbox.ui.lyrics.shareCardToInstagramStory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SONG_CARD_ACCENTS = listOf(
    ComposeColor(0xFFB388FF),
    ComposeColor(0xFF00E5FF),
    ComposeColor(0xFFFF4081),
    ComposeColor(0xFF00E676),
    ComposeColor(0xFFFFB300),
    ComposeColor(0xFFFF6E40),
    ComposeColor(0xFFFFD54F),
)

/**
 * Şarkı paylaşım kartı: albüm kapağı ve şarkı bilgisiyle görsel üretir.
 *
 * 10 farklı şablon (Cam, Neon, Polaroid, Plak, Dergi dahil), yazı tipi ve
 * vurgu rengi seçici ile modern Material 3 temasını kullanır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongShareCardSheet(
    audio: AudioFile,
    strings: Strings,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeAccent = MaterialTheme.colorScheme.primary
    var template by remember { mutableStateOf(ShareCardTemplate.GLASS) }
    var format by remember { mutableStateOf(ShareCardFormat.FEED) }
    var selectedFont by remember { mutableStateOf(ShareCardFont.SANS) }
    var customAccent by remember { mutableStateOf<ComposeColor?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var artwork by remember(audio.id) { mutableStateOf<Bitmap?>(null) }

    val activeAccent = customAccent ?: themeAccent

    LaunchedEffect(audio.id) {
        artwork = loadCardArtwork(context, audio)
    }

    val cleanTitle = stripParentheticals(audio.title)
    val artistLabel = stripParentheticals(
        audio.artist.trim()
            .takeIf { it.isNotBlank() && it != "<unknown>" }
            ?: strings.get("unknown_artist")
    )
    val shareText = "\"$cleanTitle\" — $artistLabel"

    val spec = ShareCardSpec(
        title = cleanTitle,
        artist = artistLabel,
        lines = emptyList(),
        template = template,
        format = format,
        accent = activeAccent.toArgb(),
        artwork = artwork,
        footer = strings.get("app_name"),
        font = selectedFont,
    )

    val card by produceState<Bitmap?>(initialValue = null, spec) {
        value = withContext(Dispatchers.Default) { renderShareCard(spec) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
            )
        },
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
                text = strings.get("share_song_card_title"),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 350.dp),
                contentAlignment = Alignment.Center,
            ) {
                val preview = card
                if (preview == null) {
                    CircularProgressIndicator(color = activeAccent, modifier = Modifier.size(28.dp))
                } else {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = strings.get("share_song_card_title"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .aspectRatio(spec.format.ratioW.toFloat() / spec.format.ratioH)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                }
            }

            // Biçim: gönderi ya da story.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardFormat.entries.forEach { item ->
                    SongFormatChip(
                        label = strings.get(item.labelKey),
                        selected = item == format,
                        accent = activeAccent,
                        onClick = {
                            message = null
                            format = item
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(
                text = strings.get("share_card_template"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardTemplate.entries.forEach { item ->
                    SongTemplateChip(
                        template = item,
                        label = strings.get(item.labelKey),
                        accent = activeAccent,
                        selected = item == template,
                        onClick = {
                            message = null
                            template = item
                        },
                        modifier = Modifier.width(88.dp),
                    )
                }
            }

            // Yazı tipi seçici
            Text(
                text = strings.get("card_font_title"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardFont.entries.forEach { fontItem ->
                    SongFontChip(
                        label = strings.get(fontItem.labelKey),
                        family = when (fontItem) {
                            ShareCardFont.SANS -> FontFamily.SansSerif
                            ShareCardFont.SERIF -> FontFamily.Serif
                            ShareCardFont.MONO -> FontFamily.Monospace
                            ShareCardFont.CONDENSED -> FontFamily.SansSerif
                        },
                        selected = fontItem == selectedFont,
                        accent = activeAccent,
                        onClick = { selectedFont = fontItem },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Vurgu rengi seçici
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccentSwatchDot(
                    color = themeAccent,
                    selected = customAccent == null,
                    onClick = { customAccent = null },
                )
                SONG_CARD_ACCENTS.forEach { swatch ->
                    AccentSwatchDot(
                        color = swatch,
                        selected = customAccent == swatch,
                        onClick = { customAccent = swatch },
                    )
                }
            }

            message?.let { text ->
                Text(text = text, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            val currentCard = card
            Button(
                onClick = {
                    val bitmap = currentCard ?: return@Button
                    val failure = shareCardImage(
                        context = context,
                        bitmap = bitmap,
                        text = shareText,
                        chooserTitle = strings.get("share_card_action"),
                    )
                    message = failure?.let { strings.get("share_card_share_failed") }
                },
                enabled = currentCard != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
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
                                shareCardToInstagramStory(
                                    context,
                                    bitmap,
                                    shareText,
                                    strings.get("share_card_action"),
                                )
                            } else {
                                scope.launch {
                                    val storyBitmap = withContext(Dispatchers.Default) {
                                        renderShareCard(spec.copy(format = ShareCardFormat.STORY))
                                    }
                                    shareCardToInstagramStory(
                                        context,
                                        storyBitmap,
                                        shareText,
                                        strings.get("share_card_action"),
                                    )
                                }
                            }
                        },
                        enabled = currentCard != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.get("share_card_instagram"), fontSize = 12.sp, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val bitmap = currentCard ?: return@OutlinedButton
                        val saved = saveCardToGallery(context, bitmap, "Neuro $cleanTitle")
                        message = if (saved) null else strings.get("share_card_save_failed")
                        if (saved) android.widget.Toast.makeText(
                            context,
                            strings.get("share_card_saved"),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    },
                    enabled = currentCard != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.get("share_card_save"), fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AccentSwatchDot(
    color: ComposeColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = ComposeColor.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SongFontChip(
    label: String,
    family: FontFamily,
    selected: Boolean,
    accent: ComposeColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Aa",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = family,
            )
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Biçim seçim düğmesi. */
@Composable
private fun SongFormatChip(
    label: String,
    selected: Boolean,
    accent: ComposeColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Şablon seçim kutucuğu: her şablon için ayırt edici mini önizleme ve ad. */
@Composable
private fun SongTemplateChip(
    template: ShareCardTemplate,
    label: String,
    accent: ComposeColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background: Brush = when (template) {
        ShareCardTemplate.AURORA -> Brush.linearGradient(listOf(accent.copy(alpha = 0.9f), ComposeColor(0xFF0B0B12)))
        ShareCardTemplate.GLASS -> Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), ComposeColor(0xFF1A1E32)))
        ShareCardTemplate.NEON -> Brush.linearGradient(listOf(accent.copy(alpha = 0.9f), ComposeColor(0xFF060714), ComposeColor(0xFF00E5FF)))
        ShareCardTemplate.POLAROID -> Brush.linearGradient(listOf(ComposeColor(0xFFEAE3D6), ComposeColor(0xFFD6CCBA)))
        ShareCardTemplate.VINYL_DISC -> Brush.linearGradient(listOf(ComposeColor(0xFF201A33), ComposeColor(0xFF0A0A10)))
        ShareCardTemplate.MAGAZINE -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.72f), ComposeColor(0xFF101018)))
        ShareCardTemplate.SPOTIFY -> Brush.verticalGradient(listOf(accent.copy(alpha = 0.75f), ComposeColor(0xFF121212)))
        ShareCardTemplate.NIGHT -> Brush.linearGradient(listOf(ComposeColor(0xFF16161B), ComposeColor(0xFF0A0A0D)))
        ShareCardTemplate.PAPER -> Brush.linearGradient(listOf(ComposeColor(0xFFF4EFE6), ComposeColor(0xFFDDD3C2)))
        ShareCardTemplate.VINYL -> Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), ComposeColor(0xFF2A2A33)))
    }
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .clip(RoundedCornerShape(10.dp))
                .background(background),
            contentAlignment = Alignment.Center,
        ) {
            when (template) {
                ShareCardTemplate.POLAROID -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ComposeColor.White)
                            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 14.dp),
                    ) {
                        Box(Modifier.fillMaxSize().background(accent.copy(alpha = 0.65f)))
                    }
                }
                ShareCardTemplate.VINYL_DISC -> {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .offset(x = 10.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ComposeColor(0xFF0E0E14))
                                .border(1.dp, ComposeColor.White.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(accent))
                        }
                        Box(
                            modifier = Modifier
                                .offset(x = (-8).dp)
                                .size(30.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent.copy(alpha = 0.85f)),
                        )
                    }
                }
                ShareCardTemplate.GLASS -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ComposeColor.White.copy(alpha = 0.18f))
                            .border(1.dp, ComposeColor.White.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                    )
                }
                ShareCardTemplate.NEON -> {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ComposeColor(0xFF0A0B18))
                            .border(2.dp, accent, RoundedCornerShape(8.dp)),
                    )
                }
                ShareCardTemplate.MAGAZINE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .border(1.dp, ComposeColor.White.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(Modifier.width(16.dp).height(2.dp).background(accent))
                            Box(Modifier.width(34.dp).height(4.dp).background(ComposeColor.White))
                        }
                    }
                }
                else -> Unit
            }
        }
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

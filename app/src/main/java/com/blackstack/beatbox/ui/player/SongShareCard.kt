package com.blackstack.beatbox.ui.player

import android.graphics.Bitmap
import android.os.Build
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Strings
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
 * Şarkı paylaşım kartı: albüm kapağı ve şarkı bilgisiyle görsel üretir.
 *
 * Söz kartındaki çizici ([renderShareCard]) yeniden kullanılır; söz satırı
 * boş bırakılır. Önizleme, paylaşılan dosyanın aynısıdır. Kullanıcı şablonu
 * ve biçimi seçer, kartı paylaşır, Instagram story'ye gönderir ya da
 * galeriye kaydeder.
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
    var template by remember { mutableStateOf(ShareCardTemplate.AURORA) }
    var format by remember { mutableStateOf(ShareCardFormat.FEED) }
    var message by remember { mutableStateOf<String?>(null) }
    var artwork by remember(audio.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(audio.id) {
        artwork = loadCardArtwork(context, audio)
    }

    val artistLabel = audio.artist.trim()
        .takeIf { it.isNotBlank() && it != "<unknown>" }
        ?: strings.get("unknown_artist")
    val shareText = "\"${audio.title}\" — $artistLabel"

    val spec = ShareCardSpec(
        title = audio.title,
        artist = artistLabel,
        lines = emptyList(),
        template = template,
        format = format,
        accent = themeAccent.toArgb(),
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
                text = strings.get("share_song_card_title"),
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
                    CircularProgressIndicator(color = themeAccent, modifier = Modifier.size(28.dp))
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
                ShareCardFormat.values().forEach { item ->
                    SongFormatChip(
                        label = strings.get(item.labelKey),
                        selected = item == format,
                        accent = themeAccent,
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
                color = ComposeColor.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareCardTemplate.values().forEach { item ->
                    SongTemplateChip(
                        template = item,
                        label = strings.get(item.labelKey),
                        accent = themeAccent,
                        selected = item == template,
                        onClick = {
                            message = null
                            template = item
                        },
                        modifier = Modifier.width(92.dp),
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
                colors = ButtonDefaults.buttonColors(containerColor = themeAccent),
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
                        val saved = saveCardToGallery(context, bitmap, "BeatBox ${audio.title}")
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
            .background(if (selected) accent.copy(alpha = 0.22f) else ComposeColor.White.copy(alpha = 0.10f))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else ComposeColor.White.copy(alpha = 0.26f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.88f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Şablon seçim kutucuğu: küçük degrade önizleme ve ad. */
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
        ShareCardTemplate.AURORA -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.9f), ComposeColor(0xFF0B0B12))
        )
        ShareCardTemplate.NIGHT -> Brush.linearGradient(
            listOf(ComposeColor(0xFF16161B), ComposeColor(0xFF0A0A0D))
        )
        ShareCardTemplate.PAPER -> Brush.linearGradient(
            listOf(ComposeColor(0xFFF4EFE6), ComposeColor(0xFFDDD3C2))
        )
        ShareCardTemplate.VINYL -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.55f), ComposeColor(0xFF2A2A33))
        )
        ShareCardTemplate.SPOTIFY -> Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.75f), ComposeColor(0xFF121212))
        )
    }
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else ComposeColor.White.copy(alpha = 0.26f),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(RoundedCornerShape(10.dp))
                .background(background)
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            color = if (selected) ComposeColor.White else ComposeColor.White.copy(alpha = 0.88f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

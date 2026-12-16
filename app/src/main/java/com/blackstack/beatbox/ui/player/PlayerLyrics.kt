package com.blackstack.beatbox.ui.player

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.lyrics.LyricsPreferences
import com.blackstack.beatbox.lyrics.LyricsState
import com.blackstack.beatbox.lyrics.SyncedLyricsLine
import com.blackstack.beatbox.ui.lyrics.findLyricsLineIndex
import com.blackstack.beatbox.ui.lyrics.shiftLyrics
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode

/**
 * Tam ekran oynatıcının üst alanındaki canlı sözler.
 *
 * Fotoğraftaki düzen: etkin satır büyük, kalın ve vurgu renginde ortada;
 * önceki ve sonraki satırlar bulanık ve soluk görünür. Satır değişince
 * yumuşak bir geçişle kayar. Şarkıya özel senkron kayması burada da uygulanır.
 */
@Composable
internal fun PlayerLyrics(
    lyricsState: LyricsState,
    audioId: Long,
    positionProvider: () -> Long,
    strings: Strings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(LyricsPreferences.PREFS_NAME, Context.MODE_PRIVATE)
    }
    val offsetMs = remember(audioId) {
        LyricsPreferences.loadSyncOffset(prefs, audioId)
    }
    val baseLyrics = (lyricsState as? LyricsState.Success)?.lyrics
    val lines: List<SyncedLyricsLine> = remember(baseLyrics, offsetMs) {
        baseLyrics?.let { shiftLyrics(it, offsetMs).lines }.orEmpty()
    }
    if (lines.isEmpty()) return

    val positionMs = positionProvider()
    val currentIndex = findLyricsLineIndex(lines, positionMs)
    val primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
    // Bulanıklık zayıf cihazlarda ve hareket azaltmada kapalı kalır.
    val blurEnabled = !rememberPerformanceMode() && !LocalReducedMotion.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = currentIndex,
            transitionSpec = {
                val enter = fadeIn(tween(280)) +
                    slideInVertically(animationSpec = tween(280, easing = FastOutSlowInEasing)) { it / 8 }
                val exit = fadeOut(tween(150)) +
                    slideOutVertically(animationSpec = tween(150)) { -it / 8 }
                enter togetherWith exit
            },
            label = "player_lyrics_line"
        ) { index ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val previous = lines.getOrNull(index - 1)
                if (previous != null) {
                    BlurredLyricLine(
                        text = previous.text,
                        color = primary.copy(alpha = 0.60f),
                        fontSize = 30.sp,
                        lineHeight = 38.sp,
                        blurDp = 9.dp,
                        blurEnabled = blurEnabled
                    )
                    Spacer(Modifier.height(26.dp))
                }
                Text(
                    text = lines[index].text,
                    color = primary,
                    fontSize = 36.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                )
                val next = lines.getOrNull(index + 1)
                if (next != null) {
                    Spacer(Modifier.height(26.dp))
                    BlurredLyricLine(
                        text = next.text,
                        color = primary.copy(alpha = 0.60f),
                        fontSize = 30.sp,
                        lineHeight = 38.sp,
                        blurDp = 9.dp,
                        blurEnabled = blurEnabled
                    )
                }
                val afterNext = lines.getOrNull(index + 2)
                if (afterNext != null) {
                    Spacer(Modifier.height(12.dp))
                    BlurredLyricLine(
                        text = afterNext.text,
                        color = primary.copy(alpha = 0.34f),
                        fontSize = 26.sp,
                        lineHeight = 34.sp,
                        blurDp = 11.dp,
                        blurEnabled = blurEnabled
                    )
                }
            }
        }
    }
}

/** Bulanık, soluk komşu söz satırı. */
@Composable
private fun BlurredLyricLine(
    text: String,
    color: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    blurDp: Dp,
    blurEnabled: Boolean
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = 0.85f }
            .then(
                if (blurEnabled) {
                    Modifier.blur(blurDp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                } else {
                    Modifier
                }
            )
    )
}

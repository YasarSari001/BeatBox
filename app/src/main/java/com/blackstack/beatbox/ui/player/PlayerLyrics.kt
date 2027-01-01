package com.blackstack.beatbox.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import android.os.Build
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.lyrics.LyricsWord
import com.blackstack.beatbox.lyrics.SyncedLyricsLine
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/**
 * Metrolist söz ekranı.
 *
 * Metrolist'in `LyricsView` bileşeninden uyarlanmıştır:
 * - Tüm söz satırları kayan bir listedir; aktif satır ekranın ortasındadır.
 * - Aktif satır tam beyaz, kalın ve büyüktür. Diğer satırlar %35 saydamdır
 *   ve merkezden uzaklaştıkça hafifçe küçülür (1.0 -> 0.85).
 * - Üstten 130dp, alttan 160dp kenar solması (fading edge) vardır.
 * - Satırlar arası 16dp boşluk, satır yüksekliği 1.3 kat, harf aralığı -0.5sp.
 * - Kullanıcı listeyi elle kaydırınca otomatik kaydırma durur ve altta
 *   "Otomatik kaydır" düğmesi çıkar.
 * - Satıra dokunmak o ana atlar; uzun basmak satır işlem sayfasını açar.
 * - Kelime zaman damgası varsa aktif satır kelime kelime parlar.
 */
@Composable
internal fun MetrolistLyrics(
    lines: List<SyncedLyricsLine>,
    activeIndex: Int,
    positionProvider: () -> Long,
    strings: Strings,
    onSeek: (Long) -> Unit,
    onLongPress: (Int, SyncedLyricsLine) -> Unit,
    modifier: Modifier = Modifier,
    /** Metrolist söz ayarları: yazı boyutu, satır aralığı, bulanıklaştırma, çeviri. */
    textSizeSp: Float = 36f,
    lineSpacing: Float = 1.3f,
    progressiveBlur: Boolean = true,
    showTranslation: Boolean = false,
    showRomanization: Boolean = false,
    glowEnabled: Boolean = true,
    clickToSeek: Boolean = true,
    scrollSpeed: Float = 1f,
    synced: Boolean = true
) {
    if (lines.isEmpty()) return

    val listState = rememberLazyListState()
    var autoScroll by remember(lines, synced) { mutableStateOf(synced) }
    val dragged by listState.interactionSource.collectIsDraggedAsState()

    // Elle kaydırma başlayınca otomatik takip durur.
    LaunchedEffect(dragged) {
        if (dragged) autoScroll = false
    }

    // Aktif satırı listenin ortasına yumuşakça getir.
    // Çeviri veya yazı boyutu değişince satır yüksekliği de değişir; bu yüzden
    // merkezleme yeniden hesaplanır.
    LaunchedEffect(
        activeIndex,
        autoScroll,
        synced,
        lines.size,
        showTranslation,
        showRomanization,
        textSizeSp,
        lineSpacing,
        scrollSpeed
    ) {
        if (!synced || !autoScroll) return@LaunchedEffect
        val target = activeIndex.coerceIn(lines.indices)
        val viewport = snapshotFlow {
            listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
        }.first { it > 0 }

        var info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
        if (info == null) {
            // Hedef satır uzakta: önce oraya taşı, sonra merkeze hizala.
            listState.scrollToItem(target)
            for (attempt in 0 until 8) {
                withFrameNanos { }
                info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
                if (info != null) break
            }
        }
        val item = info ?: return@LaunchedEffect
        val viewportCenter =
            listState.layoutInfo.viewportStartOffset + viewport / 2f
        val delta = (item.offset + item.size / 2f) - viewportCenter
        if (abs(delta) >= 1f) {
            // Yumuşak yay: scrollSpeed kaydırma tepki hızını ölçekler.
            val stiffness = (90f * scrollSpeed).coerceIn(30f, 360f)
            listState.animateScrollBy(
                value = delta,
                animationSpec = spring(dampingRatio = 1f, stiffness = stiffness)
            )
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val half = if (synced) maxHeight / 2f else 64.dp
        val fadeTop = minOf(130.dp, maxHeight / 4)
        val fadeBottom = minOf(160.dp, maxHeight / 4)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .lyricsFadeEdges(top = fadeTop, bottom = fadeBottom)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = half, bottom = half),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(
                    items = lines,
                    key = { index, line -> "${line.timestampMs}_$index" }
                ) { index, line ->
                    MetrolistLyricLine(
                        line = line,
                        isActive = synced && index == activeIndex.coerceIn(lines.indices),
                        distance = if (synced) abs(index - activeIndex) else 0,
                        synced = synced,
                        positionProvider = positionProvider,
                        clickToSeek = clickToSeek && synced,
                        glowEnabled = glowEnabled,
                        onClick = {
                            autoScroll = true
                            onSeek(line.timestampMs)
                        },
                        onLongClick = { onLongPress(index, line) },
                        textSizeSp = textSizeSp,
                        lineSpacing = lineSpacing,
                        progressiveBlur = progressiveBlur && synced,
                        showTranslation = showTranslation,
                        showRomanization = showRomanization,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = synced && !autoScroll,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        ) {
            FilledTonalButton(
                onClick = { autoScroll = true },
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(strings.get("lyrics_auto_scroll"))
            }
        }
    }
}

/**
 * Aktif satırı kelime kelime yakar.
 *
 * Söylenen kelime kısa bir yay (spring) ile hafifçe büyüyüp parlarken
 * sıradaki kelimeler soluk kalır. Kelimeler satıra sığmazsa alt satıra
 * ortalanarak akar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KaraokeWords(
    words: List<LyricsWord>,
    positionProvider: () -> Long,
    textStyle: TextStyle
) {
    val positionMs = positionProvider()
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center
    ) {
        words.forEach { word ->
            val lit = positionMs >= word.startMs
            val glow by animateFloatAsState(
                targetValue = if (lit) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 500f
                ),
                label = "lyrics_word_spring"
            )
            Text(
                text = word.text,
                style = textStyle.copy(
                    color = Color.White.copy(alpha = 0.35f + 0.65f * glow.coerceIn(0f, 1f))
                ),
                modifier = Modifier.graphicsLayer {
                    // Yay hafifçe taşabilir: kelime küçük bir pop ile oturur.
                    val scale = 0.94f + 0.06f * glow
                    scaleX = scale
                    scaleY = scale
                }
            )
        }
    }
}

/** Bütün söz alanının üstten ve alttan saydamlaşması. */
private fun Modifier.lyricsFadeEdges(
    top: androidx.compose.ui.unit.Dp,
    bottom: androidx.compose.ui.unit.Dp
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val height = size.height.coerceAtLeast(1f)
        val topFraction = (top.toPx() / height).coerceIn(0f, 0.45f)
        val bottomFraction = ((height - bottom.toPx()) / height).coerceIn(0.55f, 1f)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                topFraction to Color.Transparent,
                bottomFraction to Color.Transparent,
                1f to Color.Black
            ),
            blendMode = BlendMode.DstOut
        )
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MetrolistLyricLine(
    line: SyncedLyricsLine,
    isActive: Boolean,
    distance: Int,
    synced: Boolean,
    positionProvider: () -> Long,
    clickToSeek: Boolean,
    glowEnabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    textSizeSp: Float,
    lineSpacing: Float,
    progressiveBlur: Boolean,
    showTranslation: Boolean,
    showRomanization: Boolean,
    modifier: Modifier = Modifier
) {
    // Metrolist: etkin satır %100 beyaz, diğerleri %35 beyaz.
    // Zaman damgasız (unsynced) sözlerde tüm satırlar okunaklı kalır.
    val targetAlpha = when {
        !synced -> 0.88f
        isActive -> 1f
        else -> 0.35f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 650),
        label = "lyrics_line_alpha"
    )
    // Metrolist: uzaklığa göre küçülen satırlar.
    val targetScale = if (!synced || isActive) {
        1f
    } else {
        when (distance) {
            1 -> 0.97f
            2, 3 -> 0.93f
            4 -> 0.90f
            else -> 0.85f
        }
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 200f),
        label = "lyrics_line_scale"
    )

    // Kademeli bulanıklaştırma: aktif satırdan uzaklaşan satırlar bulanıklaşır.
    // Bulanıklık yalnız Android 12+ ve hareket azaltma kapalıyken uygulanır.
    val reducedMotion = LocalReducedMotion.current
    val blurAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reducedMotion
    val blurRadius = if (progressiveBlur && !isActive && blurAllowed) {
        ((distance - 1).coerceAtLeast(0) * 1.1f).coerceAtMost(4f).dp
    } else {
        0.dp
    }
    val primary = MaterialTheme.colorScheme.primary
    val textStyle = remember(textSizeSp, lineSpacing, isActive, glowEnabled, primary) {
        val shadow = if (isActive && glowEnabled) {
            Shadow(
                color = primary.copy(alpha = 0.62f),
                offset = androidx.compose.ui.geometry.Offset.Zero,
                blurRadius = 22f
            )
        } else {
            Shadow(
                color = Color.Black.copy(alpha = 0.35f),
                offset = androidx.compose.ui.geometry.Offset(0f, 2f),
                blurRadius = 8f
            )
        }
        TextStyle(
            fontSize = textSizeSp.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (textSizeSp * lineSpacing).sp,
            letterSpacing = (-0.5).sp,
            textAlign = TextAlign.Center,
            fontFeatureSettings = "liga 0",
            shadow = shadow,
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
            .then(if (blurRadius >= 1.dp) Modifier.blur(blurRadius) else Modifier)
            .combinedClickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = { if (clickToSeek) onClick() },
                onLongClick = onLongClick
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val words = line.words
        val wordsMatch = remember(line) {
            words.isNotEmpty() &&
                words.joinToString("") { it.text }.trim() == line.text.trim()
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isActive && wordsMatch) {
                // Kelime zaman damgası varsa her kelime kendi yay animasyonuyla
                // yanar; sıradaki kelimeler soluk kalır.
                KaraokeWords(
                    words = words,
                    positionProvider = positionProvider,
                    textStyle = textStyle
                )
            } else {
                Text(
                    text = line.text,
                    color = Color.White,
                    style = textStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // Romanizasyon ve çeviri, ana satırın altında küçük yazıyla görünür.
            // Açılıp kapanırken yumuşakça belirir.
            AnimatedVisibility(
                visible = showRomanization && !line.romanization.isNullOrBlank(),
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut()
            ) {
                Text(
                    text = line.romanization.orEmpty(),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = (textSizeSp * 0.55f).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(
                visible = showTranslation && !line.translation.isNullOrBlank(),
                enter = fadeIn() + slideInVertically { it / 3 },
                exit = fadeOut()
            ) {
                Text(
                    text = line.translation.orEmpty(),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = (textSizeSp * 0.55f).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

package com.blackstack.beatbox.ui.lyrics
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.ui.components.EmptyArtKind
import com.blackstack.beatbox.ui.components.EmptyStateArt
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import kotlin.math.roundToInt
import com.blackstack.beatbox.lyrics.LyricsWord
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.lyrics.SyncedLyrics
import com.blackstack.beatbox.lyrics.SyncedLyricsLine

/** Aktif satırın merkezinin viewport içindeki dikey çapa noktası. */
internal const val LyricsAnchorFraction = 0.40f

/**
 * Karaoke ilerlemesini karakter indeksine çevirir.
 *
 * Ayrı bir fonksiyon olması, satır içi hesaplamayı test edilebilir kılar.
 */
internal fun karaokeSungChars(textLength: Int, progress: Float): Int {
    if (textLength <= 0) return 0
    return (progress.coerceIn(0f, 1f) * textLength).toInt().coerceIn(0, textLength)
}

/**
 * Kelime zaman damgaları varsa karaoke boyamasını kelime sınırlarına oturtur.
 *
 * Metrolist'in `WordTimestamp` tabanlı vurgulamasından uyarlanmıştır. Kelime
 * içinde de yumuşak ilerleme uygulanır; böylece uzun kelimeler aniden
 * boyanmaz. Zaman damgası olmayan satırlar için [karaokeSungChars] kullanılır.
 *
 * @param words Satırın kelimeleri (metinleri birleşince satır metnini verir)
 * @param positionMs Çalan parçanın konumu
 * @param textLength Satır metninin karakter sayısı
 * @param lineEndMs Satırın bitiş zamanı; son kelimenin süresi için kullanılır
 */
internal fun karaokeSungCharsForWords(
    words: List<LyricsWord>,
    positionMs: Long,
    textLength: Int,
    lineEndMs: Long
): Int {
    if (textLength <= 0 || words.isEmpty()) return 0

    var sung = 0
    words.forEachIndexed { index, word ->
        val wordStart = word.startMs.coerceAtLeast(0L)
        val nextStart = words.getOrNull(index + 1)?.startMs
            ?.coerceAtLeast(wordStart + 1L)
            ?: lineEndMs.coerceAtLeast(wordStart + 1L)
        val wordLength = word.text.length

        if (positionMs < wordStart) {
            return sung.coerceIn(0, textLength)
        }
        if (positionMs >= nextStart) {
            sung += wordLength
            return@forEachIndexed
        }

        val fraction = ((positionMs - wordStart).toFloat() /
            (nextStart - wordStart).toFloat()).coerceIn(0f, 1f)
        sung += (fraction * wordLength).toInt()
        return sung.coerceIn(0, textLength)
    }

    return sung.coerceIn(0, textLength)
}

/**
 * Kaydırılmış (senkron kayması uygulanmış) sözlerde
 * verilen konuma karşılık gelen satır indeksini ikili aramayla bulur.
 */
internal fun findLyricsLineIndex(lines: List<SyncedLyricsLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return 0
    var left = 0
    var right = lines.size - 1
    var result = 0
    while (left <= right) {
        val mid = (left + right) / 2
        if (lines[mid].timestampMs <= positionMs) {
            result = mid
            left = mid + 1
        } else {
            right = mid - 1
        }
    }
    return result
}

/** Tüm satır, bitiş, arka vokal ve kelime zamanlarını eşit miktarda kaydırır. */
internal fun shiftLyrics(lyrics: SyncedLyrics, offsetMs: Long): SyncedLyrics {
    if (offsetMs == 0L) return lyrics
    return lyrics.copy(
        lines = lyrics.lines.map { line ->
            line.copy(
                timestampMs = (line.timestampMs + offsetMs).coerceAtLeast(0L),
                endTimeMs = line.endTimeMs?.let { (it + offsetMs).coerceAtLeast(0L) },
                words = line.words.map { word ->
                    word.copy(
                        startMs = (word.startMs + offsetMs).coerceAtLeast(0L),
                        endMs = if (word.endMs > 0L) (word.endMs + offsetMs).coerceAtLeast(0L) else 0L,
                    )
                },
                backgroundWords = line.backgroundWords.map { word ->
                    word.copy(
                        startMs = (word.startMs + offsetMs).coerceAtLeast(0L),
                        endMs = if (word.endMs > 0L) (word.endMs + offsetMs).coerceAtLeast(0L) else 0L,
                    )
                },
            )
        }
    )
}

/**
 * Görünür bir satırı çapa noktasına getirmek için gereken kaydırma miktarı.
 * Pozitif değer içeriği yukarı, negatif değer aşağı kaydırır.
 */
internal fun lyricsScrollDelta(
    itemOffset: Int,
    itemSize: Int,
    viewportStart: Int,
    viewportHeight: Int,
    anchorFraction: Float = LyricsAnchorFraction
): Float {
    val desiredCenter = viewportStart + viewportHeight * anchorFraction
    val itemCenter = itemOffset + itemSize / 2f
    return itemCenter - desiredCenter
}

/**
 * Görünür olmayan bir satıra atlarken kullanılacak offset.
 *
 * `scrollToItem` offset'i satırın üst kenarını viewport başlangıcına göre
 * kaydırır; negatif değer satırı aşağıda konumlandırır.
 */
internal fun lyricsItemScrollOffset(
    estimatedItemSize: Int,
    viewportHeight: Int,
    anchorFraction: Float = LyricsAnchorFraction
): Int = (estimatedItemSize / 2f - viewportHeight * anchorFraction).roundToInt()

/** Yükleniyor: cam kart içinde nabız atan iskelet satırlar. */
@Composable
internal fun LyricsLoadingState(strings: Strings) {
    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val pulse: Float
    if (reducedMotion || performanceMode) {
        pulse = 0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "lyrics_loading")
        pulse = transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_100),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lyrics_loading_pulse"
        ).value
    }
    val widths = listOf(0.92f, 0.74f, 0.86f, 0.58f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        LyricsGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = strings.get("loading_lyrics"),
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(22.dp))
            widths.forEachIndexed { index, fraction ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Color.White.copy(alpha = if (reducedMotion) 0.10f else 0.08f + pulse * 0.10f)
                        )
                )
                if (index != widths.lastIndex) Spacer(Modifier.height(13.dp))
            }
        }
    }
}

/** Hata / söz bulunamadı: cam kart, illüstrasyon ve iki yan yana eylem. */
@Composable
internal fun LyricsErrorState(
    message: String,
    strings: Strings,
    primaryColor: Color,
    onRetry: () -> Unit,
    onManualSearch: () -> Unit
) {
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 108.dp, bottom = 188.dp),
        contentAlignment = Alignment.Center
    ) {
        LyricsGlassCard(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateArt(
                    kind = EmptyArtKind.SEARCH,
                    size = 100.dp,
                    accent = primaryColor,
                    secondaryAccent = secondary
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.get("no_lyrics_found"),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(
                            Brush.horizontalGradient(listOf(primaryColor, secondary)),
                            RoundedCornerShape(16.dp)
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.get("retry"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onManualSearch,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.16f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.get("manual_search"),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun LyricsGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.035f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
            .padding(24.dp),
        content = content
    )
}

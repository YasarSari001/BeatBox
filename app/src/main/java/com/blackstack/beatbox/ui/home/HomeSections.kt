package com.blackstack.beatbox.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import com.blackstack.beatbox.audio.MoodMix
import com.blackstack.beatbox.audio.MoodMixType
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.ui.components.AlbumArtImage
import com.blackstack.beatbox.metadata.ArtistImage
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.ui.components.MusicVisualizer
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.ui.components.EmptyArtKind
import com.blackstack.beatbox.ui.components.EmptyStateArt
import com.blackstack.beatbox.ui.components.formatTime
import com.blackstack.beatbox.ui.components.rememberNavigationHaptic
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import com.blackstack.beatbox.ui.theme.LocalReducedMotion
import com.blackstack.beatbox.ui.theme.rememberPerformanceMode
import java.util.Calendar
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Selamlama
// ---------------------------------------------------------------------------

@Composable
internal fun HomeGreeting(
    strings: Strings,
    songCount: Int,
    playlistCount: Int,
    onShuffleAll: () -> Unit,
    listState: LazyListState
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = strings.get(greetingKeyForHour(hour))
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .graphicsLayer {
                val offset = if (listState.firstVisibleItemIndex == 0) {
                    listState.firstVisibleItemScrollOffset
                } else {
                    360
                }
                translationY = -offset * 0.10f
                alpha = (1f - offset / 720f).coerceIn(0.45f, 1f)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "NEURO",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.2.sp,
                color = primary.copy(alpha = 0.92f)
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = greeting,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = strings.get("home_subtitle"),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HomeCountPill("$songCount ${strings.get("songs")}")
                HomeCountPill("$playlistCount ${strings.get("playlists")}")
            }
        }

        Spacer(Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            primary.copy(alpha = 0.26f),
                            secondary.copy(alpha = 0.16f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                .clearAndSetSemantics {
                    contentDescription = strings.get("shuffle")
                    role = Role.Button
                    onClick {
                        onShuffleAll()
                        true
                    }
                }
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShuffleAll()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun HomeCountPill(text: String) {
    Text(
        text = text,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(percent = 50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

// ---------------------------------------------------------------------------
// Bölüm başlıkları ve raflar
// ---------------------------------------------------------------------------

// Bölümlere özel renkler; temanın ana renkleri yetmediğinde kullanılır.
private val HomeAccentGreen = Color(0xFF4ADE80)
private val HomeAccentBlue = Color(0xFF60A5FA)

@Composable
private fun HomeSectionHeader(
    icon: ImageVector,
    title: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Yumuşak gradyan: üstte daha doygun, altta saydam renk; ince kenarlık kutuya derinlik verir.
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.34f),
                            tint.copy(alpha = 0.08f)
                        )
                    )
                )
                .border(1.dp, tint.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(11.dp))
        // Uzun çeviriler tek satırda kalsın; sığmayan kısım "…" ile kısaltılsın.
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

/**
 * YouTube Music tarzı "Hızlı arama" (Speed Dial) kartlarını sıralar:
 * önce en sık dinlenen şarkılar, eşitlikte en son çalınanlar, ardından
 * favoriler ve en yeni eklenenler.
 */
internal fun buildSpeedDialSongs(
    allAudioList: List<AudioFile>,
    playCounts: Map<Long, Int>,
    lastPlayedMs: Map<Long, Long>,
    historyIds: List<Long>,
    favoriteIds: Set<String>,
    limit: Int = 27,
): List<AudioFile> {
    if (allAudioList.isEmpty() || limit <= 0) return emptyList()
    val historyRank = historyIds.withIndex().associate { (idx, id) -> id to idx }
    return allAudioList
        .sortedWith(
            compareByDescending<AudioFile> { playCounts[it.id] ?: 0 }
                .thenByDescending { lastPlayedMs[it.id] ?: 0L }
                .thenBy { historyRank[it.id] ?: Int.MAX_VALUE }
                .thenByDescending { if (favoriteIds.contains(it.id.toString())) 1 else 0 }
                .thenByDescending { it.dateAdded },
        )
        .take(limit)
}

/**
 * YouTube Music tarzı 3×3 (9 şarkılık) Hızlı arama kart bölümü.
 * 9'dan fazla şarkı varsa yatay kaydırılabilir sayfalar ve nokta göstergesi sunar.
 */
@Composable
internal fun HomeSpeedDialSection(
    songs: List<AudioFile>,
    currentAudioId: Long?,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    strings: Strings,
    onPlaySong: (AudioFile) -> Unit,
) {
    val pages = remember(songs) { songs.chunked(9) }
    if (pages.isEmpty()) return
    val primary = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            icon = Icons.Rounded.Bolt,
            title = strings.get("speed_dial"),
            tint = primary,
        )

        if (pages.size == 1) {
            SpeedDialGridPage(
                pageSongs = pages.first(),
                currentAudioId = currentAudioId,
                isPlaying = isPlaying,
                visualizerState = visualizerState,
                onPlaySong = onPlaySong,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        } else {
            val pagerState = rememberPagerState(pageCount = { pages.size })
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                SpeedDialGridPage(
                    pageSongs = pages[page],
                    currentAudioId = currentAudioId,
                    isPlaying = isPlaying,
                    visualizerState = visualizerState,
                    onPlaySong = onPlaySong,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDialGridPage(
    pageSongs: List<AudioFile>,
    currentAudioId: Long?,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    onPlaySong: (AudioFile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        pageSongs.chunked(3).forEach { rowSongs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowSongs.forEach { song ->
                    HomeSpeedDialCard(
                        song = song,
                        isCurrent = song.id == currentAudioId,
                        isPlaying = isPlaying && song.id == currentAudioId,
                        visualizerState = visualizerState,
                        onClick = { onPlaySong(song) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowSongs.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeSpeedDialCard(
    song: AudioFile,
    isCurrent: Boolean,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.95f else 1f,
        animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
        label = "home_speed_dial_press",
    )
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(
                width = if (isCurrent) 1.8.dp else 0.8.dp,
                color = if (isCurrent) primary else Color.White.copy(alpha = 0.12f),
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    tapHaptic()
                    onClick()
                },
            ),
    ) {
        AlbumArtImage(
            a = song,
            modifier = Modifier.fillMaxSize(),
            isHQ = true,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.82f),
                        ),
                    ),
                ),
        )
        if (isCurrent && isPlaying) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                MusicVisualizer(
                    isPlaying = true,
                    state = visualizerState,
                    modifier = Modifier.height(12.dp),
                )
            }
        }
        Text(
            text = song.title,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 13.5.sp,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 7.dp),
        )
    }
}

@Composable
internal fun HomeForYouSection(
    songs: List<AudioFile>,
    currentAudioId: Long?,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    strings: Strings,
    onPlaySong: (AudioFile) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            title = strings.get("for_you"),
            tint = MaterialTheme.colorScheme.primary
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                val visibleState = remember(song.id) { MutableTransitionState(false) }
                LaunchedEffect(song.id) {
                    delay((index.coerceAtMost(6) * BeatBoxMotion.Stagger).toLong())
                    visibleState.targetState = true
                }
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter = expandVertically(animationSpec = tween(340)) +
                        fadeIn(animationSpec = tween(340)),
                    exit = shrinkVertically(animationSpec = tween(220)) +
                        fadeOut(animationSpec = tween(220))
                ) {
                    HomeTopSongCard(
                        song = song,
                        rank = index + 1,
                        isCurrent = song.id == currentAudioId,
                        isPlaying = isPlaying,
                        visualizerState = visualizerState,
                        onClick = { onPlaySong(song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTopSongCard(
    song: AudioFile,
    rank: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.955f else 1f,
        animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
        label = "home_top_song_press"
    )
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .width(142.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.35f),
                spotColor = primary.copy(alpha = 0.28f)
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    tapHaptic()
                    onClick()
                }
            )
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
        ) {
            AlbumArtImage(song, Modifier.fillMaxSize(), isHQ = true)
            if (isCurrent && isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center
                ) {
                    MusicVisualizer(
                        isPlaying = true,
                        state = visualizerState,
                        modifier = Modifier.height(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "#$rank",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = song.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isCurrent) primary else onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            fontSize = 11.sp,
            color = onSurface.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** "Yeniden dinleyin" rafında gösterilen albüm grubu. */
internal data class HomeAlbumShelfItem(
    val key: String,
    val title: String,
    val artist: String,
    /** Raf kartında kullanılan kapak (kapaklı şarkı varsa o). */
    val coverSong: AudioFile,
    val songs: List<AudioFile>
)

@Composable
internal fun HomeListenAgainSection(
    albums: List<HomeAlbumShelfItem>,
    currentAudioId: Long?,
    strings: Strings,
    onPlayAlbum: (List<AudioFile>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            icon = Icons.Rounded.Replay,
            title = strings.get("listen_again"),
            tint = MaterialTheme.colorScheme.secondary
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(albums, key = { it.key }) { album ->
                HomeAlbumCard(
                    album = album,
                    isCurrent = currentAudioId != null && album.songs.any { it.id == currentAudioId },
                    countLabel = "${album.songs.size} ${strings.get("songs")}",
                    onClick = { onPlayAlbum(album.songs) }
                )
            }
        }
    }
}

@Composable
private fun HomeAlbumCard(
    album: HomeAlbumShelfItem,
    isCurrent: Boolean,
    countLabel: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.955f else 1f,
        animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
        label = "home_album_press"
    )
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .width(150.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.32f),
                spotColor = primary.copy(alpha = 0.22f)
            )
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    tapHaptic()
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
        ) {
            AlbumArtImage(album.coverSong, Modifier.fillMaxSize(), isHQ = true)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = countLabel,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isCurrent) primary else onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = album.artist,
            fontSize = 11.sp,
            color = onSurface.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** "Kaldığın yerden devam" kartında gösterilen yarıda bırakılmış şarkı. */
internal data class HomeResumePoint(
    val song: AudioFile,
    /** Kaydedilmiş çalma konumu (ms). */
    val positionMs: Long
)

/**
 * Sayfanın en üstündeki "kaldığın yerden devam" kartı.
 *
 * Kapak, ilerleme halkası ve tek dokunuşla devam sunar. Konum ve şarkı,
 * mevcut tercih dosyasındaki kayıttan gelir; yeni bir veri modeli yoktur.
 */
@Composable
internal fun HomeResumeCard(
    point: HomeResumePoint,
    strings: Strings,
    /** Şarkı hâlâ oynatıcıda yüklüyse canlı konum veren lambda. */
    liveProgress: (() -> Float)?,
    isPlaying: Boolean,
    onResume: () -> Unit
) {
    val song = point.song
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val performanceMode = rememberPerformanceMode()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.975f else 1f,
        animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
        label = "home_resume_press"
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(24.dp)

    val duration = song.duration.coerceAtLeast(1L)

    // Şarkı yüklüyken (duraklatılmış olsa da) konum canlı okunur; tercihlere
    // yazılan değer 5 saniyelik dilimden eski kalabilir.
    var liveFraction by remember(song.id) { mutableFloatStateOf(-1f) }
    LaunchedEffect(song.id, liveProgress, isPlaying) {
        val live = liveProgress ?: return@LaunchedEffect
        while (true) {
            liveFraction = live().coerceIn(0f, 1f)
            delay(if (isPlaying) 800 else 2_000)
        }
    }
    val fraction = if (liveFraction >= 0f) {
        liveFraction
    } else {
        (point.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    }
    val shownPosition = if (liveFraction >= 0f) {
        (liveFraction * duration).toLong()
    } else {
        point.positionMs
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (reducedMotion || performanceMode) tween(0) else tween(700),
        label = "home_resume_ring"
    )
    val trackColor = Color.White.copy(alpha = 0.18f)
    val label = strings.get("continue_listening")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        primary.copy(alpha = 0.20f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.18f),
                        primary.copy(alpha = 0.22f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onResume()
            }
            .clearAndSetSemantics {
                contentDescription = "$label: ${song.title}"
                role = Role.Button
                onClick {
                    onResume()
                    true
                }
            }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Kapak, ilerleme halkasının içinde durur.
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val strokeWidth = 3.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                if (animatedFraction > 0f) {
                    drawArc(
                        brush = Brush.linearGradient(listOf(primary, secondary)),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            ) {
                AlbumArtImage(song, Modifier.fillMaxSize(), isHQ = true)
            }
        }

        Spacer(Modifier.width(14.dp))

        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp,
                color = primary.copy(alpha = 0.95f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = song.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${formatTime(shownPosition)} / ${formatTime(song.duration)}",
                fontSize = 11.sp,
                color = onSurface.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(primary, secondary.copy(alpha = 0.90f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun HomeRecentlyPlayedSection(
    songs: List<AudioFile>,
    currentAudioId: Long?,
    strings: Strings,
    onPlaySong: (AudioFile) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            icon = Icons.Rounded.History,
            title = strings.get("recently_played"),
            tint = MaterialTheme.colorScheme.tertiary
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(songs, key = { it.id }) { song ->
                HomeWideSongCard(
                    song = song,
                    isCurrent = song.id == currentAudioId,
                    onClick = { onPlaySong(song) }
                )
            }
        }
    }
}

@Composable
private fun HomeWideSongCard(
    song: AudioFile,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.965f else 1f,
        animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
        label = "home_recent_press"
    )
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .width(236.dp)
            .height(68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.26f),
                spotColor = primary.copy(alpha = 0.16f)
            )
            .clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, Color.White.copy(alpha = 0.075f), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    tapHaptic()
                    onClick()
                }
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtImage(
            a = song,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp)),
            isHQ = true
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) primary else onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                fontSize = 10.5.sp,
                color = onSurface.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = primary.copy(alpha = 0.78f),
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
internal fun HomeRecentlyAddedSection(
    songs: List<AudioFile>,
    currentAudioId: Long?,
    strings: Strings,
    onPlaySong: (AudioFile) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            icon = Icons.Rounded.NewReleases,
            title = strings.get("recently_added"),
            tint = HomeAccentGreen
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            songs.chunked(2).forEach { rowSongs ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowSongs.forEach { song ->
                        HomeAddedCard(
                            song = song,
                            isCurrent = song.id == currentAudioId,
                            onClick = { onPlaySong(song) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowSongs.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeAddedCard(
    song: AudioFile,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
        label = "home_added_press"
    )
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .height(68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.24f),
                spotColor = primary.copy(alpha = 0.14f)
            )
            .clip(shape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(1.dp, Color.White.copy(alpha = 0.075f), shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    tapHaptic()
                    onClick()
                }
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArtImage(
            a = song,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp)),
            isHQ = true
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) primary else onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = song.artist,
                fontSize = 10.5.sp,
                color = onSurface.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(primary)
            )
        }
    }
}

@Composable
internal fun HomeArtistsSection(
    artists: List<Map.Entry<String, List<AudioFile>>>,
    strings: Strings,
    onPlayArtist: (List<AudioFile>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            icon = Icons.Rounded.Person,
            title = strings.get("artist"),
            tint = HomeAccentBlue
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(artists, key = { it.key }) { entry ->
                HomeArtistBubble(
                    artistName = entry.key,
                    songCount = entry.value.size,
                    strings = strings,
                    onClick = { onPlayArtist(entry.value) }
                )
            }
        }
    }
}

@Composable
private fun HomeArtistBubble(
    artistName: String,
    songCount: Int,
    strings: Strings,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val tapHaptic = rememberNavigationHaptic()
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.95f else 1f,
        animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
        label = "home_artist_press"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier
            .width(88.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    tapHaptic()
                    onClick()
                }
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = primary.copy(alpha = 0.40f),
                    spotColor = secondary.copy(alpha = 0.30f)
                )
                .clip(CircleShape)
                .background(Brush.sweepGradient(listOf(primary, secondary, tertiary, primary)))
                .padding(2.5.dp)
                .clip(CircleShape)
        ) {
            ArtistImage(
                artistName = artistName,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .clearAndSetSemantics { },
                isHQ = false
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = artistName,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "$songCount ${strings.get("songs")}",
            fontSize = 10.sp,
            color = onSurface.copy(alpha = 0.55f),
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun HomeListeningStat(
    totalMinutes: Long,
    strings: Strings
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        primary.copy(alpha = 0.16f),
                        secondary.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.04f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = strings.get("total_listen"),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$totalMinutes ${strings.get("minutes")}",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun HomeEmptyLibrary(strings: Strings) {
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EmptyStateArt(
            kind = EmptyArtKind.MUSIC,
            size = 116.dp
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = strings.get("empty_library"),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
            textAlign = TextAlign.Center
        )
    }
}

// ---------------------------------------------------------------------------
// Offline AI DJ Mood & BPM Auto-Mixes
// ---------------------------------------------------------------------------

internal fun moodTitleKey(type: MoodMixType): String = when (type) {
    MoodMixType.FOCUS -> "mood_focus"
    MoodMixType.WORKOUT -> "mood_workout"
    MoodMixType.NIGHT_CHILL -> "mood_night_chill"
    MoodMixType.ENERGY_BOOST -> "mood_energy_boost"
}

internal fun moodDescKey(type: MoodMixType): String = when (type) {
    MoodMixType.FOCUS -> "mood_focus_desc"
    MoodMixType.WORKOUT -> "mood_workout_desc"
    MoodMixType.NIGHT_CHILL -> "mood_night_chill_desc"
    MoodMixType.ENERGY_BOOST -> "mood_energy_boost_desc"
}

@Composable
internal fun HomeAiDjMixesSection(
    mixes: List<MoodMix<AudioFile>>,
    strings: Strings,
    onPlayMix: (MoodMix<AudioFile>) -> Unit,
) {
    if (mixes.isEmpty()) return
    val primary = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            icon = Icons.Rounded.AutoAwesome,
            title = strings.get("ai_dj_mixes"),
            tint = primary,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(mixes, key = { "ai_dj_${it.type.name}" }) { mix ->
                val (startColor, endColor, icon) = when (mix.type) {
                    MoodMixType.FOCUS -> Triple(Color(0xFF1D4ED8), Color(0xFF0891B2), Icons.Rounded.SelfImprovement)
                    MoodMixType.WORKOUT -> Triple(Color(0xFFEA580C), Color(0xFFDC2626), Icons.Rounded.DirectionsRun)
                    MoodMixType.NIGHT_CHILL -> Triple(Color(0xFF4C1D95), Color(0xFF1E1B4B), Icons.Rounded.Nightlight)
                    MoodMixType.ENERGY_BOOST -> Triple(Color(0xFFD97706), Color(0xFFDB2777), Icons.Rounded.Bolt)
                }
                val shape = RoundedCornerShape(22.dp)
                val interaction = remember { MutableInteractionSource() }
                val tapHaptic = rememberNavigationHaptic()
                val pressed by interaction.collectIsPressedAsState()
                val reducedMotion = LocalReducedMotion.current
                val scale by animateFloatAsState(
                    targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
                    animationSpec = if (reducedMotion) tween(0) else BeatBoxMotion.Snappy,
                    label = "ai_dj_card_press",
                )
                Box(
                    modifier = Modifier
                        .width(214.dp)
                        .height(132.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(shape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(startColor.copy(alpha = 0.92f), endColor.copy(alpha = 0.88f)),
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.2f), shape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = {
                                tapHaptic()
                                onPlayMix(mix)
                            },
                        )
                        .padding(14.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(84.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 14.dp, y = 14.dp),
                    )
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            if (mix.isRecommendedNow) {
                                Text(
                                    text = strings.get("ai_dj_recommended"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(Color.Black.copy(alpha = 0.34f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = strings.get(moodTitleKey(mix.type)),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = strings.get(moodDescKey(mix.type)),
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.get("mood_mix_tracks_bpm")
                                        .format(mix.tracks.size, mix.averageBpm),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.92f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = strings.get("play"),
                                    tint = startColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

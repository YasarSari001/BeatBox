package com.blackstack.beatbox.ui.home

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Playlist
import com.blackstack.beatbox.ui.components.VisualizerState
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.groupSongsByArtist
import com.blackstack.beatbox.ui.components.PullToRefresh
import com.blackstack.beatbox.ui.theme.entranceAnimation
import com.blackstack.beatbox.ui.theme.scrollMotionBlur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/**
 * Ana sayfa: selamlama, devam eden çalma sahnesi ve kişisel raflar.
 *
 * Ekran yalnızca sunum yapar. Çalma durumu, ilerleme ve gezinme eylemleri
 * [com.blackstack.beatbox.ui.components.BeatBoxTabContent] tarafından beslenir.
 */
@Composable
fun HomeScreen(
    allAudioList: List<AudioFile>,
    favoriteIds: Set<String>,
    playlists: List<Playlist>,
    currentAudioId: Long?,
    currentAudio: AudioFile?,
    isPlaying: Boolean,
    onPlaySong: (AudioFile) -> Unit,
    /** "Kaldığın yerden devam" kartı: şarkı ve kaydedilmiş konum (ms). */
    onResumeSong: (AudioFile, Int) -> Unit = { _, _ -> },
    onShuffleAll: () -> Unit,
    onPlayArtist: (List<AudioFile>) -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayPause: () -> Unit,
    progress: () -> Float,
    strings: Strings,
    ctx: Context,
    visualizerState: VisualizerState,
    /** Compact top bar görünürlüğü değişikliklerinde çağrılır. */
    onCompactBarVisibleChange: ((Boolean) -> Unit)? = null,
    /** Aşağı çekerek kitaplığı yenile. */
    onRefresh: () -> Unit = {},
    isRefreshing: Boolean = false
) {
    val prefs = remember(ctx) {
        ctx.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
    }
    val listState = rememberLazyListState()

    // Compact top bar görünürlüğü: LazyListState alanları snapshot ile
    // gözlemlenebilir. Selamlama 120 px'den fazla yukarı kaydığında veya
    // tamamen görünümden çıktığında çubuk görünür. Polling yok.
    LaunchedEffect(listState, onCompactBarVisibleChange) {
        snapshotFlow {
            listState.firstVisibleItemIndex > 0 ||
                listState.firstVisibleItemScrollOffset > 120
        }
            .distinctUntilChanged()
            .collect { visible -> onCompactBarVisibleChange?.invoke(visible) }
    }

    // Kitaplık etiket geçişi sırasında 25'lik parçalarla yenilenir. Rafları her
    // parçada ana iş parçacığında yeniden sıralamak kaydırmayı kilitler; bu
    // yüzden hesaplama arka planda yapılır ve parçalar kısa bir gecikmeyle
    // birleştirilir. Önceki sonuç, yeni sonuç hazır olana kadar korunur.
    val sections by produceState(
        initialValue = HomeSections.EMPTY,
        allAudioList,
        currentAudioId,
        strings,
        prefs
    ) {
        value = withContext(Dispatchers.Default) {
            delay(200)
            val stats = prefs.all
            val top = allAudioList
                .sortedWith(
                    compareByDescending<AudioFile> {
                        (stats["stats_count_${it.id}"] as? Number)?.toInt() ?: 0
                    }.thenByDescending { it.dateAdded }
                )
                .take(10)
            val recentlyAdded = allAudioList
                .sortedByDescending { it.dateAdded }
                .take(6)
            // Dinleme geçmişi en yeniden eskiye sıralıdır; "Yeniden dinleyin"
            // rafı aynı geçmişten albüm bazında gruplanır.
            val byId = allAudioList.associateBy { it.id }
            val history = run {
                prefs.getString("stats_history", "")
                    .orEmpty()
                    .split(',')
                    .asSequence()
                    .mapNotNull { it.trim().toLongOrNull() }
                    .mapNotNull { byId[it] }
                    .distinctBy { it.id }
                    .toList()
            }
            val recentlyPlayed = history.take(8)
            val listenAgain = history
                .groupBy { song ->
                    val album = song.albumName
                        ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                        ?: song.folderName
                    album.ifBlank { strings.get("unknown_album") }
                }
                .entries
                .take(8)
                .map { (album, historySongs) ->
                    val first = historySongs.first()
                    // Geçmişte yalnızca tek parça dinlenmiş olsa bile aynı albümün/klasörün
                    // diğer şarkılarını sıraya dahil et; böylece tek şarkıda takılıp durmaz.
                    val matchingAlbumSongs = allAudioList.filter { candidate ->
                        val key = candidate.albumName
                            ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                            ?: candidate.folderName
                        key.ifBlank { strings.get("unknown_album") } == album
                    }
                    val shelfSongs = (historySongs + matchingAlbumSongs).distinctBy { it.id }
                    HomeAlbumShelfItem(
                        key = album,
                        title = album,
                        artist = first.albumArtist
                            ?.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                            ?: first.artist,
                        coverSong = shelfSongs.maxByOrNull { it.artworkPath != null } ?: first,
                        songs = shelfSongs
                    )
                }
            // "Kaldığın yerden devam": oynatıcının kaydettiği son konum.
            // Yalnızca gerçekten yarıda kalmış şarkılar gösterilir; başlangıca
            // veya bitişe çok yakın konumlar atlanır. Şarkı hâlâ oynatıcıda
            // yüklüyse (duraklatılmış) kart yine gösterilir; bu durumda hero
            // kartı gizlenir, böylece aynı şarkı iki kez görünmez.
            val resume = run {
                val savedId = prefs.getLong("resume_id", -1L)
                val savedPosition = prefs.getInt("resume_position", 0)
                val saved = byId[savedId] ?: return@run null
                val duration = saved.duration
                if (duration <= 0L) return@run null
                if (savedPosition < 5_000) return@run null
                if (savedPosition > duration - 10_000) return@run null
                HomeResumePoint(saved, savedPosition.toLong())
            }
            val artists = groupSongsByArtist(allAudioList, strings.get("unknown_artist"))
                .entries
                .sortedByDescending { it.value.size }
                .take(12)
            HomeSections(top, recentlyAdded, recentlyPlayed, listenAgain, artists, resume)
        }
    }
    val resume = sections.resume
    val topSongs = sections.topSongs
    val recentlyAdded = sections.recentlyAdded
    val recentlyPlayed = sections.recentlyPlayed
    val listenAgain = sections.listenAgain
    val artists = sections.artists

    val totalMinutes = remember(prefs, currentAudioId) {
        prefs.getLong("stats_total_minutes", 0L)
    }

    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().scrollMotionBlur(listState),
            contentPadding = PaddingValues(top = 8.dp, bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Kart ile hero aynı şarkıyı anlatıyorsa hero çizilmez; şarkı iki
            // kez görünmez. Şarkı yüklü ve duraklatılmışken kart burada kalır.
            val resumeIsCurrent = resume != null && currentAudio?.id == resume.song.id

            if (resume != null) {
                item(key = "resume") {
                    HomeResumeCard(
                        point = resume,
                        strings = strings,
                        liveProgress = if (resumeIsCurrent) progress else null,
                        isPlaying = resumeIsCurrent && isPlaying,
                        onResume = {
                            when {
                                // Yüklü ve duraklatılmış: tek dokunuş devam eder.
                                resumeIsCurrent && !isPlaying -> onPlayPause()
                                // Zaten çalıyor: kart oynatıcıyı açar.
                                resumeIsCurrent -> onOpenPlayer()
                                else -> onResumeSong(resume.song, resume.positionMs.toInt())
                            }
                        }
                    )
                }
            }

            item(key = "greeting") {
                HomeGreeting(
                    strings = strings,
                    songCount = allAudioList.size,
                    playlistCount = playlists.size,
                    onShuffleAll = onShuffleAll,
                    listState = listState
                )
            }

            if (!resumeIsCurrent) item(key = "hero") {
                HomeHero(
                    currentAudio = currentAudio,
                    isPlaying = isPlaying,
                    isFavorite = currentAudio?.let { favoriteIds.contains(it.id.toString()) } == true,
                    progress = progress,
                    onPlayPause = onPlayPause,
                    onOpenPlayer = onOpenPlayer,
                    onShuffleAll = onShuffleAll,
                    songCount = allAudioList.size,
                    strings = strings
                )
            }

            if (listenAgain.isNotEmpty()) {
                item(key = "listen_again") {
                    Box(Modifier.entranceAnimation(index = 1)) {
                        HomeListenAgainSection(
                            albums = listenAgain,
                            currentAudioId = currentAudioId,
                            strings = strings,
                            onPlayAlbum = onPlayArtist
                        )
                    }
                }
            }

            if (topSongs.isNotEmpty()) {
                item(key = "for_you") {
                    Box(Modifier.entranceAnimation(index = 2)) {
                        HomeForYouSection(
                            songs = topSongs,
                            currentAudioId = currentAudioId,
                            isPlaying = isPlaying,
                            visualizerState = visualizerState,
                            strings = strings,
                            onPlaySong = onPlaySong
                        )
                    }
                }
            }

            if (recentlyPlayed.size >= 2) {
                item(key = "recently_played") {
                    Box(Modifier.entranceAnimation(index = 3)) {
                        HomeRecentlyPlayedSection(
                            songs = recentlyPlayed,
                            currentAudioId = currentAudioId,
                            strings = strings,
                            onPlaySong = onPlaySong
                        )
                    }
                }
            }

            if (recentlyAdded.isNotEmpty()) {
                item(key = "recently_added") {
                    Box(Modifier.entranceAnimation(index = 4)) {
                        HomeRecentlyAddedSection(
                            songs = recentlyAdded,
                            currentAudioId = currentAudioId,
                            strings = strings,
                            onPlaySong = onPlaySong
                        )
                    }
                }
            }

            if (artists.isNotEmpty()) {
                item(key = "artists") {
                    HomeArtistsSection(
                        artists = artists,
                        strings = strings,
                        onPlayArtist = onPlayArtist
                    )
                }
            }

            if (totalMinutes > 0L) {
                item(key = "stats") {
                    HomeListeningStat(totalMinutes = totalMinutes, strings = strings)
                }
            }

            if (allAudioList.isEmpty()) {
                item(key = "empty") {
                    HomeEmptyLibrary(strings = strings)
                }
            }
        }
    }
}

/**
 * Saate göre selamlama anahtarını döndürür. Saf fonksiyon; birim testi vardır.
 */
internal fun greetingKeyForHour(hour: Int): String = when (hour) {
    in 5..11 -> "good_morning"
    in 12..17 -> "good_afternoon"
    else -> "good_evening"
}

/** Ana sayfa raflarının arka planda hesaplanmış hali. */
private data class HomeSections(
    val topSongs: List<AudioFile>,
    val recentlyAdded: List<AudioFile>,
    val recentlyPlayed: List<AudioFile>,
    val listenAgain: List<HomeAlbumShelfItem>,
    val artists: List<Map.Entry<String, List<AudioFile>>>,
    val resume: HomeResumePoint? = null
) {
    companion object {
        val EMPTY = HomeSections(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), null)
    }
}

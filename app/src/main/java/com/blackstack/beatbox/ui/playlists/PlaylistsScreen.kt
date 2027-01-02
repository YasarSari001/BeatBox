package com.blackstack.beatbox.ui.playlists

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.blackstack.beatbox.audio.MoodMixEngine
import com.blackstack.beatbox.audio.MoodMixInput
import com.blackstack.beatbox.audio.TrackAudioFeatures
import com.blackstack.beatbox.library.LibraryInsights
import com.blackstack.beatbox.library.SmartPlaylistRulesStore
import com.blackstack.beatbox.library.SongAudioFeaturesStore
import com.blackstack.beatbox.ui.home.moodTitleKey
import java.util.Calendar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blackstack.beatbox.AudioFile
import com.blackstack.beatbox.Playlist
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.groupSongsByArtist
import com.blackstack.beatbox.library.M3uAndroidHelper
import com.blackstack.beatbox.ui.components.PullToRefresh
import com.blackstack.beatbox.ui.dialogs.DeletePlaylistDialog
import com.blackstack.beatbox.ui.theme.scrollMotionBlur
import kotlinx.coroutines.launch

/**
 * Çalma listeleri sekmesi.
 *
 * Akıllı favoriler, sanatçı listeleri ve kullanıcı listeleri tek bir editorial
 * hiyerarşide sunulur. Liste değişiklikleri [onPlaylistsChange] ile yukarı
 * bildirilir; ekran kalıcı veri yazmaz.
 */
@Composable
fun PlaylistsScreen(
    allAudioList: List<AudioFile>,
    favoriteIds: Set<String>,
    ratings: Map<Long, Int> = emptyMap(),
    playlists: List<Playlist>,
    strings: Strings,
    ctx: Context,
    onPlaylistOpen: (Playlist) -> Unit,
    onPlaylistDelete: (Playlist) -> Unit,
    onPlaylistEdit: (Playlist) -> Unit,
    onPlaylistsChange: (List<Playlist>) -> Unit,
    onCreatePlaylist: () -> Unit,
    onRefresh: () -> Unit = {},
    isRefreshing: Boolean = false
) {
    val artistGroups = remember(allAudioList, strings) {
        groupSongsByArtist(allAudioList, strings.get("unknown_artist"))
    }
    val songsById = remember(allAudioList) { allAudioList.associateBy { it.id } }
    val favoriteSongs = remember(allAudioList, favoriteIds) {
        allAudioList.filter { favoriteIds.contains(it.id.toString()) }
    }
    // Beş yıldız verilen şarkılar akıllı liste olarak sunulur.
    val topRatedSongs = remember(allAudioList, ratings) {
        allAudioList.filter { (ratings[it.id] ?: 0) >= 5 }
    }
    val userPlaylists = remember(playlists) { playlists.filter { !it.isArtistPlaylist } }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    val prefs = remember(ctx) { ctx.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE) }
    var smartRules by remember(prefs) { mutableStateOf(SmartPlaylistRulesStore.load(prefs)) }
    var showSmartRuleDialog by remember { mutableStateOf(false) }
    val moodMixes = remember(allAudioList, favoriteIds, prefs) {
        val features = SongAudioFeaturesStore.loadAll(ctx)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val inputs = allAudioList.map { song ->
            MoodMixInput(
                item = song,
                title = song.title,
                artist = song.artist,
                album = song.albumName.orEmpty(),
                folderName = song.folderName,
                durationMs = song.duration,
                playCount = prefs.getInt("stats_count_${song.id}", 0),
                isFavorite = favoriteIds.contains(song.id.toString()),
                features = features[song.id] ?: TrackAudioFeatures(),
            )
        }
        MoodMixEngine.buildMixes(inputs, hourOfDay = hour)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val importM3uLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = M3uAndroidHelper.importFromUri(ctx, uri, allAudioList)
                when {
                    imported == null -> Toast.makeText(ctx, strings.get("m3u_failed"), Toast.LENGTH_SHORT).show()
                    imported.songIds.isEmpty() -> Toast.makeText(ctx, strings.get("m3u_no_matches"), Toast.LENGTH_SHORT).show()
                    else -> {
                        onPlaylistsChange(playlists + imported)
                        Toast.makeText(
                            ctx,
                            strings.get("m3u_imported_count").replace("%d", imported.songIds.size.toString()),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    val heroSongs = remember(userPlaylists, playlists, allAudioList) {
        val first = (userPlaylists + playlists).firstOrNull { it.songIds.isNotEmpty() }
        val cover = first?.songIds?.mapNotNull { songsById[it] }.orEmpty()
        if (cover.isNotEmpty()) cover.take(4) else allAudioList.take(4)
    }

    fun createAllArtistPlaylists() {
        var addedCount = 0
        val mutablePlaylists = playlists.toMutableList()
        for ((artistName, artistSongs) in artistGroups) {
            val exists = mutablePlaylists.any {
                it.isArtistPlaylist && it.artistName.equals(artistName, true)
            }
            if (artistSongs.isNotEmpty() && !exists) {
                mutablePlaylists.add(
                    Playlist(
                        name = "${strings.get("artist")}: $artistName",
                        songIds = artistSongs.map { it.id }.toMutableList(),
                        isArtistPlaylist = true,
                        artistName = artistName
                    )
                )
                addedCount++
            }
        }
        if (addedCount > 0) {
            onPlaylistsChange(mutablePlaylists)
            Toast.makeText(ctx, strings.get("artist_playlists_created"), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(ctx, strings.get("all_artist_playlists_exist"), Toast.LENGTH_SHORT).show()
        }
    }

    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().scrollMotionBlur(listState),
            contentPadding = PaddingValues(top = 8.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item(key = "playlists_hero") {
                PlaylistsHero(
                    songCount = allAudioList.size,
                    artistCount = artistGroups.size,
                    coverSongs = heroSongs,
                    strings = strings
                )
            }

            item(key = "smart_header") {
                PlaylistSectionHeader(
                    title = strings.get("smart_lists"),
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            item(key = "smart_favorites") {
                SmartFavoritesCard(
                    songCount = favoriteSongs.size,
                    strings = strings,
                    onClick = {
                        if (favoriteSongs.isNotEmpty()) {
                            onPlaylistOpen(
                                Playlist(
                                    name = strings.get("favorites"),
                                    isSmart = true,
                                    songIds = favoriteSongs.map { it.id }.toMutableList()
                                )
                            )
                        } else {
                            Toast.makeText(ctx, strings.get("empty_playlists"), Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            item(key = "smart_top_rated") {
                SmartTopRatedCard(
                    songCount = topRatedSongs.size,
                    strings = strings,
                    onClick = {
                        if (topRatedSongs.isNotEmpty()) {
                            onPlaylistOpen(
                                Playlist(
                                    name = strings.get("top_rated"),
                                    isSmart = true,
                                    songIds = topRatedSongs.map { it.id }.toMutableList()
                                )
                            )
                        } else {
                            Toast.makeText(ctx, strings.get("empty_playlists"), Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            if (moodMixes.isNotEmpty()) {
                item(key = "ai_dj_smart_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(moodMixes, key = { "pl_mood_${it.type.name}" }) { mix ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier.clickable {
                                    onPlaylistOpen(
                                        Playlist(
                                            name = "${strings.get("ai_dj_mixes")}: ${strings.get(moodTitleKey(mix.type))}",
                                            isSmart = true,
                                            songIds = mix.tracks.map { it.id }.toMutableList(),
                                        )
                                    )
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = strings.get(moodTitleKey(mix.type)),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = strings.get("mood_mix_tracks_bpm").format(mix.tracks.size, mix.averageBpm),
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(smartRules, key = { "smart-rule-${it.id}" }) { rule ->
                val matching = remember(rule, allAudioList, ratings, prefs) {
                    val nowSec = System.currentTimeMillis() / 1000L
                    LibraryInsights.filterByRule(
                        rule = rule,
                        items = allAudioList,
                        ratingOf = { ratings[it.id] ?: 0 },
                        durationMsOf = { it.duration },
                        dateAddedSecOf = { it.dateAdded },
                        playCountOf = { prefs.getInt("stats_count_${it.id}", 0) },
                        nowEpochSec = nowSec,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clickable {
                            if (matching.isNotEmpty()) {
                                onPlaylistOpen(
                                    Playlist(
                                        name = rule.name,
                                        isSmart = true,
                                        songIds = matching.map { it.id }.toMutableList()
                                    )
                                )
                            } else {
                                Toast.makeText(ctx, strings.get("empty_playlists"), Toast.LENGTH_SHORT).show()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(rule.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "${matching.size} ${strings.get("songs")}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            )
                        }
                        IconButton(
                            onClick = {
                                val updated = smartRules.filterNot { it.id == rule.id }
                                smartRules = updated
                                SmartPlaylistRulesStore.save(prefs, updated)
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = strings.get("delete"),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            item(key = "smart_rule_create") {
                OutlinedButton(
                    onClick = { showSmartRuleDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.get("smart_rule_new"))
                }
            }

            if (artistGroups.isNotEmpty()) {
                item(key = "artists_header") {
                    PlaylistSectionHeader(
                        title = strings.get("artist_playlists"),
                        count = artistGroups.size,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }

                item(key = "artists_row") {
                    LazyRow(
                        // Sağdaki FAB'ın son halkayı örtmemesi için satır sonunda
                        // FAB genişliği kadar boşluk bırak.
                        contentPadding = PaddingValues(start = 20.dp, end = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(artistGroups.entries.toList(), key = { it.key }) { entry ->
                            ArtistPlaylistCard(
                                artistName = entry.key,
                                songCount = entry.value.size,
                                strings = strings,
                                onClick = {
                                    val existing = playlists.find {
                                        it.isArtistPlaylist && it.artistName.equals(entry.key, true)
                                    }
                                    if (existing != null) {
                                        onPlaylistOpen(existing)
                                    } else {
                                        val newPlaylist = Playlist(
                                            name = "${strings.get("artist")}: ${entry.key}",
                                            songIds = entry.value.map { it.id }.toMutableList(),
                                            isArtistPlaylist = true,
                                            artistName = entry.key
                                        )
                                        onPlaylistsChange(playlists + newPlaylist)
                                        onPlaylistOpen(newPlaylist)
                                    }
                                }
                            )
                        }
                    }
                }

                item(key = "artists_create_all") {
                    CreateAllArtistPlaylistsRow(
                        artistCount = artistGroups.size,
                        strings = strings,
                        onClick = { createAllArtistPlaylists() }
                    )
                }
            }

            item(key = "your_playlists_header") {
                PlaylistSectionHeader(
                    title = strings.get("your_playlists"),
                    count = userPlaylists.size,
                    modifier = Modifier.padding(top = 18.dp)
                )
            }

            item(key = "import_m3u") {
                OutlinedButton(
                    onClick = { importM3uLauncher.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.get("m3u_import"))
                }
            }

            if (userPlaylists.isEmpty()) {
                item(key = "playlists_empty") {
                    EmptyPlaylists(
                        strings = strings,
                        onCreatePlaylist = onCreatePlaylist
                    )
                }
            } else {
                items(userPlaylists, key = { it.id }) { playlist ->
                    val coverSongs = remember(playlist.songIds, songsById) {
                        playlist.songIds.mapNotNull { songsById[it] }
                    }
                    PlaylistCard(
                        playlist = playlist,
                        coverSongs = coverSongs,
                        strings = strings,
                        onClick = { onPlaylistOpen(playlist) },
                        onEdit = { onPlaylistEdit(playlist) },
                        onDelete = { playlistToDelete = playlist }
                    )
                }
            }
        }
    }

    if (showSmartRuleDialog) {
        SmartRuleDialog(
            strings = strings,
            onSave = { newRule ->
                val updated = smartRules + newRule
                smartRules = updated
                SmartPlaylistRulesStore.save(prefs, updated)
            },
            onDismiss = { showSmartRuleDialog = false },
        )
    }

    playlistToDelete?.let { playlist ->
        DeletePlaylistDialog(
            strings = strings,
            playlist = playlist,
            onConfirm = {
                onPlaylistDelete(playlist)
                playlistToDelete = null
            },
            onDismiss = { playlistToDelete = null }
        )
    }
}

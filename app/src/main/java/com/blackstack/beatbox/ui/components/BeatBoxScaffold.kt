package com.blackstack.beatbox.ui.components

import com.blackstack.beatbox.*
import com.blackstack.beatbox.ui.theme.BeatBoxMotion
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Uygulamanın üst çubuğu, alt navigasyonu, mini oynatıcısı ve FAB'ı.
 *
 * Görsel yapı önceki `BeatBoxApp` gövdesiyle birebir aynıdır; yalnızca durum
 * ve eylemler parametre olarak dışarıdan verilir. [content] Scaffold'un içerik
 * alanını (izin ekranı, sekmeler) alır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeatBoxScaffold(
    player: MainActivity,
    strings: Strings,
    ctx: Context,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortOption: SortOption,
    onSortOptionChange: (SortOption) -> Unit,
    speechLauncher: ActivityResultLauncher<Intent>,
    tempoViz: Boolean,
    isPlaying: Boolean,
    visualizerState: VisualizerState,
    userProfile: UserProfile,
    avatarIcons: List<ImageVector>,
    currentAudio: AudioFile?,
    showPlayer: Boolean,
    showFab: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onOpenPlayer: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenEQ: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onProfileClick: () -> Unit,
    onOpenSettings: () -> Unit,
    isHomeSearchActive: Boolean = false,
    onToggleHomeSearch: () -> Unit = {},
    onOpenListenTogether: () -> Unit = {},
    listenTogetherActive: Boolean = false,
    listenTogetherCount: Int = 0,
    /** Ana sayfada (sekme 0) üst çubuk şeffaf/glass olsun; içerik altından kayar. */
    transparentTopBar: Boolean = false,
    /** Compact üst çubuk görünürlüğü (parallax sonrası). */
    showCompactTopBar: Boolean = false,
    onCompactProfileClick: () -> Unit = {},
    onCompactSettingsClick: () -> Unit = {},
    /** Mini oynatıcı kapağının kök penceredeki konumu (hero morph için). */
    onMiniArtBoundsChange: (Rect?) -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    var showSortMenu by remember { mutableStateOf(false) }
    val searchPrefs = remember(ctx) { ctx.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE) }
    var searchHistory by remember { mutableStateOf(SearchHistory.load(searchPrefs)) }
    var searchFocused by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val showSearchBar = selectedTab == 2 || (selectedTab == 0 && isHomeSearchActive)
    val navItems = remember(strings.lang) {
        listOf(
            BeatBoxNavItem(
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Rounded.Home,
                label = strings.get("home")
            ),
            BeatBoxNavItem(
                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                selectedIcon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = strings.get("playlists_short")
            ),
            BeatBoxNavItem(
                icon = Icons.Outlined.LibraryMusic,
                selectedIcon = Icons.Rounded.LibraryMusic,
                label = strings.get("library")
            )
        )
    }
    LaunchedEffect(isHomeSearchActive, selectedTab) {
        if (selectedTab == 0 && isHomeSearchActive) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }
    // Boş metinle odaktan çıkmak da tamamlanmış bir arama sayılır.
    val rememberSearch: (String) -> Unit = { query ->
        val clean = query.trim()
        if (clean.isNotEmpty()) {
            SearchHistory.add(searchPrefs, clean)
            searchHistory = SearchHistory.load(searchPrefs)
        }
    }
    val onSearchIconClick: () -> Unit = {
        when (selectedTab) {
            0 -> onToggleHomeSearch()
            1 -> onTabSelected(2)
            else -> runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 540.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isLandscape) {
                BeatBoxNavigationRail(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    items = navItems,
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                containerColor = Color.Transparent,
                topBar = {
                    Column(
                        Modifier
                            .statusBarsPadding()
                            .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier)
                    ) {
                        // Tek yuva: kaydırılmadığında oval çubuk, kaydırıldığında
                        // compact pill. Yükseklik sabit olduğu için içerik zıplamaz.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(if (isLandscape) 68.dp else 80.dp)
                                .padding(horizontal = 16.dp, vertical = if (isLandscape) 4.dp else 8.dp)
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !showCompactTopBar,
                                enter = fadeIn(animationSpec = BeatBoxMotion.expressive()),
                                exit = fadeOut(animationSpec = BeatBoxMotion.Snappy),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isLandscape) 56.dp else 64.dp)
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary.copy(alpha = if (transparentTopBar) 0.15f else 0.35f),
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = if (transparentTopBar) 0.06f else 0.12f)
                                            )
                                        ),
                                        shape = RoundedCornerShape(32.dp)
                                    ),
                                shape = RoundedCornerShape(32.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (transparentTopBar) 0.25f else 0.85f),
                                shadowElevation = if (transparentTopBar) 4.dp else 12.dp,
                                tonalElevation = if (transparentTopBar) 1.dp else 4.dp
                            ) {
                            Row(
                                Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Left side - Search (replaces EQ on Home) and Sleep Timer
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val searchActiveNow = selectedTab == 0 && isHomeSearchActive
                                    IconButton(
                                        onClick = onSearchIconClick,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(if (searchActiveNow) 0.28f else 0.15f),
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            imageVector = if (searchActiveNow) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = strings.get(if (searchActiveNow) "search_close" else "search_hint"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = onOpenSleepTimer,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(0.15f),
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            Icons.Rounded.Nightlight,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                // Center - Visualizer
                                Box(
                                    Modifier.weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (tempoViz) {
                                        MusicVisualizer(isPlaying, visualizerState, modifier = Modifier.height(30.dp))
                                    }
                                }

                                // Right side - Profile ve Settings
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = onProfileClick,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                if (userProfile.isLoggedIn) MaterialTheme.colorScheme.primary.copy(0.25f) else MaterialTheme.colorScheme.primary.copy(0.15f),
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            avatarIcons.getOrElse(userProfile.avatarId) { Icons.Rounded.Person },
                                            contentDescription = strings.get("user_profile"),
                                            tint = if (userProfile.isLoggedIn) MaterialTheme.colorScheme.primary else Color.Gray,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(0.15f),
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            Icons.Rounded.Settings,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showCompactTopBar,
                                enter = fadeIn(animationSpec = BeatBoxMotion.expressive()),
                                exit = fadeOut(animationSpec = BeatBoxMotion.Snappy),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                CompactTopBar(
                                    strings = strings,
                                    userProfile = userProfile,
                                    avatarIcons = avatarIcons,
                                    onSearchClick = onSearchIconClick,
                                    onProfileClick = onCompactProfileClick,
                                    onSettingsClick = onCompactSettingsClick
                                )
                            }
                        }

                        // Live Listen Together Banner
                        if (listenTogetherActive) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF00E676).copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, Color(0xFF00E676).copy(alpha = 0.48f), RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenListenTogether),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF00E676)),
                                    )
                                    Icon(Icons.Rounded.Podcasts, null, tint = Color(0xFF00E676), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${strings.get("listen_together_live")} • ${strings.get("listen_together_title")}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "$listenTogetherCount",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF00E676),
                                    )
                                }
                            }
                        }

            // Sleep Timer Indicator - Below TopBar
            val countdownActive = player.isSleepTimerRunning &&
                (player.sleepTimerMinutes > 0 || player.sleepTimerSeconds > 0)
            if (countdownActive || player.sleepAfterCurrentSong) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(0.2f),
                                    MaterialTheme.colorScheme.primary.copy(0.1f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            RoundedCornerShape(16.dp)
                        )
                        .shadow(8.dp, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(0.2f))
                                    .shadow(4.dp, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Nightlight,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (countdownActive) {
                                        String.format(locale, "%02d:%02d", player.sleepTimerMinutes, player.sleepTimerSeconds)
                                    } else {
                                        strings.get("sleep_after_song_short")
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = if (countdownActive) {
                                        strings.get("sleep_timer_active")
                                    } else {
                                        strings.get("sleep_after_song_active")
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(0.6f)
                                )
                            }
                        }

                        IconButton(
                            onClick = { player.cancelSleepTimer() },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(0.15f))
                                .shadow(4.dp, CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Search bar for Library tab (tab 2) or Home when activated from top-left Search icon
            if (showSearchBar) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(searchFocusRequester)
                            .onFocusChanged { state ->
                                if (searchFocused && !state.isFocused) rememberSearch(searchQuery)
                                searchFocused = state.isFocused
                            },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { rememberSearch(searchQuery) }),
                        placeholder = { Text(strings.get("search_hint")) },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = strings.get("close"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.get("search_hint"))
                                        }
                                        speechLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(ctx, strings.get("voice_search_unsupported"), Toast.LENGTH_SHORT).show()
                                    }
                                }) {
                                    Icon(
                                        Icons.Rounded.Mic,
                                        contentDescription = strings.get("voice_search"),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(28.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(0.3f)
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    if (selectedTab == 2) {
                        Box {
                            IconButton(onClick = { showSortMenu = true }, modifier = Modifier.iconButtonShadow()) { Icon(Icons.AutoMirrored.Rounded.Sort, null, tint = MaterialTheme.colorScheme.onSurface) }
                            DropdownMenu(showSortMenu, { showSortMenu = false }) {
                                DropdownMenuItem(text = { Text(strings.get("sort_date")) }, onClick = { onSortOptionChange(SortOption.DATE); showSortMenu = false })
                                DropdownMenuItem(text = { Text(strings.get("sort_name")) }, onClick = { onSortOptionChange(SortOption.NAME); showSortMenu = false })
                            }
                        }
                    } else {
                        IconButton(
                            onClick = {
                                onSearchQueryChange("")
                                onToggleHomeSearch()
                            },
                            modifier = Modifier.iconButtonShadow()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.get("search_close"), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Son aramalar: yalnız arama alanı odaktayken ve metin boşken görünür.
            if (showSearchBar && searchFocused && searchQuery.isBlank() && searchHistory.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.get("search_history"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = strings.get("search_history_clear"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    SearchHistory.clear(searchPrefs)
                                    searchHistory = emptyList()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        searchHistory.forEach { query ->
                            Text(
                                text = query,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                    .clickable { onSearchQueryChange(query) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    },
    bottomBar = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding() // System navigation bar için padding
        ) {
            // Mini player yalnizca gercekten bir parca seciliyken gorunur.
            if (!showPlayer && currentAudio != null) {
                MiniPlayerBar(
                    strings = strings,
                    audio = currentAudio,
                    isPlaying = isPlaying,
                    progress = {
                        val duration = player.getDuration()
                        if (duration > 0) {
                            player.getCurrentPosition().toFloat() / duration
                        } else {
                            0f
                        }
                    },
                    onClick = onOpenPlayer,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrev = onPrev,
                    onSwipeUp = onOpenPlayer,
                    onArtBoundsChange = onMiniArtBoundsChange
                )
            }
            // Bottom Navigation Bar - Aurora Glass (portrait only; landscape uses left Navigation Rail)
            if (!isLandscape) {
                BeatBoxBottomBar(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    items = navItems,
                )
            }
        }
    },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showFab,
                enter = scaleIn(initialScale = 0.7f, animationSpec = BeatBoxMotion.Snappy) +
                    fadeIn(animationSpec = BeatBoxMotion.expressive()),
                exit = scaleOut(targetScale = 0.7f, animationSpec = BeatBoxMotion.Snappy) +
                    fadeOut(animationSpec = BeatBoxMotion.Snappy)
            ) {
                FloatingActionButton(
                    onClick = onCreatePlaylist,
                    containerColor = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fabShadow()
                ) {
                    Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        },
        content = content
    )
        }
    }
}

@Composable
private fun BeatBoxNavigationRail(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    items: List<BeatBoxNavItem>,
) {
    val primary = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
            .width(96.dp)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        primary.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.12f),
                    ),
                ),
                shape = RoundedCornerShape(28.dp),
            ),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.80f),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 12.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items.forEachIndexed { index, item ->
                val selected = selectedTab == index
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) primary.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable { onTabSelected(index) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = if (selected) primary else idle,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = item.label,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) primary else idle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// Hero yukarı kaydığında görünen kompakt çubuk. Geniş çubukla aynı
// genişlik, yükseklik ve cam görünümünü kullanır; geçişte çubuk yerinde
// kalır, yalnızca içeriği değişir.
@Composable
private fun CompactTopBar(
    strings: Strings,
    userProfile: UserProfile,
    avatarIcons: List<ImageVector>,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        primary.copy(alpha = 0.15f),
                        onSurface.copy(alpha = 0.06f)
                    )
                ),
                shape = RoundedCornerShape(32.dp)
            ),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        shadowElevation = 4.dp,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(44.dp)
                        .background(primary.copy(0.15f), CircleShape)
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = strings.get("search_hint"),
                        tint = primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = strings.get("app_name"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    color = onSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (userProfile.isLoggedIn) primary.copy(0.25f) else primary.copy(0.15f),
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = avatarIcons.getOrElse(userProfile.avatarId) { Icons.Rounded.Person },
                        contentDescription = strings.get("user_profile"),
                        tint = if (userProfile.isLoggedIn) primary else Color.Gray,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(primary.copy(0.15f), CircleShape)
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = strings.get("settings"),
                        tint = primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/*
 * BeatBox Project (C) 2026
 *
 * Metrolist'in entegrasyon ayarları ekranından (GPL-3.0) uyarlanmıştır.
 * Kaynak: app/src/main/kotlin/com/metrolist/music/ui/screens/settings/integrations/
 */

package com.blackstack.beatbox.ui.settings

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.integrations.ListenBrainzClient
import com.blackstack.beatbox.integrations.ListenBrainzSettings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilterChip
import com.blackstack.beatbox.lyrics.LyricsAnimationStyle
import com.blackstack.beatbox.lyrics.LyricsDatabase
import com.blackstack.beatbox.lyrics.LyricsPreferences
import com.blackstack.beatbox.lyrics.LyricsTextAlignment
import com.blackstack.beatbox.ui.components.iconButtonShadow
import com.blackstack.beatbox.ui.player.LyricsAnimationPreviewCard
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Entegrasyonlar sayfası.
 *
 * ListenBrainz scrobbling'i ve şarkı sözü sağlayıcı zincirini yönetir.
 * Discord/Last.fm gibi uygulama kimliği veya geliştirici anahtarı gerektiren
 * servisler bilinçli olarak yok; yalnızca burada yapılandırılabilen ve gerçekten
 * çalışan entegrasyonlar gösterilir.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IntegrationsScreen(
    strings: Strings,
    prefs: SharedPreferences,
    onBack: () -> Unit,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var token by remember { mutableStateOf(stringsToken(prefs)) }
    var enabled by remember { mutableStateOf(ListenBrainzSettings.load(prefs).enabled) }
    var nowPlaying by remember { mutableStateOf(ListenBrainzSettings.load(prefs).nowPlaying) }
    var lyricsPrefs by remember { mutableStateOf(LyricsPreferences.load(prefs)) }
    var providers by remember { mutableStateOf(lyricsPrefs.enabledProviders) }
    var showTokenDialog by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testSucceeded by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopAppBar(
            title = { Text(strings.get("integrations"), fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.iconButtonShadow()) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.get("back"),
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(androidx.compose.ui.graphics.Color.Transparent),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        ) {
            item {
                SettingsGroupCard(
                    title = strings.get("listenbrainz"),
                    headerIcon = Icons.Rounded.Hub,
                    accentColor = SettingsAccents.cobalt(),
                ) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.CloudUpload,
                        title = strings.get("listenbrainz_enabled"),
                        subtitle = strings.get("listenbrainz_desc"),
                        checked = enabled,
                        iconTint = SettingsAccents.cobalt(),
                        onCheckedChange = { value ->
                            enabled = value
                            ListenBrainzSettings.saveEnabled(prefs, value)
                            testResult = null
                        },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Key,
                        title = strings.get("listenbrainz_token"),
                        subtitle = if (token.isBlank()) {
                            strings.get("listenbrainz_token_missing")
                        } else {
                            "•••• " + token.takeLast(4)
                        },
                        value = if (token.isBlank()) strings.get("set") else strings.get("edit"),
                        showChevron = true,
                        iconTint = SettingsAccents.amber(),
                        onClick = { showTokenDialog = true },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Headphones,
                        title = strings.get("now_playing"),
                        checked = nowPlaying,
                        enabled = enabled,
                        iconTint = SettingsAccents.emerald(),
                        onCheckedChange = { value ->
                            nowPlaying = value
                            ListenBrainzSettings.saveNowPlaying(prefs, value)
                        },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = if (testSucceeded) Icons.Rounded.CheckCircle else Icons.Rounded.VerifiedUser,
                        title = strings.get("test_connection"),
                        subtitle = testResult,
                        enabled = !testing && token.isNotBlank(),
                        iconTint = if (testSucceeded) SettingsAccents.emerald() else SettingsAccents.teal(),
                        onClick = {
                            testing = true
                            testResult = null
                            scope.launch {
                                ListenBrainzClient.validateToken(token)
                                    .onSuccess { name ->
                                        testSucceeded = true
                                        testResult = strings.get("connected_as").replace("%s", name)
                                    }
                                    .onFailure { error ->
                                        testSucceeded = false
                                        testResult = strings.get("connection_failed")
                                            .replace("%s", error.message ?: "?")
                                    }
                                testing = false
                            }
                        },
                    )
                    if (testing) {
                        Spacer(Modifier.height(8.dp))
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(start = 72.dp, bottom = 12.dp)
                                .height(18.dp)
                        )
                    }
                }
            }
            item {
                SettingsGroupCard(
                    title = strings.get("lyrics_providers"),
                    headerIcon = Icons.Rounded.CloudQueue,
                    accentColor = SettingsAccents.violet(),
                ) {
                    Text(
                        text = strings.get("lyrics_provider_order_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = strings.get("lyrics_prefer_word_sync"),
                        subtitle = strings.get("lyrics_prefer_word_sync_desc"),
                        checked = lyricsPrefs.preferWordSynced,
                        iconTint = SettingsAccents.cyan(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(preferWordSynced = it)
                            LyricsPreferences.savePreferWordSynced(prefs, it)
                        },
                    )
                    val providerIcons = listOf(
                        Icons.Rounded.AutoAwesome to SettingsAccents.magenta(),
                        Icons.Rounded.MusicNote to SettingsAccents.violet(),
                        Icons.Rounded.LibraryMusic to SettingsAccents.amber(),
                        Icons.Rounded.Public to SettingsAccents.cyan(),
                        Icons.AutoMirrored.Rounded.QueueMusic to SettingsAccents.emerald(),
                        Icons.Rounded.Lyrics to SettingsAccents.cobalt(),
                        Icons.Rounded.CloudQueue to SettingsAccents.violet(),
                    )
                    lyricsPrefs.providerOrder.forEachIndexed { index, provider ->
                        val (providerIcon, providerTint) = providerIcons[index % providerIcons.size]
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Icon(providerIcon, null, tint = providerTint, modifier = Modifier.size(20.dp))
                            androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
                            Text(
                                text = "${index + 1}. $provider",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = lyricsPrefs.providerOrder.toMutableList()
                                        mutable[index] = mutable[index - 1].also { mutable[index - 1] = mutable[index] }
                                        LyricsPreferences.saveProviderOrder(prefs, mutable)
                                        lyricsPrefs = lyricsPrefs.copy(providerOrder = mutable)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(34.dp),
                            ) { Icon(Icons.Rounded.ArrowUpward, strings.get("lyrics_move_up"), Modifier.size(18.dp)) }
                            IconButton(
                                onClick = {
                                    if (index < lyricsPrefs.providerOrder.lastIndex) {
                                        val mutable = lyricsPrefs.providerOrder.toMutableList()
                                        mutable[index] = mutable[index + 1].also { mutable[index + 1] = mutable[index] }
                                        LyricsPreferences.saveProviderOrder(prefs, mutable)
                                        lyricsPrefs = lyricsPrefs.copy(providerOrder = mutable)
                                    }
                                },
                                enabled = index < lyricsPrefs.providerOrder.lastIndex,
                                modifier = Modifier.size(34.dp),
                            ) { Icon(Icons.Rounded.ArrowDownward, strings.get("lyrics_move_down"), Modifier.size(18.dp)) }
                            androidx.compose.material3.Switch(
                                checked = provider in providers,
                                onCheckedChange = { checked ->
                                    val updated = if (checked) providers + provider else providers - provider
                                    if (updated.isNotEmpty()) {
                                        providers = updated
                                        lyricsPrefs = lyricsPrefs.copy(enabledProviders = updated)
                                        LyricsPreferences.saveProviders(prefs, updated)
                                    }
                                },
                            )
                        }
                    }
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = strings.get("lyrics_clear_cache"),
                        iconTint = SettingsAccents.coral(),
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                runCatching { LyricsDatabase.getDatabase(ctx).lyricsCacheDao().clearAll() }
                            }
                            Toast.makeText(ctx, strings.get("lyrics_cache_cleared"), Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
            item {
                SettingsGroupCard(
                    title = strings.get("lyrics_settings"),
                    headerIcon = Icons.Rounded.Lyrics,
                    accentColor = SettingsAccents.magenta(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LyricsAnimationPreviewCard(
                            style = lyricsPrefs.animationStyle,
                            textColor = if (lyricsPrefs.neutralColor) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.primaryContainer,
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = strings.get("lyrics_anim_style"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            LyricsAnimationStyle.entries.forEach { style ->
                                val label = when (style) {
                                    LyricsAnimationStyle.APPLE -> strings.get("lyrics_anim_apple")
                                    LyricsAnimationStyle.BRACCATO -> strings.get("lyrics_anim_braccato")
                                    LyricsAnimationStyle.EXPRESSIVE -> strings.get("lyrics_anim_expressive")
                                    LyricsAnimationStyle.SIMPLE -> strings.get("lyrics_anim_simple")
                                    LyricsAnimationStyle.NONE -> strings.get("lyrics_anim_none")
                                }
                                FilterChip(
                                    selected = lyricsPrefs.animationStyle == style,
                                    onClick = {
                                        lyricsPrefs = lyricsPrefs.copy(animationStyle = style)
                                        LyricsPreferences.saveAnimationStyle(prefs, style)
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                        Text(
                            text = strings.get("lyrics_alignment"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LyricsTextAlignment.entries.forEach { align ->
                                val label = when (align) {
                                    LyricsTextAlignment.LEFT -> strings.get("lyrics_align_left")
                                    LyricsTextAlignment.CENTER -> strings.get("lyrics_align_center")
                                    LyricsTextAlignment.RIGHT -> strings.get("lyrics_align_right")
                                }
                                FilterChip(
                                    selected = lyricsPrefs.textAlignment == align,
                                    onClick = {
                                        lyricsPrefs = lyricsPrefs.copy(textAlignment = align)
                                        LyricsPreferences.saveTextAlignment(prefs, align)
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsSliderRow(
                        icon = Icons.Rounded.FormatSize,
                        title = strings.get("lyrics_size_hint").replace("%s", lyricsPrefs.textSizeSp.toInt().toString()),
                        valueLabel = "${lyricsPrefs.textSizeSp.roundToInt()} sp",
                        value = lyricsPrefs.textSizeSp,
                        defaultValue = LyricsPreferences.DEFAULT_TEXT_SIZE,
                        range = LyricsPreferences.MIN_TEXT_SIZE..LyricsPreferences.MAX_TEXT_SIZE,
                        steps = 14,
                        resetLabel = strings.get("reset_default"),
                        iconTint = SettingsAccents.cyan(),
                        onValueChange = { updated ->
                            lyricsPrefs = lyricsPrefs.copy(textSizeSp = updated)
                            LyricsPreferences.saveTextSize(prefs, updated)
                        },
                    )
                    SettingsDivider()
                    SettingsSliderRow(
                        icon = Icons.Rounded.FormatLineSpacing,
                        title = strings.get("lyrics_line_spacing").replace("%s", String.format(java.util.Locale.ROOT, "%.2f", lyricsPrefs.lineSpacing)),
                        valueLabel = String.format(java.util.Locale.ROOT, "%.2fx", lyricsPrefs.lineSpacing),
                        value = lyricsPrefs.lineSpacing,
                        defaultValue = LyricsPreferences.DEFAULT_LINE_SPACING,
                        range = LyricsPreferences.MIN_LINE_SPACING..LyricsPreferences.MAX_LINE_SPACING,
                        steps = 9,
                        resetLabel = strings.get("reset_default"),
                        iconTint = SettingsAccents.violet(),
                        onValueChange = { updated ->
                            lyricsPrefs = lyricsPrefs.copy(lineSpacing = updated)
                            LyricsPreferences.saveLineSpacing(prefs, updated)
                        },
                    )
                    SettingsDivider()
                    SettingsSliderRow(
                        icon = Icons.Rounded.Schedule,
                        title = strings.get("lyrics_global_offset").replace("%s", lyricsPrefs.globalSyncOffsetMs.toString()),
                        valueLabel = "${lyricsPrefs.globalSyncOffsetMs} ms",
                        value = lyricsPrefs.globalSyncOffsetMs.toFloat(),
                        defaultValue = 0f,
                        range = -2000f..2000f,
                        steps = 39,
                        resetLabel = strings.get("reset_default"),
                        iconTint = SettingsAccents.amber(),
                        onValueChange = { v ->
                            val snapped = ((v / 50f).toInt() * 50L)
                            lyricsPrefs = lyricsPrefs.copy(globalSyncOffsetMs = snapped)
                            LyricsPreferences.saveGlobalSyncOffset(prefs, snapped)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Group,
                        title = strings.get("lyrics_duet_positioning"),
                        subtitle = strings.get("lyrics_duet_positioning_desc"),
                        checked = lyricsPrefs.respectAgentPositioning,
                        iconTint = SettingsAccents.cyan(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(respectAgentPositioning = it)
                            LyricsPreferences.saveRespectAgentPositioning(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.FormatAlignCenter,
                        title = strings.get("lyrics_always_show_bg"),
                        checked = lyricsPrefs.alwaysShowBackgroundLines,
                        iconTint = SettingsAccents.violet(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(alwaysShowBackgroundLines = it)
                            LyricsPreferences.saveAlwaysShowBackgroundLines(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Palette,
                        title = strings.get("lyrics_color_neutral"),
                        checked = lyricsPrefs.neutralColor,
                        iconTint = SettingsAccents.magenta(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(neutralColor = it)
                            LyricsPreferences.saveNeutralColor(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = strings.get("lyrics_glow"),
                        checked = lyricsPrefs.glowEnabled,
                        iconTint = SettingsAccents.magenta(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(glowEnabled = it)
                            LyricsPreferences.saveGlow(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.TouchApp,
                        title = strings.get("lyrics_click_seek"),
                        checked = lyricsPrefs.clickToSeek,
                        iconTint = SettingsAccents.emerald(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(clickToSeek = it)
                            LyricsPreferences.saveClickToSeek(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Sync,
                        title = strings.get("lyrics_auto_scroll"),
                        checked = lyricsPrefs.autoScrollEnabled,
                        iconTint = SettingsAccents.cobalt(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(autoScrollEnabled = it)
                            LyricsPreferences.saveAutoScroll(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Translate,
                        title = strings.get("lyrics_show_translation"),
                        checked = lyricsPrefs.showTranslation,
                        iconTint = SettingsAccents.emerald(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(showTranslation = it)
                            LyricsPreferences.saveShowTranslation(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Subtitles,
                        title = strings.get("lyrics_show_romanization"),
                        checked = lyricsPrefs.showRomanization,
                        iconTint = SettingsAccents.amber(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(showRomanization = it)
                            LyricsPreferences.saveShowRomanization(prefs, it)
                        },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Subtitles,
                        title = strings.get("lyrics_romanize_as_main"),
                        checked = lyricsPrefs.romanizeAsMain,
                        iconTint = SettingsAccents.amber(),
                        onCheckedChange = {
                            lyricsPrefs = lyricsPrefs.copy(romanizeAsMain = it)
                            LyricsPreferences.saveRomanizeAsMain(prefs, it)
                        },
                    )
                }
            }
        }
    }
    }

    if (showTokenDialog) {
        var draft by remember { mutableStateOf(token) }
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        token = draft.trim()
                        ListenBrainzSettings.saveToken(prefs, token)
                        ListenBrainzSettings.saveEnabled(prefs, enabled)
                        showTokenDialog = false
                        testResult = null
                    },
                ) { Text(strings.get("save")) }
            },
            dismissButton = {
                TextButton(onClick = { showTokenDialog = false }) { Text(strings.get("cancel")) }
            },
            title = { Text(strings.get("listenbrainz_token"), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text(strings.get("token")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = strings.get("listenbrainz_token_hint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    testResult?.let { message ->
                        Spacer(Modifier.height(10.dp))
                        Icon(
                            imageVector = if (testSucceeded) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (testSucceeded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                        Text(message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            shape = RoundedCornerShape(28.dp),
        )
    }
}

private fun stringsToken(prefs: SharedPreferences): String =
    prefs.getString("listenbrainz_token", "").orEmpty()

/*
 * BeatBox Project (C) 2026
 *
 * Tam ekran oynatıcı ve oynatma tercihleri Metrolist'in ayar mimarisinden
 * (GPL-3.0) uyarlanmıştır: SettingEnums.kt & Settings.kt
 */

package com.blackstack.beatbox.ui.player

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.blackstack.beatbox.ui.components.PREF_AMBIENT_EDGE_AURA
import com.blackstack.beatbox.ui.components.PREF_VINYL_MODE

/** Metrolist tam ekran oynatıcı düzen türü. */
enum class PlayerType {
    MODERN,
    VINTAGE,
    CLASSIC,
}

/** Metrolist tam ekran oynatıcı arka plan stili. */
enum class PlayerBackgroundStyle {
    BLURRED_ARTWORK,
    SOLID,
    GRADIENT,
    ANIMATED_GRADIENT,
    LIQUID,
}

/** Metrolist tam ekran oynatıcı kapak görünümü. */
enum class PlayerThumbnailStyle {
    COMPACT,
    FULLSCREEN,
}

/** Metrolist ilerleme çubuğu stili + BeatBox ses dalgası seçeneği. */
enum class PlayerSliderStyle {
    WAVY,
    SQUIGGLY,
    SLIM,
    WAVEFORM,
    DEFAULT,
}

/** Ekranın ne zaman uyanık kalacağını belirler. */
enum class KeepScreenOnMode {
    NEVER,
    PLAYER,
    LYRICS,
    PLAYER_AND_LYRICS,
    ;

    fun keepsAwake(isPlaying: Boolean, lyricsVisible: Boolean): Boolean =
        isPlaying && when (this) {
            NEVER -> false
            PLAYER -> !lyricsVisible
            LYRICS -> lyricsVisible
            PLAYER_AND_LYRICS -> true
        }
}

/**
 * Tam ekran oynatıcı ve etkileşim tercihlerinin tümü.
 *
 * Tüm alanlar [SharedPreferences] üzerinde anında saklanır ve değişiklikler
 * [rememberPlayerStyleConfig] üzerinden canlı dinlenir.
 */
@Immutable
data class PlayerStyleConfig(
    val playerType: PlayerType = PlayerType.MODERN,
    val backgroundStyle: PlayerBackgroundStyle = PlayerBackgroundStyle.BLURRED_ARTWORK,
    val thumbnailStyle: PlayerThumbnailStyle = PlayerThumbnailStyle.COMPACT,
    val sliderStyle: PlayerSliderStyle = PlayerSliderStyle.WAVY,
    val sliderThicknessDp: Float = 4f,
    val showCollapseButton: Boolean = true,
    val actionsAtBottom: Boolean = false,
    val immersivePlayer: Boolean = false,
    val useRoundedRectPlayButton: Boolean = false,
    val monochromeControls: Boolean = false,
    val swipeThumbnail: Boolean = true,
    val swipeSensitivity: Float = 50f,
    val seekDurationSeconds: Int = 10,
    val seekExtraSeconds: Boolean = false,
    val showLyricsOnPlayer: Boolean = false,
    val activeLyricsAboveArtwork: Boolean = false,
    val keepScreenOnMode: KeepScreenOnMode = KeepScreenOnMode.NEVER,
    val vinylMode: Boolean = false,
    val ambientEdgeAura: Boolean = true,
    val canvasEnabled: Boolean = true,
    val canvasOnlineEnabled: Boolean = true,
    val canvasAutoScan: Boolean = true,
    val canvasDisableOnMobileData: Boolean = false,
)

object PlayerStylePreferences {
    const val KEY_PLAYER_TYPE = "player_type"
    const val KEY_BACKGROUND_STYLE = "player_background_style"
    const val KEY_THUMBNAIL_STYLE = "player_thumbnail_style"
    const val KEY_SLIDER_STYLE = "player_slider_style"
    const val KEY_SLIDER_THICKNESS = "player_slider_thickness_dp"
    const val KEY_SHOW_COLLAPSE_BUTTON = "show_player_collapse_button"
    const val KEY_ACTIONS_AT_BOTTOM = "player_actions_at_bottom"
    const val KEY_IMMERSIVE_PLAYER = "immersive_player"
    const val KEY_ROUNDED_PLAY_BUTTON = "rounded_rect_play_button"
    const val KEY_MONOCHROME_CONTROLS = "monochrome_player_controls"
    const val KEY_SWIPE_THUMBNAIL = "swipe_thumbnail"
    const val KEY_SWIPE_SENSITIVITY = "swipe_sensitivity"
    const val KEY_SEEK_DURATION = "seek_duration_seconds"
    const val KEY_SEEK_EXTRA_SECONDS = "seek_extra_seconds"
    const val KEY_SHOW_LYRICS_ON_PLAYER = "show_lyrics_on_player"
    const val KEY_ACTIVE_LYRICS_ABOVE = "active_lyrics_above_artwork"
    const val KEY_KEEP_SCREEN_ON_MODE = "keep_screen_on_mode"
    const val KEY_CANVAS_ENABLED = "canvas_enabled"
    const val KEY_CANVAS_ONLINE_ENABLED = "canvas_online_enabled"
    const val KEY_CANVAS_AUTO_SCAN = "canvas_auto_scan"
    const val KEY_CANVAS_DISABLE_MOBILE_DATA = "canvas_disable_mobile_data"
    private const val LEGACY_KEY_KEEP_SCREEN_ON = "keep_screen_on"

    fun load(prefs: SharedPreferences): PlayerStyleConfig {
        val keepMode = if (prefs.contains(KEY_KEEP_SCREEN_ON_MODE)) {
            enumValue(prefs.getString(KEY_KEEP_SCREEN_ON_MODE, null), KeepScreenOnMode.NEVER)
        } else if (prefs.getBoolean(LEGACY_KEY_KEEP_SCREEN_ON, false)) {
            KeepScreenOnMode.PLAYER_AND_LYRICS
        } else {
            KeepScreenOnMode.NEVER
        }
        return PlayerStyleConfig(
            playerType = enumValue(prefs.getString(KEY_PLAYER_TYPE, null), PlayerType.MODERN),
            backgroundStyle = enumValue(prefs.getString(KEY_BACKGROUND_STYLE, null), PlayerBackgroundStyle.BLURRED_ARTWORK),
            thumbnailStyle = enumValue(prefs.getString(KEY_THUMBNAIL_STYLE, null), PlayerThumbnailStyle.COMPACT),
            sliderStyle = enumValue(prefs.getString(KEY_SLIDER_STYLE, null), PlayerSliderStyle.WAVY),
            sliderThicknessDp = prefs.getFloat(KEY_SLIDER_THICKNESS, 4f).coerceIn(2f, 10f),
            showCollapseButton = prefs.getBoolean(KEY_SHOW_COLLAPSE_BUTTON, true),
            actionsAtBottom = prefs.getBoolean(KEY_ACTIONS_AT_BOTTOM, false),
            immersivePlayer = prefs.getBoolean(KEY_IMMERSIVE_PLAYER, false),
            useRoundedRectPlayButton = prefs.getBoolean(KEY_ROUNDED_PLAY_BUTTON, false),
            monochromeControls = prefs.getBoolean(KEY_MONOCHROME_CONTROLS, false),
            swipeThumbnail = prefs.getBoolean(KEY_SWIPE_THUMBNAIL, true),
            swipeSensitivity = prefs.getFloat(KEY_SWIPE_SENSITIVITY, 50f).coerceIn(0f, 100f),
            seekDurationSeconds = prefs.getInt(KEY_SEEK_DURATION, 10).coerceIn(5, 30),
            seekExtraSeconds = prefs.getBoolean(KEY_SEEK_EXTRA_SECONDS, false),
            showLyricsOnPlayer = prefs.getBoolean(KEY_SHOW_LYRICS_ON_PLAYER, false),
            activeLyricsAboveArtwork = prefs.getBoolean(KEY_ACTIVE_LYRICS_ABOVE, false),
            keepScreenOnMode = keepMode,
            vinylMode = prefs.getBoolean(PREF_VINYL_MODE, false),
            ambientEdgeAura = prefs.getBoolean(PREF_AMBIENT_EDGE_AURA, true),
            canvasEnabled = prefs.getBoolean(KEY_CANVAS_ENABLED, true),
            canvasOnlineEnabled = prefs.getBoolean(KEY_CANVAS_ONLINE_ENABLED, true),
            canvasAutoScan = prefs.getBoolean(KEY_CANVAS_AUTO_SCAN, true),
            canvasDisableOnMobileData = prefs.getBoolean(KEY_CANVAS_DISABLE_MOBILE_DATA, false),
        )
    }

    fun save(prefs: SharedPreferences, config: PlayerStyleConfig) {
        prefs.edit {
            putString(KEY_PLAYER_TYPE, config.playerType.name)
            putString(KEY_BACKGROUND_STYLE, config.backgroundStyle.name)
            putString(KEY_THUMBNAIL_STYLE, config.thumbnailStyle.name)
            putString(KEY_SLIDER_STYLE, config.sliderStyle.name)
            putFloat(KEY_SLIDER_THICKNESS, config.sliderThicknessDp.coerceIn(2f, 10f))
            putBoolean(KEY_SHOW_COLLAPSE_BUTTON, config.showCollapseButton)
            putBoolean(KEY_ACTIONS_AT_BOTTOM, config.actionsAtBottom)
            putBoolean(KEY_IMMERSIVE_PLAYER, config.immersivePlayer)
            putBoolean(KEY_ROUNDED_PLAY_BUTTON, config.useRoundedRectPlayButton)
            putBoolean(KEY_MONOCHROME_CONTROLS, config.monochromeControls)
            putBoolean(KEY_SWIPE_THUMBNAIL, config.swipeThumbnail)
            putFloat(KEY_SWIPE_SENSITIVITY, config.swipeSensitivity.coerceIn(0f, 100f))
            putInt(KEY_SEEK_DURATION, config.seekDurationSeconds.coerceIn(5, 30))
            putBoolean(KEY_SEEK_EXTRA_SECONDS, config.seekExtraSeconds)
            putBoolean(KEY_SHOW_LYRICS_ON_PLAYER, config.showLyricsOnPlayer)
            putBoolean(KEY_ACTIVE_LYRICS_ABOVE, config.activeLyricsAboveArtwork)
            putString(KEY_KEEP_SCREEN_ON_MODE, config.keepScreenOnMode.name)
            putBoolean(LEGACY_KEY_KEEP_SCREEN_ON, config.keepScreenOnMode != KeepScreenOnMode.NEVER)
            putBoolean(PREF_VINYL_MODE, config.vinylMode)
            putBoolean(PREF_AMBIENT_EDGE_AURA, config.ambientEdgeAura)
            putBoolean(KEY_CANVAS_ENABLED, config.canvasEnabled)
            putBoolean(KEY_CANVAS_ONLINE_ENABLED, config.canvasOnlineEnabled)
            putBoolean(KEY_CANVAS_AUTO_SCAN, config.canvasAutoScan)
            putBoolean(KEY_CANVAS_DISABLE_MOBILE_DATA, config.canvasDisableOnMobileData)
        }
    }

    inline fun update(prefs: SharedPreferences, transform: (PlayerStyleConfig) -> PlayerStyleConfig) {
        save(prefs, transform(load(prefs)))
    }

    private inline fun <reified T : Enum<T>> enumValue(name: String?, fallback: T): T =
        name?.let { value -> runCatching { enumValueOf<T>(value) }.getOrNull() } ?: fallback
}

@Composable
fun rememberPlayerStyleConfig(prefs: SharedPreferences): PlayerStyleConfig {
    var config by remember(prefs) { mutableStateOf(PlayerStylePreferences.load(prefs)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, _ ->
            config = PlayerStylePreferences.load(sp)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return config
}

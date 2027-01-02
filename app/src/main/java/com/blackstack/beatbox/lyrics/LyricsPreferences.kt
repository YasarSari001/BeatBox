/*
 * BeatBox Project (C) 2026
 *
 * Metrolist'in şarkı sözü tercihlerinden (PreferredLyricsProviderKey,
 * LyricsProviderOrderKey, LyricsTextSizeKey, LyricsGlowEffectKey, LyricsClickKey,
 * LyricsAnimationStyle, LyricsTextPosition, RespectAgentPositioningKey,
 * PreferWordSyncedLyricsKey, GlobalLyricsOffsetMsKey)
 * uyarlanmıştır. Kaynak: Metrolist (GPL-3.0).
 */

package com.blackstack.beatbox.lyrics

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Word-level karaoke animation styles from Metrolist. */
enum class LyricsAnimationStyle(val id: String) {
    APPLE("APPLE"),
    BRACCATO("BRACCATO"),
    EXPRESSIVE("EXPRESSIVE"),
    SIMPLE("SIMPLE"),
    NONE("NONE");

    companion object {
        fun fromId(raw: String?): LyricsAnimationStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: APPLE
    }
}

/** Text alignment for lyrics lines, matching Metrolist. */
enum class LyricsTextAlignment(val id: String) {
    LEFT("LEFT"),
    CENTER("CENTER"),
    RIGHT("RIGHT");

    companion object {
        fun fromId(raw: String?): LyricsTextAlignment =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: CENTER
    }
}

/**
 * Şarkı sözü ekranının ve sağlayıcı zincirinin kalıcı tercihleri.
 */
data class LyricsPreferences(
    val enabledProviders: Set<String>,
    val textSizeSp: Float,
    val glowEnabled: Boolean,
    val clickToSeek: Boolean,
    val scrollSpeed: Float = DEFAULT_SCROLL_SPEED,
    val fullScreen: Boolean = false,
    val lineSpacing: Float = DEFAULT_LINE_SPACING,
    val progressiveBlur: Boolean = true,
    val showTranslation: Boolean = false,
    val showRomanization: Boolean = false,
    val providerOrder: List<String> = PROVIDERS,
    val preferWordSynced: Boolean = true,
    val animationStyle: LyricsAnimationStyle = LyricsAnimationStyle.APPLE,
    val textAlignment: LyricsTextAlignment = LyricsTextAlignment.CENTER,
    val respectAgentPositioning: Boolean = true,
    val alwaysShowBackgroundLines: Boolean = false,
    val neutralColor: Boolean = false,
    val autoScrollEnabled: Boolean = true,
    val romanizeAsMain: Boolean = false,
    val globalSyncOffsetMs: Long = 0L,
) {
    /** Enabled providers sorted in the user's configured priority order. */
    fun orderedEnabledProviders(): List<String> =
        providerOrder.filter { it in enabledProviders }.ifEmpty { PROVIDERS }

    companion object {
        const val PREFS_NAME = "BeatBoxSettings"
        private const val KEY_ENABLED_PROVIDERS = "lyrics_enabled_providers"
        private const val KEY_PROVIDER_ORDER = "lyrics_provider_order"
        private const val KEY_PROVIDERS_V2_MIGRATED = "lyrics_providers_v2_migrated"
        private const val KEY_PREFER_WORD_SYNCED = "lyrics_prefer_word_synced"
        private const val KEY_ANIMATION_STYLE = "lyrics_animation_style"
        private const val KEY_TEXT_ALIGNMENT = "lyrics_text_alignment"
        private const val KEY_RESPECT_AGENTS = "lyrics_respect_agents"
        private const val KEY_ALWAYS_SHOW_BG = "lyrics_always_show_bg"
        private const val KEY_NEUTRAL_COLOR = "lyrics_neutral_color"
        private const val KEY_AUTO_SCROLL = "lyrics_auto_scroll"
        private const val KEY_ROMANIZE_AS_MAIN = "lyrics_romanize_as_main"
        private const val KEY_GLOBAL_SYNC_OFFSET = "lyrics_global_sync_offset"
        private const val KEY_TEXT_SIZE = "lyrics_text_size"
        private const val KEY_GLOW = "lyrics_glow"
        private const val KEY_CLICK_SEEK = "lyrics_click_seek"
        private const val KEY_SCROLL_SPEED = "lyrics_scroll_speed"
        private const val KEY_FULLSCREEN = "lyrics_fullscreen"
        private const val KEY_LINE_SPACING = "lyrics_line_spacing"
        private const val KEY_PROGRESSIVE_BLUR = "lyrics_progressive_blur"
        private const val KEY_SHOW_TRANSLATION = "lyrics_show_translation"
        private const val KEY_SHOW_ROMANIZATION = "lyrics_show_romanization"
        private const val KEY_SYNC_OFFSET_PREFIX = "lyrics_sync_offset_"

        /** Tek bir şarkı için izin verilen en büyük senkron kayması (ms). */
        const val MAX_SYNC_OFFSET_MS = 5_000L

        /**
         * All 7 keyless Metrolist lyrics providers in default priority order.
         */
        val PROVIDERS = listOf(
            "BetterLyrics",
            "lrc.red",
            "Paxsenix",
            "LRCLIB",
            "KuGou",
            "Unison",
            "Lyrics.ovh",
        )

        private val NEW_V2_PROVIDERS = setOf("BetterLyrics", "Paxsenix", "KuGou")

        val DEFAULT_ENABLED: Set<String> = PROVIDERS.toSet()

        const val MIN_TEXT_SIZE = 18f
        const val MAX_TEXT_SIZE = 48f
        const val DEFAULT_TEXT_SIZE = 34f
        const val MIN_SCROLL_SPEED = 0.5f
        const val MAX_SCROLL_SPEED = 2f
        const val DEFAULT_SCROLL_SPEED = 1f
        const val MIN_LINE_SPACING = 1.0f
        const val MAX_LINE_SPACING = 2.0f
        const val DEFAULT_LINE_SPACING = 1.3f

        fun load(prefs: SharedPreferences): LyricsPreferences {
            val stored = prefs.getString(KEY_ENABLED_PROVIDERS, null)
            val parsedEnabled = stored
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it in PROVIDERS }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }

            val migrated = prefs.getBoolean(KEY_PROVIDERS_V2_MIGRATED, false)
            val enabled = when {
                parsedEnabled == null -> DEFAULT_ENABLED
                !migrated -> {
                    val upgraded = parsedEnabled + NEW_V2_PROVIDERS
                    prefs.edit {
                        putString(KEY_ENABLED_PROVIDERS, upgraded.joinToString(","))
                        putBoolean(KEY_PROVIDERS_V2_MIGRATED, true)
                    }
                    upgraded
                }
                else -> parsedEnabled
            }
            if (parsedEnabled == null && !migrated) {
                prefs.edit { putBoolean(KEY_PROVIDERS_V2_MIGRATED, true) }
            }

            val storedOrder = prefs.getString(KEY_PROVIDER_ORDER, null)
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it in PROVIDERS }
                .orEmpty()
            val fullOrder = (storedOrder + PROVIDERS).distinct()

            return LyricsPreferences(
                enabledProviders = enabled,
                providerOrder = fullOrder,
                textSizeSp = prefs.getFloat(KEY_TEXT_SIZE, DEFAULT_TEXT_SIZE)
                    .coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE),
                glowEnabled = prefs.getBoolean(KEY_GLOW, true),
                clickToSeek = prefs.getBoolean(KEY_CLICK_SEEK, true),
                scrollSpeed = prefs.getFloat(KEY_SCROLL_SPEED, DEFAULT_SCROLL_SPEED)
                    .coerceIn(MIN_SCROLL_SPEED, MAX_SCROLL_SPEED),
                fullScreen = prefs.getBoolean(KEY_FULLSCREEN, false),
                lineSpacing = prefs.getFloat(KEY_LINE_SPACING, DEFAULT_LINE_SPACING)
                    .coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING),
                progressiveBlur = prefs.getBoolean(KEY_PROGRESSIVE_BLUR, true),
                showTranslation = prefs.getBoolean(KEY_SHOW_TRANSLATION, false),
                showRomanization = prefs.getBoolean(KEY_SHOW_ROMANIZATION, false),
                preferWordSynced = prefs.getBoolean(KEY_PREFER_WORD_SYNCED, true),
                animationStyle = LyricsAnimationStyle.fromId(prefs.getString(KEY_ANIMATION_STYLE, null)),
                textAlignment = LyricsTextAlignment.fromId(prefs.getString(KEY_TEXT_ALIGNMENT, null)),
                respectAgentPositioning = prefs.getBoolean(KEY_RESPECT_AGENTS, true),
                alwaysShowBackgroundLines = prefs.getBoolean(KEY_ALWAYS_SHOW_BG, false),
                neutralColor = prefs.getBoolean(KEY_NEUTRAL_COLOR, false),
                autoScrollEnabled = prefs.getBoolean(KEY_AUTO_SCROLL, true),
                romanizeAsMain = prefs.getBoolean(KEY_ROMANIZE_AS_MAIN, false),
                globalSyncOffsetMs = prefs.getLong(KEY_GLOBAL_SYNC_OFFSET, 0L)
                    .coerceIn(-MAX_SYNC_OFFSET_MS, MAX_SYNC_OFFSET_MS),
            )
        }

        fun load(context: Context): LyricsPreferences =
            load(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

        fun saveProviders(prefs: SharedPreferences, providers: Set<String>) {
            if (providers.isEmpty()) return
            prefs.edit {
                putString(KEY_ENABLED_PROVIDERS, providers.joinToString(","))
                putBoolean(KEY_PROVIDERS_V2_MIGRATED, true)
            }
        }

        fun saveProviderOrder(prefs: SharedPreferences, order: List<String>) {
            val normalized = (order.filter { it in PROVIDERS } + PROVIDERS).distinct()
            prefs.edit { putString(KEY_PROVIDER_ORDER, normalized.joinToString(",")) }
        }

        fun savePreferWordSynced(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_PREFER_WORD_SYNCED, enabled) }
        }

        fun saveAnimationStyle(prefs: SharedPreferences, style: LyricsAnimationStyle) {
            prefs.edit { putString(KEY_ANIMATION_STYLE, style.id) }
        }

        fun saveTextAlignment(prefs: SharedPreferences, alignment: LyricsTextAlignment) {
            prefs.edit { putString(KEY_TEXT_ALIGNMENT, alignment.id) }
        }

        fun saveRespectAgentPositioning(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_RESPECT_AGENTS, enabled) }
        }

        fun saveAlwaysShowBackgroundLines(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_ALWAYS_SHOW_BG, enabled) }
        }

        fun saveNeutralColor(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_NEUTRAL_COLOR, enabled) }
        }

        fun saveAutoScroll(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_AUTO_SCROLL, enabled) }
        }

        fun saveRomanizeAsMain(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_ROMANIZE_AS_MAIN, enabled) }
        }

        fun saveGlobalSyncOffset(prefs: SharedPreferences, offsetMs: Long) {
            val clamped = offsetMs.coerceIn(-MAX_SYNC_OFFSET_MS, MAX_SYNC_OFFSET_MS)
            prefs.edit { putLong(KEY_GLOBAL_SYNC_OFFSET, clamped) }
        }

        fun saveTextSize(prefs: SharedPreferences, sizeSp: Float) {
            prefs.edit { putFloat(KEY_TEXT_SIZE, sizeSp.coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE)) }
        }

        fun saveGlow(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_GLOW, enabled) }
        }

        fun saveClickToSeek(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_CLICK_SEEK, enabled) }
        }

        fun saveScrollSpeed(prefs: SharedPreferences, speed: Float) {
            prefs.edit { putFloat(KEY_SCROLL_SPEED, speed.coerceIn(MIN_SCROLL_SPEED, MAX_SCROLL_SPEED)) }
        }

        fun saveFullscreen(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_FULLSCREEN, enabled) }
        }

        fun saveLineSpacing(prefs: SharedPreferences, value: Float) {
            prefs.edit {
                putFloat(KEY_LINE_SPACING, value.coerceIn(MIN_LINE_SPACING, MAX_LINE_SPACING))
            }
        }

        fun saveProgressiveBlur(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_PROGRESSIVE_BLUR, enabled) }
        }

        fun saveShowTranslation(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_SHOW_TRANSLATION, enabled) }
        }

        fun saveShowRomanization(prefs: SharedPreferences, enabled: Boolean) {
            prefs.edit { putBoolean(KEY_SHOW_ROMANIZATION, enabled) }
        }

        /** Şarkıya özel söz kayması (ms); cihazda saklanır. */
        fun loadSyncOffset(prefs: SharedPreferences, songId: Long): Long =
            prefs.getLong(KEY_SYNC_OFFSET_PREFIX + songId, 0L)
                .coerceIn(-MAX_SYNC_OFFSET_MS, MAX_SYNC_OFFSET_MS)

        fun saveSyncOffset(prefs: SharedPreferences, songId: Long, offsetMs: Long) {
            val clamped = offsetMs.coerceIn(-MAX_SYNC_OFFSET_MS, MAX_SYNC_OFFSET_MS)
            prefs.edit {
                if (clamped == 0L) remove(KEY_SYNC_OFFSET_PREFIX + songId)
                else putLong(KEY_SYNC_OFFSET_PREFIX + songId, clamped)
            }
        }
    }
}

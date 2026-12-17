/*
 * BeatBox Project (C) 2026
 *
 * Metrolist'in şarkı sözü tercihlerinden (PreferredLyricsProviderKey,
 * LyricsProviderOrderKey, LyricsTextSizeKey, LyricsGlowEffectKey, LyricsClickKey)
 * uyarlanmıştır. Kaynak: Metrolist (GPL-3.0).
 */

package com.blackstack.beatbox.lyrics

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Şarkı sözü ekranının ve sağlayıcı zincirinin kalıcı tercihleri.
 *
 * @property enabledProviders Aranacak sağlayıcı adları (boş olamaz)
 * @property textSizeSp Şarkı sözü metin boyutu
 * @property glowEnabled Aktif satırda yumuşak ışıma
 * @property clickToSeek Satıra dokunarak o ana atlama
 * @property scrollSpeed Otomatik kaydırma hızı (0.5x - 2x)
 * @property lineSpacing Satır yüksekliği çarpanı (1.0 - 2.0)
 * @property progressiveBlur Uzak satırları kademeli bulanıklaştır
 * @property showTranslation Varsa çeviriyi göster
 * @property showRomanization Varsa romanizasyonu göster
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
) {
    companion object {
        const val PREFS_NAME = "BeatBoxSettings"
        private const val KEY_ENABLED_PROVIDERS = "lyrics_enabled_providers"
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
         * MultiProviderLyricsClient'taki kaynak adlarıyla birebir aynı olmalı.
         * Hepsi anahtarsız çalışır; API anahtarı isteyen sağlayıcılar
         * (BetterLyrics, Musixmatch) kaldırıldı.
         */
        val PROVIDERS = listOf(
            "LRCLIB",
            "lrc.red",
            "Unison",
            "Lyrics.ovh",
        )

        val DEFAULT_ENABLED: Set<String> = PROVIDERS.toSet()

        const val MIN_TEXT_SIZE = 18f
        const val MAX_TEXT_SIZE = 48f
        const val DEFAULT_TEXT_SIZE = 36f
        const val MIN_SCROLL_SPEED = 0.5f
        const val MAX_SCROLL_SPEED = 2f
        const val DEFAULT_SCROLL_SPEED = 1f
        const val MIN_LINE_SPACING = 1.0f
        const val MAX_LINE_SPACING = 2.0f
        const val DEFAULT_LINE_SPACING = 1.3f

        fun load(prefs: SharedPreferences): LyricsPreferences {
            val stored = prefs.getString(KEY_ENABLED_PROVIDERS, null)
            val enabled = stored
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && it in PROVIDERS }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_ENABLED
            return LyricsPreferences(
                enabledProviders = enabled,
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
            )
        }

        fun load(context: Context): LyricsPreferences =
            load(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

        fun saveProviders(prefs: SharedPreferences, providers: Set<String>) {
            if (providers.isEmpty()) return
            prefs.edit { putString(KEY_ENABLED_PROVIDERS, providers.joinToString(",")) }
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

package com.blackstack.beatbox

import android.content.SharedPreferences
import com.blackstack.beatbox.ui.player.KeepScreenOnMode
import com.blackstack.beatbox.ui.player.PlayerBackgroundStyle
import com.blackstack.beatbox.ui.player.PlayerSliderStyle
import com.blackstack.beatbox.ui.player.PlayerStyleConfig
import com.blackstack.beatbox.ui.player.PlayerStylePreferences
import com.blackstack.beatbox.ui.player.PlayerThumbnailStyle
import com.blackstack.beatbox.ui.player.PlayerType
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

private class InMemorySharedPreferences(
    initial: Map<String, Any?> = emptyMap(),
) : SharedPreferences {
    private val map = initial.toMutableMap()

    override fun getAll(): MutableMap<String, *> = map.toMutableMap()
    override fun getString(key: String, defValue: String?): String? = map[key] as? String ?: defValue
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? {
        @Suppress("UNCHECKED_CAST")
        return (map[key] as? Set<String>)?.toMutableSet() ?: defValues
    }

    override fun getInt(key: String, defValue: Int): Int = (map[key] as? Number)?.toInt() ?: defValue
    override fun getLong(key: String, defValue: Long): Long = (map[key] as? Number)?.toLong() ?: defValue
    override fun getFloat(key: String, defValue: Float): Float = (map[key] as? Number)?.toFloat() ?: defValue
    override fun getBoolean(key: String, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
    override fun contains(key: String): Boolean = map.containsKey(key)

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var clearAll = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor =
            apply { pending[key] = values?.toSet() }
        override fun putInt(key: String, value: Int): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putLong(key: String, value: Long): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float): SharedPreferences.Editor = apply { pending[key] = value }
        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = apply { pending[key] = value }
        override fun remove(key: String): SharedPreferences.Editor = apply { pending[key] = null }
        override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearAll) map.clear()
            for ((k, v) in pending) {
                if (v == null) map.remove(k) else map[k] = v
            }
        }
    }

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
}

class PlayerStylePreferencesTest : StringSpec({

    "KeepScreenOnMode evaluates playing and lyrics state accurately" {
        KeepScreenOnMode.NEVER.keepsAwake(isPlaying = true, lyricsVisible = true) shouldBe false
        KeepScreenOnMode.PLAYER.keepsAwake(isPlaying = true, lyricsVisible = false) shouldBe true
        KeepScreenOnMode.PLAYER.keepsAwake(isPlaying = true, lyricsVisible = true) shouldBe false
        KeepScreenOnMode.LYRICS.keepsAwake(isPlaying = true, lyricsVisible = true) shouldBe true
        KeepScreenOnMode.LYRICS.keepsAwake(isPlaying = true, lyricsVisible = false) shouldBe false
        KeepScreenOnMode.PLAYER_AND_LYRICS.keepsAwake(isPlaying = true, lyricsVisible = false) shouldBe true
        KeepScreenOnMode.PLAYER_AND_LYRICS.keepsAwake(isPlaying = false, lyricsVisible = true) shouldBe false
    }

    "legacy keep_screen_on true migrates to PLAYER_AND_LYRICS" {
        val prefs = InMemorySharedPreferences(mapOf("keep_screen_on" to true))
        val loaded = PlayerStylePreferences.load(prefs)
        loaded.keepScreenOnMode shouldBe KeepScreenOnMode.PLAYER_AND_LYRICS
    }

    "save and load preserves all Metrolist player style fields and clamps ranges" {
        val prefs = InMemorySharedPreferences()
        val custom = PlayerStyleConfig(
            playerType = PlayerType.CLASSIC,
            backgroundStyle = PlayerBackgroundStyle.LIQUID,
            thumbnailStyle = PlayerThumbnailStyle.FULLSCREEN,
            sliderStyle = PlayerSliderStyle.SQUIGGLY,
            sliderThicknessDp = 24f,
            showCollapseButton = false,
            actionsAtBottom = true,
            immersivePlayer = true,
            useRoundedRectPlayButton = true,
            monochromeControls = true,
            swipeThumbnail = false,
            swipeSensitivity = 180f,
            seekDurationSeconds = 99,
            seekExtraSeconds = true,
            showLyricsOnPlayer = true,
            activeLyricsAboveArtwork = true,
            keepScreenOnMode = KeepScreenOnMode.LYRICS,
            vinylMode = true,
            ambientEdgeAura = false,
            canvasEnabled = false,
            canvasOnlineEnabled = false,
            canvasAutoScan = false,
            canvasDisableOnMobileData = true,
        )
        PlayerStylePreferences.save(prefs, custom)
        val loaded = PlayerStylePreferences.load(prefs)
        loaded.playerType shouldBe PlayerType.CLASSIC
        loaded.backgroundStyle shouldBe PlayerBackgroundStyle.LIQUID
        loaded.thumbnailStyle shouldBe PlayerThumbnailStyle.FULLSCREEN
        loaded.sliderStyle shouldBe PlayerSliderStyle.SQUIGGLY
        loaded.sliderThicknessDp shouldBe 10f
        loaded.showCollapseButton shouldBe false
        loaded.actionsAtBottom shouldBe true
        loaded.immersivePlayer shouldBe true
        loaded.useRoundedRectPlayButton shouldBe true
        loaded.monochromeControls shouldBe true
        loaded.swipeThumbnail shouldBe false
        loaded.swipeSensitivity shouldBe 100f
        loaded.seekDurationSeconds shouldBe 30
        loaded.seekExtraSeconds shouldBe true
        loaded.showLyricsOnPlayer shouldBe true
        loaded.activeLyricsAboveArtwork shouldBe true
        loaded.keepScreenOnMode shouldBe KeepScreenOnMode.LYRICS
        loaded.vinylMode shouldBe true
        loaded.ambientEdgeAura shouldBe false
        loaded.canvasEnabled shouldBe false
        loaded.canvasOnlineEnabled shouldBe false
        loaded.canvasAutoScan shouldBe false
        loaded.canvasDisableOnMobileData shouldBe true
    }

    "invalid enum strings fall back safely to defaults" {
        val prefs = InMemorySharedPreferences(
            mapOf(
                PlayerStylePreferences.KEY_PLAYER_TYPE to "UNKNOWN_TYPE",
                PlayerStylePreferences.KEY_BACKGROUND_STYLE to "NOPE",
                PlayerStylePreferences.KEY_SLIDER_STYLE to "BAD",
                PlayerStylePreferences.KEY_KEEP_SCREEN_ON_MODE to "BROKEN",
            ),
        )
        val loaded = PlayerStylePreferences.load(prefs)
        loaded.playerType shouldBe PlayerType.MODERN
        loaded.backgroundStyle shouldBe PlayerBackgroundStyle.BLURRED_ARTWORK
        loaded.sliderStyle shouldBe PlayerSliderStyle.WAVY
        loaded.keepScreenOnMode shouldBe KeepScreenOnMode.NEVER
    }
})

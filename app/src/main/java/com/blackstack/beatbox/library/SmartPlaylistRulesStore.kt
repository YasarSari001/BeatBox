package com.blackstack.beatbox.library

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** Kayıtlı akıllı liste kurallarını `BeatBoxSettings` içinde JSON olarak saklar. */
object SmartPlaylistRulesStore {

    private const val KEY = "smart_playlist_rules_v1"

    fun load(prefs: SharedPreferences): List<SmartPlaylistRule> {
        val raw = prefs.getString(KEY, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    add(
                        SmartPlaylistRule(
                            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            name = name,
                            minRating = obj.optInt("minRating", 0).coerceIn(0, 5),
                            minDurationSec = obj.optInt("minDurationSec", 0).coerceAtLeast(0),
                            maxDurationSec = obj.optInt("maxDurationSec", 0).coerceAtLeast(0),
                            addedWithinDays = obj.optInt("addedWithinDays", 0).coerceAtLeast(0),
                            neverPlayedOnly = obj.optBoolean("neverPlayedOnly", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(prefs: SharedPreferences, rules: List<SmartPlaylistRule>) {
        val array = JSONArray()
        for (rule in rules) {
            array.put(
                JSONObject().apply {
                    put("id", rule.id)
                    put("name", rule.name)
                    put("minRating", rule.minRating)
                    put("minDurationSec", rule.minDurationSec)
                    put("maxDurationSec", rule.maxDurationSec)
                    put("addedWithinDays", rule.addedWithinDays)
                    put("neverPlayedOnly", rule.neverPlayedOnly)
                }
            )
        }
        prefs.edit { putString(KEY, array.toString()) }
    }
}

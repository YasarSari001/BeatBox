package com.blackstack.beatbox.library

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Telefon ile bilgisayar arasında taşınabilen basit yedek dosyası.
 *
 * Biçim: `{"format":1,"data":{"anahtar":{"t":"s","v":"..."}}}`.
 * Türler: s = metin, i = tam sayı, l = uzun sayı, f = ondalıklı,
 * b = doğru/yanlış, a = metin kümesi.
 *
 * Yalnızca kullanıcı verileri yedeklenir: çalma listeleri, favoriler,
 * puanlar, istatistikler, söz kaymaları, seçili klasörler ve dil. Cihaza
 * özel oturum/güncelleme anahtarları dışarıda kalır.
 */
object BackupManager {
    private const val FORMAT = 1

    private fun isUserKey(key: String): Boolean =
        key == "playlists_v3" ||
            key == "favorite_ids" ||
            key == "selected_folders" ||
            key == "app_lang" ||
            key == "shake_to_shuffle" ||
            key == "shuffle_least_played" ||
            key == "min_duration" ||
            key.startsWith("stats_") ||
            key.startsWith("rating_") ||
            key.startsWith("lyrics_sync_offset_")

    /** Tercihlerden JSON metni üretir. */
    fun export(prefs: SharedPreferences): String {
        val data = JSONObject()
        prefs.all.forEach { (key, value) ->
            if (!isUserKey(key) || value == null) return@forEach
            val entry = JSONObject()
            when (value) {
                is String -> { entry.put("t", "s"); entry.put("v", value) }
                is Int -> { entry.put("t", "i"); entry.put("v", value) }
                is Long -> { entry.put("t", "l"); entry.put("v", value) }
                is Float -> { entry.put("t", "f"); entry.put("v", value.toDouble()) }
                is Boolean -> { entry.put("t", "b"); entry.put("v", value) }
                is Set<*> -> {
                    entry.put("t", "a")
                    val arr = JSONArray()
                    value.forEach { item -> if (item != null) arr.put(item.toString()) }
                    entry.put("v", arr)
                }
                else -> return@forEach
            }
            data.put(key, entry)
        }
        return JSONObject().put("format", FORMAT).put("data", data).toString()
    }

    /** JSON metnini tercihlere yazar; geçersiz dosyada false döner. */
    fun restore(prefs: SharedPreferences, json: String): Boolean {
        return try {
            val root = JSONObject(json)
            if (root.optInt("format", 0) != FORMAT) return false
            val data = root.optJSONObject("data") ?: return false
            val editor = prefs.edit()
            val keys = data.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (!isUserKey(key)) continue
                val entry = data.optJSONObject(key) ?: continue
                val raw = entry.opt("v")
                when (entry.optString("t")) {
                    "s" -> editor.putString(key, raw?.toString() ?: "")
                    "i" -> editor.putInt(key, (raw as? Number)?.toInt() ?: 0)
                    "l" -> editor.putLong(key, (raw as? Number)?.toLong() ?: 0L)
                    "f" -> editor.putFloat(key, (raw as? Number)?.toFloat() ?: 0f)
                    "b" -> editor.putBoolean(key, raw == true || raw == "true")
                    "a" -> {
                        val arr = entry.optJSONArray("v") ?: JSONArray()
                        val set = mutableSetOf<String>()
                        for (i in 0 until arr.length()) set.add(arr.optString(i))
                        editor.putStringSet(key, set)
                    }
                }
            }
            editor.apply()
            true
        } catch (e: Exception) {
            false
        }
    }
}

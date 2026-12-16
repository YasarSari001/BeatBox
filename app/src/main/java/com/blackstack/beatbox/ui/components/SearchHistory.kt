package com.blackstack.beatbox.ui.components

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Son aramalar.
 *
 * En yeni arama başta olacak şekilde en fazla [MAX_ITEMS] kayıt tutulur.
 * Kayıtlar `BeatBoxSettings` tercih dosyasında `search_history` anahtarında
 * satır sonuyla ayrılmış metin olarak saklanır.
 */
object SearchHistory {
    private const val KEY = "search_history"
    private const val MAX_ITEMS = 8

    fun load(prefs: SharedPreferences): List<String> =
        prefs.getString(KEY, "").orEmpty()
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun add(prefs: SharedPreferences, query: String) {
        val text = query.trim()
        if (text.isEmpty()) return
        val updated = (listOf(text) + load(prefs).filterNot { it.equals(text, true) })
            .take(MAX_ITEMS)
        prefs.edit { putString(KEY, updated.joinToString("\n")) }
    }

    fun clear(prefs: SharedPreferences) {
        prefs.edit { remove(KEY) }
    }
}

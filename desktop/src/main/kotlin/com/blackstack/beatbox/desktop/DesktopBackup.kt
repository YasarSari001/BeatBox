package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.AppLanguage
import com.blackstack.beatbox.backup.BackupValue
import com.blackstack.beatbox.backup.BeatBoxBackup
import java.io.File
import java.util.prefs.Preferences

/**
 * Android ve masaüstü arasında ortak `format = 1` JSON yedek yöneticisi.
 *
 * Masaüstü `Preferences` anahtarlarını taşınabilir anahtarlara eşler ve
 * Android'e özgü verileri (listeler, favoriler, puanlar, istatistikler)
 * `extrasFile` içinde kayıpsız saklar.
 */
object DesktopBackup {

    private val defaultExtrasFile: File
        get() = File(System.getProperty("user.home"), ".beatbox/synced-backup-extras.json")

    fun export(prefs: Preferences, extrasFile: File = defaultExtrasFile): String {
        val entries = linkedMapOf<String, BackupValue>()
        // Önce önceki senkronizasyondan kalan Android'e özgü verileri yükle.
        readExtras(extrasFile)?.let { entries.putAll(it) }

        prefs.get("language", null)?.let { code ->
            val enumName = AppLanguage.entries.firstOrNull { it.code.equals(code, true) || it.name.equals(code, true) }?.name
            if (enumName != null) entries["app_lang"] = BackupValue.Str(enumName)
        }
        prefs.get("eq_preset", null)?.let { entries["eq_preset"] = BackupValue.Str(it) }
        entries["eq_custom_low"] = BackupValue.FloatVal(prefs.getFloat("eq_custom_low", 0f))
        entries["eq_custom_mid"] = BackupValue.FloatVal(prefs.getFloat("eq_custom_mid", 0f))
        entries["eq_custom_high"] = BackupValue.FloatVal(prefs.getFloat("eq_custom_high", 0f))
        entries["playback_speed"] = BackupValue.FloatVal(prefs.getFloat("playback_speed", 1f))
        entries["replay_gain_enabled"] = BackupValue.Bool(prefs.getBoolean("replay_gain", false))
        entries["shake_to_shuffle"] = BackupValue.Bool(prefs.getBoolean("shake_to_shuffle", false))
        entries["keep_screen_on"] = BackupValue.Bool(prefs.getBoolean("keep_screen_on", false))
        entries["performance_mode"] = BackupValue.Bool(prefs.getBoolean("performance_mode", false))
        entries["min_duration"] = BackupValue.IntVal(prefs.getInt("min_duration_seconds", 0))
        // Şarkıya özel söz senkron kaymaları da yedeğe dahil edilir.
        runCatching {
            prefs.keys().filter { it.startsWith("lyrics_sync_offset_") }.forEach { key ->
                entries[key] = BackupValue.LongVal(prefs.getLong(key, 0L))
            }
        }

        return BeatBoxBackup.encode(entries)
    }

    fun restore(prefs: Preferences, json: String, extrasFile: File = defaultExtrasFile): Boolean {
        val entries = BeatBoxBackup.decode(json) ?: return false
        val extras = linkedMapOf<String, BackupValue>()
        for ((key, value) in entries) {
            when (key) {
                "app_lang" -> if (value is BackupValue.Str) {
                    val lang = AppLanguage.entries.firstOrNull {
                        it.name.equals(value.value, true) || it.code.equals(value.value, true)
                    }
                    if (lang != null) prefs.put("language", lang.name)
                }
                "eq_preset" -> if (value is BackupValue.Str) prefs.put("eq_preset", value.value)
                "eq_custom_low" -> if (value is BackupValue.FloatVal) prefs.putFloat("eq_custom_low", value.value)
                "eq_custom_mid" -> if (value is BackupValue.FloatVal) prefs.putFloat("eq_custom_mid", value.value)
                "eq_custom_high" -> if (value is BackupValue.FloatVal) prefs.putFloat("eq_custom_high", value.value)
                "playback_speed" -> if (value is BackupValue.FloatVal) prefs.putFloat("playback_speed", value.value)
                "replay_gain_enabled" -> if (value is BackupValue.Bool) prefs.putBoolean("replay_gain", value.value)
                "shake_to_shuffle" -> if (value is BackupValue.Bool) prefs.putBoolean("shake_to_shuffle", value.value)
                "keep_screen_on" -> if (value is BackupValue.Bool) prefs.putBoolean("keep_screen_on", value.value)
                "performance_mode" -> if (value is BackupValue.Bool) prefs.putBoolean("performance_mode", value.value)
                "min_duration" -> if (value is BackupValue.IntVal) prefs.putInt("min_duration_seconds", value.value)
                else -> {
                    if (key.startsWith("lyrics_sync_offset_") && value is BackupValue.LongVal) {
                        prefs.putLong(key, value.value)
                    } else {
                        extras[key] = value
                    }
                }
            }
        }
        if (extras.isNotEmpty()) writeExtras(extrasFile, extras)
        return true
    }

    private fun readExtras(file: File): Map<String, BackupValue>? =
        if (!file.exists()) null else runCatching { BeatBoxBackup.decode(file.readText(Charsets.UTF_8)) }.getOrNull()

    private fun writeExtras(file: File, extras: Map<String, BackupValue>) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(BeatBoxBackup.encode(extras), Charsets.UTF_8)
        }
    }
}

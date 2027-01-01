package com.blackstack.beatbox.library

import android.content.SharedPreferences
import androidx.core.content.edit
import com.blackstack.beatbox.backup.BackupValue
import com.blackstack.beatbox.backup.BeatBoxBackup

/**
 * Telefon ile bilgisayar arasında taşınabilen ortak yedek dosyası (`format = 1`).
 *
 * Kodlama ve anahtar filtreleme `:core` içindeki [BeatBoxBackup] sınıfından gelir;
 * böylece masaüstü ve Android birebir aynı `.json` dosyasını okuyup yazabilir.
 */
object BackupManager {

    /** Tercihlerden JSON metni üretir. */
    fun export(prefs: SharedPreferences): String {
        val entries = buildMap<String, BackupValue> {
            prefs.all.forEach { (key, value) ->
                if (!BeatBoxBackup.isPortableKey(key) || value == null) return@forEach
                val wrapped = when (value) {
                    is String -> BackupValue.Str(value)
                    is Int -> BackupValue.IntVal(value)
                    is Long -> BackupValue.LongVal(value)
                    is Float -> BackupValue.FloatVal(value)
                    is Boolean -> BackupValue.Bool(value)
                    is Set<*> -> BackupValue.StrSet(value.mapNotNull { it?.toString() }.toSet())
                    else -> return@forEach
                }
                put(key, wrapped)
            }
        }
        return BeatBoxBackup.encode(entries)
    }

    /** JSON metnini tercihlere yazar; geçersiz dosyada false döner. */
    fun restore(prefs: SharedPreferences, json: String): Boolean {
        val entries = BeatBoxBackup.decode(json) ?: return false
        prefs.edit {
            for ((key, value) in entries) {
                when (value) {
                    is BackupValue.Str -> putString(key, value.value)
                    is BackupValue.IntVal -> putInt(key, value.value)
                    is BackupValue.LongVal -> putLong(key, value.value)
                    is BackupValue.FloatVal -> putFloat(key, value.value)
                    is BackupValue.Bool -> putBoolean(key, value.value)
                    is BackupValue.StrSet -> putStringSet(key, value.values)
                }
            }
        }
        return true
    }
}

package com.blackstack.beatbox.desktop

import androidx.compose.ui.graphics.Color
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Windows sistem renklerini okur (kayıt defteri üzerinden).
 *
 * AUTO modunda masaüstü tema bu sınıftan yararlanır:
 * - `AppsUseLightTheme` → sistem koyu / açık modu
 * - `ColorizationColor` → kullanıcının seçtiği Windows vurgu rengi
 */
object DesktopDynamicColor {

    private const val REG_QUERY = "reg query"
    private const val HKCU = "HKCU"

    /** Sistem açık modda mı? (`true` = açık, `false` = koyu). */
    fun isLightTheme(): Boolean {
        val value = queryValue(
            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "AppsUseLightTheme",
        )
        return value == "0x1"
    }

    /** Windows vurgu rengi (açılamazsa `null`). */
    fun accentColor(): Color? {
        val value = queryValue(
            "HKCU\\Software\\Microsoft\\Windows\\DWM",
            "ColorizationColor",
        )
        return parseColor(value)
    }

    private fun queryValue(key: String, valueName: String): String? {
        return try {
            val process = ProcessBuilder("reg query", key, "/v", valueName).start()
            val result = process.inputStream.bufferedReader().readLines()
                .mapNotNull { line ->
                    val t = line.trim()
                    if (t.contains(valueName) && !t.contains("HKEY_")) t else null
                }
                .firstOrNull()
            process.waitFor()
            result
        } catch (_: Exception) {
            null
        }?.let { line ->
            // Örnek satır: "    ColorizationColor    REG_DWORD    0x22d3ee"
            val parts = line.split(Regex("\\s+"))
            parts.lastOrNull() ?: null
        }
    }

    private fun parseColor(hex: String?): Color? {
        var s = hex ?: return null
        if (s.startsWith("0x", ignoreCase = true)) s = s.substring(2)
        val int = s.toIntOrNull(16) ?: return null
        // Windows renk 0x00BBGGRR biçimindedir.
        val b = (int and 0xFF)
        val g = (int shr 8 and 0xFF)
        val r = (int shr 16 and 0xFF)
        return Color(r / 255f, g / 255f, b / 255f)
    }
}

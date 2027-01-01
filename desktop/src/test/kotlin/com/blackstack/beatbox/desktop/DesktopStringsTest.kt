package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.AppLanguage
import kotlin.test.Test
import kotlin.test.assertTrue

/** Masaüstü çeviri tablosunun 12 dilde eksiksiz ve tutarlı olduğunu doğrular. */
class DesktopStringsTest {

    private val placeholderRegex = Regex("""%(\d+\$)?[sdf]|\{[a-z0-9_]*\}""")
    private val turkishOnlyChars = Regex("""[ğĞışŞİ]""")
    private val allLangCodes = AppLanguage.entries.map { it.code }
    private val entries = desktopTranslationEntries()

    @Test
    fun `her masaustu anahtari 12 dilde dolu`() {
        val missing = mutableListOf<String>()
        for ((key, map) in entries) {
            for (code in allLangCodes) {
                if (map[code].isNullOrBlank()) missing.add("$key[$code]")
            }
        }
        assertTrue(missing.isEmpty(), "Eksik çeviriler: $missing")
    }

    @Test
    fun `yer tutucular ingilizceyle ayni`() {
        val mismatches = mutableListOf<String>()
        for ((key, map) in entries) {
            val enPlaceholders = placeholderRegex.findAll(map["en"].orEmpty())
                .map { it.value }.sorted().toList()
            for (code in allLangCodes) {
                val cur = placeholderRegex.findAll(map[code].orEmpty())
                    .map { it.value }.sorted().toList()
                if (cur != enPlaceholders) mismatches.add("$key[$code]=$cur vs en=$enPlaceholders")
            }
        }
        assertTrue(mismatches.isEmpty(), "Yer tutucu uyuşmazlıkları: $mismatches")
    }

    @Test
    fun `turkce disindaki degerlerde turkce karakter yok`() {
        val leaks = mutableListOf<String>()
        for ((key, map) in entries) {
            for (code in allLangCodes) {
                if (code == "tr") continue
                val value = map[code].orEmpty()
                if (turkishOnlyChars.containsMatchIn(value)) leaks.add("$key[$code]='$value'")
            }
        }
        assertTrue(leaks.isEmpty(), "Türkçe sızıntısı: $leaks")
    }
}

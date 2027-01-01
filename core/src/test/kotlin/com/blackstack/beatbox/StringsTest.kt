package com.blackstack.beatbox

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldNotBe

/**
 * 12 dildeki ortak çeviri tablosunun eksiksiz, yer tutucuları uyumlu ve
 * başka dillere Türkçe metin sızmadan tutulduğunu doğrular.
 */
class StringsTest : StringSpec({

    val placeholderRegex = Regex("""%(\d+\$)?[sdf]|\{[a-z0-9_]*\}""")
    val turkishOnlyChars = Regex("""[ğĞışŞİ]""")
    val allLangCodes = AppLanguage.entries.map { it.code }
    val strings = Strings(AppLanguage.EN)
    val keys = strings.translationKeys()

    "her anahtar 12 dilin tamaminda bos olmayan deger icerir" {
        val missing = mutableListOf<String>()
        for (key in keys) {
            val entry = strings.rawEntry(key)
            entry shouldNotBe null
            for (code in allLangCodes) {
                if (entry!![code].isNullOrBlank()) {
                    missing.add("$key[$code]")
                }
            }
        }
        missing.shouldBeEmpty()
    }

    "tum dillerdeki yer tutucular ingilizceyle ayni" {
        val mismatches = mutableListOf<String>()
        for (key in keys) {
            val entry = strings.rawEntry(key) ?: continue
            val enPlaceholders = placeholderRegex.findAll(entry["en"].orEmpty())
                .map { it.value }.sorted().toList()
            for (code in allLangCodes) {
                val cur = placeholderRegex.findAll(entry[code].orEmpty())
                    .map { it.value }.sorted().toList()
                if (cur != enPlaceholders) {
                    mismatches.add("$key[$code]=$cur vs en=$enPlaceholders")
                }
            }
        }
        mismatches.shouldBeEmpty()
    }

    "turkce disindaki degerlerde turkceye ozgu karakter yok" {
        val leaks = mutableListOf<String>()
        for (key in keys) {
            val entry = strings.rawEntry(key) ?: continue
            for (code in allLangCodes) {
                if (code == "tr") continue
                val value = entry[code].orEmpty()
                if (turkishOnlyChars.containsMatchIn(value)) {
                    leaks.add("$key[$code]='$value'")
                }
            }
        }
        leaks.shouldBeEmpty()
    }
})

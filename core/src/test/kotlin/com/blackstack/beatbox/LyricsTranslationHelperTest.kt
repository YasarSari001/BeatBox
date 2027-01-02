package com.blackstack.beatbox

import com.blackstack.beatbox.lyrics.LyricsTranslationHelper
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class LyricsTranslationHelperTest : StringSpec({

    "batches lines cleanly within character limit and skips blanks" {
        val lines = listOf("Hello world", "   ", "Second line here", "Third line")
        val batches = LyricsTranslationHelper.buildBatches(lines, maxChars = 100)
        batches shouldBe listOf(listOf(0, 2, 3))
    }

    "parses Google GTX response including escapes and unicode" {
        val json = """[[["Merhaba \"dünya\"\n","Hello \"world\"\n",null,null,1],["İkinci satır","Second line",null,null,1]],null,"en"]"""
        LyricsTranslationHelper.parseGtxResponse(json) shouldBe "Merhaba \"dünya\"\nİkinci satır"
    }

    "validates line count when splitting translated batch" {
        LyricsTranslationHelper.splitBatchTranslation("Bir\nİki\nÜç", 3) shouldBe listOf("Bir", "İki", "Üç")
        LyricsTranslationHelper.splitBatchTranslation("Bir\nİki", 3) shouldBe null
    }
})

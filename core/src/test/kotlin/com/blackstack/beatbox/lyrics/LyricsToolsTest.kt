package com.blackstack.beatbox.lyrics

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LyricsToolsTest {

    @Test
    fun `serializes synced lyrics with metadata and offset`() {
        val output = LrcSerializer.serialize(
            lines = listOf(
                0L to "İlk satır",
                65_230L to "İkinci\nsatır",
            ),
            offsetMs = -250L,
            title = "Şarkı",
            artist = "Sanatçı",
            album = "Albüm",
        )
        output shouldBe """
            [ti:Şarkı]
            [ar:Sanatçı]
            [al:Albüm]
            [offset:-250]
            [00:00.00]İlk satır
            [01:05.23]İkinci satır
        """.trimIndent()
    }

    @Test
    fun `estimates leading silence within safe bounds`() {
        val envelope = FloatArray(40) { if (it < 4) 0.02f else 0.5f }
        // 4 / 40 * 100_000 = 10_000 ms
        IntroSilenceEstimator.estimateLeadingSilenceMs(envelope, 100_000L) shouldBe 10_000L

        val immediate = FloatArray(40) { 0.4f }
        IntroSilenceEstimator.estimateLeadingSilenceMs(immediate, 100_000L) shouldBe 0L

        val mostlySilent = FloatArray(40) { if (it < 25) 0.01f else 0.5f }
        IntroSilenceEstimator.estimateLeadingSilenceMs(mostlySilent, 100_000L) shouldBe 0L
    }
}

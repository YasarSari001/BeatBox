package com.blackstack.beatbox

import com.blackstack.beatbox.audio.TrimSelection
import com.blackstack.beatbox.audio.WavHeaderWriter
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class AudioTrimMathTest : StringSpec({

    "clamps trim selection and enforces minimum clip length" {
        val sel = TrimSelection(startMs = -500L, endMs = 200L, durationMs = 10_000L).clamped()
        sel.startMs shouldBe 0L
        sel.endMs shouldBe TrimSelection.MIN_CLIP_MS
        sel.clipDurationMs shouldBe TrimSelection.MIN_CLIP_MS

        val overflow = TrimSelection(startMs = 9_800L, endMs = 12_000L, durationMs = 10_000L).clamped()
        overflow.startMs shouldBe 9_000L
        overflow.endMs shouldBe 10_000L
    }

    "builds valid 44-byte RIFF WAVE PCM header" {
        val header = WavHeaderWriter.buildHeader(pcmByteLength = 44_100 * 4, sampleRate = 44_100, channels = 2)
        header.size shouldBe 44
        String(header.copyOfRange(0, 4)) shouldBe "RIFF"
        String(header.copyOfRange(8, 12)) shouldBe "WAVE"
        String(header.copyOfRange(12, 16)) shouldBe "fmt "
        String(header.copyOfRange(36, 40)) shouldBe "data"
    }
})

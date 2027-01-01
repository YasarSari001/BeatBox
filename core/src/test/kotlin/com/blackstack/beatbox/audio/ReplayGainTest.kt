package com.blackstack.beatbox.audio

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class ReplayGainTest : StringSpec({

    "metin dB degerlerini guvenle ayristirir ve sinirlar" {
        ReplayGain.parseGainDb("-6.0 dB") shouldBe -6.0f
        ReplayGain.parseGainDb("+2,5 dB") shouldBe 2.5f
        ReplayGain.parseGainDb("-40 dB") shouldBe -18f
        ReplayGain.parseGainDb("+30 dB") shouldBe 12f
        ReplayGain.parseGainDb("yok") shouldBe null
    }

    "dB carpan hesabi dogrudur" {
        ReplayGain.gainMultiplier(null) shouldBe 1f
        ReplayGain.gainMultiplier(0f) shouldBe (1f plusOrMinus 0.001f)
        ReplayGain.gainMultiplier(-6.02f) shouldBe (0.5f plusOrMinus 0.02f)
        ReplayGain.gainMultiplier(6.02f) shouldBe (2f plusOrMinus 0.02f)
    }

    "vorbis ve id3v2 txxx basliklarindan kazanc okur" {
        val vorbis = "HEADER\u0000REPLAYGAIN_TRACK_GAIN=-4.25 dB\nOTHER=1".toByteArray(Charsets.ISO_8859_1)
        ReplayGain.extractGainDbFromHeader(vorbis) shouldBe -4.25f

        val id3 = "TXXX\u0000\u0000\u0000\u0020\u0000\u0000\u0003REPLAYGAIN_TRACK_GAIN\u0000+1.5 dB\u0000".toByteArray(Charsets.ISO_8859_1)
        ReplayGain.extractGainDbFromHeader(id3) shouldBe 1.5f

        val albumFallback = "REPLAYGAIN_ALBUM_GAIN=-3.0 dB".toByteArray(Charsets.ISO_8859_1)
        ReplayGain.extractGainDbFromHeader(albumFallback) shouldBe -3.0f

        ReplayGain.extractGainDbFromHeader("no tags here".toByteArray()) shouldBe null
    }
})

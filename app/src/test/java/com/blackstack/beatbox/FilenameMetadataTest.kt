package com.blackstack.beatbox

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import com.blackstack.beatbox.metadata.cleanDisplayTitle
import com.blackstack.beatbox.metadata.parseFilenameMetadata
import com.blackstack.beatbox.metadata.stripParentheticals

/**
 * Dosya adı çözümlemesinin ve gereksiz ID3 yazımını engelleyen karşılaştırmanın
 * birim testleri.
 */
class FilenameMetadataTest : StringSpec({

    "sanatçı ve başlık tire ile ayrılır" {
        val parsed = parseFilenameMetadata("Daft Punk - Get Lucky")

        parsed?.artist shouldBe "Daft Punk"
        parsed?.title shouldBe "Get Lucky"
    }

    "sanatçısız dosya adında yalnızca başlık döner" {
        val parsed = parseFilenameMetadata("Get Lucky")

        parsed?.artist shouldBe null
        parsed?.title shouldBe "Get Lucky"
    }

    "parça numarası sanatçı sanılmaz" {
        val parsed = parseFilenameMetadata("01 - Get Lucky")

        parsed?.artist shouldBe null
        parsed?.title shouldBe "Get Lucky"
    }

    "noktalı parça numarası atılır" {
        val parsed = parseFilenameMetadata("07. Get Lucky")

        parsed?.artist shouldBe null
        parsed?.title shouldBe "Get Lucky"
    }

    "parça numarası ve sanatçı birlikte çözülür" {
        val parsed = parseFilenameMetadata("01 - Daft Punk - Get Lucky")

        parsed?.artist shouldBe "Daft Punk"
        parsed?.title shouldBe "Get Lucky"
    }

    "kısa çizgi ayırıcısı da kabul edilir" {
        val parsed = parseFilenameMetadata("Daft Punk \u2013 Get Lucky")

        parsed?.artist shouldBe "Daft Punk"
        parsed?.title shouldBe "Get Lucky"
    }

    "uzun çizgi ayırıcısı da kabul edilir" {
        val parsed = parseFilenameMetadata("Daft Punk \u2014 Get Lucky")

        parsed?.artist shouldBe "Daft Punk"
        parsed?.title shouldBe "Get Lucky"
    }

    "ilk ayırıcıdan sonrası başlığın parçasıdır" {
        val parsed = parseFilenameMetadata("Daft Punk - Get Lucky - Live")

        parsed?.artist shouldBe "Daft Punk"
        parsed?.title shouldBe "Get Lucky - Live"
    }

    "boş dosya adı çözümlenmez" {
        parseFilenameMetadata("   ") shouldBe null
    }

    "başlığı boş bırakan dosya adı çözümlenmez" {
        parseFilenameMetadata("Daft Punk - ") shouldBe null
    }

    "görünen başlıktan tanıtım etiketleri atılır" {
        cleanDisplayTitle("Get Lucky (Official Video)") shouldBe "Get Lucky"
        cleanDisplayTitle("Get Lucky [Official Audio]") shouldBe "Get Lucky"
        cleanDisplayTitle("Get Lucky (Lyrics)") shouldBe "Get Lucky"
        cleanDisplayTitle("Get Lucky - Official Video") shouldBe "Get Lucky"
    }

    "içerik belirten parantezler korunur" {
        cleanDisplayTitle("Get Lucky (Live)") shouldBe "Get Lucky (Live)"
        cleanDisplayTitle("Get Lucky (feat. Pharrell)") shouldBe "Get Lucky (feat. Pharrell)"
        cleanDisplayTitle("Get Lucky (Remix)") shouldBe "Get Lucky (Remix)"
    }

    "temiz başlık değişmeden kalır" {
        cleanDisplayTitle("Get Lucky") shouldBe "Get Lucky"
    }

    "stripParentheticals tüm parantez ve köşeli parantez içeriklerini kaldırır" {
        stripParentheticals("Song (Official Video)") shouldBe "Song"
        stripParentheticals("Song [Remix 2024]") shouldBe "Song"
        stripParentheticals("Song {Acoustic}") shouldBe "Song"
        stripParentheticals("Song （Live）") shouldBe "Song"
        stripParentheticals("Song 【HD】") shouldBe "Song"
        stripParentheticals("Song (Live (2024)) [Remastered]") shouldBe "Song"
        stripParentheticals("Song - (feat. Guest)") shouldBe "Song"
        stripParentheticals("(Intro)") shouldBe "Intro"
        stripParentheticals("<unknown>") shouldBe "<unknown>"
    }
})

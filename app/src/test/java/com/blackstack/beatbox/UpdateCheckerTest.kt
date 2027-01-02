package com.blackstack.beatbox

import com.blackstack.beatbox.updates.UpdateChecker
import com.blackstack.beatbox.updates.UpdateInfo
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/**
 * update.json ayrıştırması org.json kullandığı için JVM birim testlerinde
 * çalıştırılamıyor (Android stub'ları); burada yalnızca sürüm karşılaştırması
 * doğrulanır.
 */
class UpdateCheckerTest : StringSpec({

    "sürüm karşılaştırması mevcut sürümden büyükse güncelleme vardır" {
        val current = BuildConfig.VERSION_CODE
        UpdateChecker.isNewer(UpdateInfo(current + 1, "yeni", "https://e/x.apk", "")) shouldBe true
        UpdateChecker.isNewer(UpdateInfo(current, "aynı", "https://e/x.apk", "")) shouldBe false
        UpdateChecker.isNewer(UpdateInfo(current - 1, "eski", "https://e/x.apk", "")) shouldBe false
    }

    "resolveDownloadUrl latest bağlantısını sürüme özel etikete çevirir" {
        val latest = "https://github.com/YasarSari001/BeatBox/releases/latest/download/BeatBox.apk"
        UpdateChecker.resolveDownloadUrl(UpdateInfo(71, "3.9.59", latest, "")) shouldBe
            "https://github.com/YasarSari001/BeatBox/releases/download/v3.9.59/BeatBox.apk"

        UpdateChecker.resolveDownloadUrl(UpdateInfo(71, "v3.9.59", latest, "")) shouldBe
            "https://github.com/YasarSari001/BeatBox/releases/download/v3.9.59/BeatBox.apk"

        val tagged = "https://github.com/YasarSari001/BeatBox/releases/download/v3.9.59/BeatBox.apk"
        UpdateChecker.resolveDownloadUrl(UpdateInfo(71, "3.9.59", tagged, "")) shouldBe tagged

        val external = "https://example.com/custom/BeatBox.apk"
        UpdateChecker.resolveDownloadUrl(UpdateInfo(71, "3.9.59", external, "")) shouldBe external
    }

    "isRedirectOrOk yalnızca başarılı ve yönlendirme HTTP kodlarını kabul eder" {
        UpdateChecker.isRedirectOrOk(200) shouldBe true
        UpdateChecker.isRedirectOrOk(302) shouldBe true
        UpdateChecker.isRedirectOrOk(307) shouldBe true
        UpdateChecker.isRedirectOrOk(404) shouldBe false
        UpdateChecker.isRedirectOrOk(500) shouldBe false
    }
})

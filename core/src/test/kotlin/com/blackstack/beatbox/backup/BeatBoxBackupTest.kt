package com.blackstack.beatbox.backup

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BeatBoxBackupTest : StringSpec({

    "tum veri turleri kayipsiz kodlanir ve cozulur" {
        val original = mapOf(
            "app_lang" to BackupValue.Str("tr"),
            "min_duration" to BackupValue.IntVal(30),
            "stats_total_seconds" to BackupValue.LongVal(12_345L),
            "eq_custom_low" to BackupValue.FloatVal(3.5f),
            "replay_gain_enabled" to BackupValue.Bool(true),
            "canvas_enabled" to BackupValue.Bool(true),
            "canvas_online_enabled" to BackupValue.Bool(true),
            "canvas_auto_scan" to BackupValue.Bool(false),
            "canvas_disable_mobile_data" to BackupValue.Bool(false),
            "favorite_ids" to BackupValue.StrSet(setOf("10", "20")),
            "playlists_v3" to BackupValue.Str("[{\"name\":\"Test \\\"1\\\"\"}]"),
            "ignored_private_key" to BackupValue.Str("secret"),
        )
        val json = BeatBoxBackup.encode(original)
        val decoded = BeatBoxBackup.decode(json)

        decoded shouldBe original.filterKeys { it != "ignored_private_key" }
    }

    "gecersiz format veya bozuk json null doner" {
        BeatBoxBackup.decode("""{"format":99,"data":{}}""") shouldBe null
        BeatBoxBackup.decode("not json") shouldBe null
    }
})

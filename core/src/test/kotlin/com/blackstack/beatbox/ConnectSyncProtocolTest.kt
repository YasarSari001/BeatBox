package com.blackstack.beatbox

import com.blackstack.beatbox.backup.BeatBoxBackup
import com.blackstack.beatbox.connect.ConnectProtocol
import com.blackstack.beatbox.connect.ConnectTrackItem
import com.blackstack.beatbox.connect.HandoffPayload
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ConnectSyncProtocolTest : StringSpec({

    "encodes and decodes handoff payload round-trip" {
        val payload = HandoffPayload("Midnight \"Echo\"", "Artist A", "echo.mp3", 42_500L, true)
        ConnectProtocol.decodeHandoff(ConnectProtocol.encodeHandoff(payload)) shouldBe payload
    }

    "encodes and decodes track list round-trip" {
        val list = listOf(
            ConnectTrackItem(0, "Song One", "Artist 1", "Album", "one.mp3", 4_200_000L, 210.5),
            ConnectTrackItem(1, "Song Two", "Artist 2", "Album 2", "two.wav", 8_100_000L, 180.0),
        )
        ConnectProtocol.decodeTrackList(ConnectProtocol.encodeTrackList(list)) shouldBe list
    }

    "new session settings keys are portable in backup" {
        BeatBoxBackup.isPortableKey("audio_dsp_config_v2") shouldBe true
        BeatBoxBackup.isPortableKey("spatial_reverb_preset") shouldBe true
        BeatBoxBackup.isPortableKey("night_drc_enabled") shouldBe true
        BeatBoxBackup.isPortableKey("weekly_goal_plays") shouldBe true
        BeatBoxBackup.isPortableKey("smart_folder_watcher") shouldBe true
    }
})

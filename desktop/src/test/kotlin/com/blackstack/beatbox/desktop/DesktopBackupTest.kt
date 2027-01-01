package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.backup.BackupValue
import com.blackstack.beatbox.backup.BeatBoxBackup
import java.io.File
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopBackupTest {

    @Test
    fun `yedek disa ve ice aktarimda masaustu ve android anahtarlarini korur`() {
        val prefs = Preferences.userRoot().node("beatbox-backup-test-${System.nanoTime()}")
        val extras = File.createTempFile("beatbox-extras-", ".json")
        try {
            val incoming = BeatBoxBackup.encode(
                mapOf(
                    "app_lang" to BackupValue.Str("TR"),
                    "eq_preset" to BackupValue.Str("CUSTOM"),
                    "eq_custom_low" to BackupValue.FloatVal(4.5f),
                    "replay_gain_enabled" to BackupValue.Bool(true),
                    "min_duration" to BackupValue.IntVal(45),
                    "favorite_ids" to BackupValue.StrSet(setOf("1", "2")),
                )
            )

            assertTrue(DesktopBackup.restore(prefs, incoming, extras))
            assertEquals("TR", prefs.get("language", ""))
            assertEquals("CUSTOM", prefs.get("eq_preset", ""))
            assertEquals(4.5f, prefs.getFloat("eq_custom_low", 0f))
            assertTrue(prefs.getBoolean("replay_gain", false))
            assertEquals(45, prefs.getInt("min_duration_seconds", 0))

            val exported = BeatBoxBackup.decode(DesktopBackup.export(prefs, extras))!!
            assertEquals(BackupValue.StrSet(setOf("1", "2")), exported["favorite_ids"])
            assertEquals(BackupValue.Bool(true), exported["replay_gain_enabled"])
        } finally {
            prefs.removeNode()
            extras.delete()
        }
    }
}

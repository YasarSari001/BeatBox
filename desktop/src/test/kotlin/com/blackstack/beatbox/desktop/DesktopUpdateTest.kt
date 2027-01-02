package com.blackstack.beatbox.desktop

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/*
 * update.json ayrıştırmasının masaüstü tarafı.
 *
 * Ağa çıkmadan yalnızca gövde ayrıştırması sınanır: Android'deki
 * UpdateCheckerTest ile aynı yaklaşım.
 */
class DesktopUpdateTest {

    @Test
    fun `duz json alanlarini okur`() {
        val body = """
            {
              "versionCode": 15,
              "versionName": "3.9.3",
              "apkUrl": "https://e/x.apk",
              "changelog": "BeatBox 3.9.3\n• İlk satır\n• İkinci satır"
            }
        """.trimIndent()

        val update = DesktopUpdateChecker.parseManifest(body)

        assertEquals(15, update?.versionCode)
        assertEquals("3.9.3", update?.versionName)
        assertEquals("BeatBox 3.9.3\n• İlk satır\n• İkinci satır", update?.changelog)
    }

    @Test
    fun `kacis dizileri cozulur`() {
        val body = """{"versionCode": 16, "versionName": "3.9.4", "changelog": "Tırnak: \"x\" \\ ters"}"""

        val update = DesktopUpdateChecker.parseManifest(body)

        assertEquals("Tırnak: \"x\" \\ ters", update?.changelog)
    }

    @Test
    fun `versionCode yoksa null doner`() {
        assertNull(DesktopUpdateChecker.parseManifest("""{"versionName": "3.9.4"}"""))
        assertNull(DesktopUpdateChecker.parseManifest("bozuk json"))
    }

    @Test
    fun `yalnizca daha yeni surum guncelleme sayilir`() {
        val current = DesktopUpdateChecker.VERSION_CODE
        fun update(code: Int) = DesktopUpdate(code, "x", "")

        assertEquals(true, DesktopUpdateChecker.isNewer(update(current + 1)))
        assertEquals(false, DesktopUpdateChecker.isNewer(update(current)))
        assertEquals(false, DesktopUpdateChecker.isNewer(update(current - 1)))
    }

    @Test
    fun `sema disi govdede versionName koda duser`() {
        val update = DesktopUpdateChecker.parseManifest("""{"versionCode": 14}""")

        assertEquals("14", update?.versionName)
        assertEquals("", update?.changelog)
        assertNull(update?.sha256)
    }

    @Test
    fun `sha256 ozet ayristirma ve dogrulama calisir`() {
        val file = File.createTempFile("beatbox-hash-test-", ".bin")
        try {
            file.writeBytes("beatbox".toByteArray(Charsets.UTF_8))
            val expected = DesktopUpdateChecker.computeSha256(file)
            assertEquals(64, expected.length)
            assertTrue(DesktopUpdateChecker.verifySha256(file, "$expected  BeatBox-windows.exe"))
            assertTrue(DesktopUpdateChecker.verifySha256(file, "sha256:${expected.uppercase()}"))
            assertFalse(DesktopUpdateChecker.verifySha256(file, "0".repeat(64)))
            assertEquals(
                expected,
                DesktopUpdateChecker.parseReleaseAssetSha256(
                    """{"assets":[{"name":"BeatBox-windows.exe","digest":"sha256:$expected"}]}""",
                ),
            )
            assertNull(DesktopUpdateChecker.parseSha256("invalid"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `windows guncelleyici betigi eski kurulumu kapatip kurulum sonrasi Neuro yu baslatir`() {
        val script = DesktopUpdateChecker.buildWindowsUpdaterScript(
            pid = 4242L,
            installerPath = "C:\\Users\\Test's\\AppData\\Local\\Temp\\Neuro-update-1.exe",
            localAppDataDir = "C:\\Users\\Test's\\AppData\\Local",
            errorLogPath = "C:\\Users\\Test's\\AppData\\Local\\Temp\\neuro-update-error.log",
        )

        assertTrue("4242" in script)
        assertTrue("C:\\Users\\Test''s\\AppData\\Local\\Temp\\Neuro-update-1.exe" in script)
        assertTrue("-Wait -PassThru" in script)
        assertTrue("Neuro\\Neuro.exe" in script)
        assertTrue("BeatBox\\" in script)
        assertTrue("neuro-update-error.log" in script)
    }

    @Test
    fun `cleanupTempInstallers yalnizca esik sureyi gecen gecici dosyalari siler`() {
        val tmp = File(System.getProperty("java.io.tmpdir"))
        val oldExe = File.createTempFile("Neuro-update-test-", ".exe", tmp)
        val freshExe = File.createTempFile("Neuro-update-test-fresh-", ".exe", tmp)
        val oldPs1 = File.createTempFile("Neuro-updater-test-", ".ps1", tmp)
        try {
            oldExe.setLastModified(System.currentTimeMillis() - 600_000L)
            oldPs1.setLastModified(System.currentTimeMillis() - 600_000L)
            freshExe.setLastModified(System.currentTimeMillis())

            val removed = DesktopUpdateChecker.cleanupTempInstallers(minAgeMs = 120_000L)
            assertTrue(removed >= 2)
            assertFalse(oldExe.exists())
            assertFalse(oldPs1.exists())
            assertTrue(freshExe.exists())
        } finally {
            oldExe.delete()
            freshExe.delete()
            oldPs1.delete()
        }
    }

    @Test
    fun `surume ozel yayin adresleri ve http durum kontrolu dogru calisir`() {
        assertEquals(
            "https://github.com/YasarSari001/BeatBox/releases/download/v3.9.59/BeatBox-windows.exe",
            DesktopUpdateChecker.downloadUrlFor("3.9.59"),
        )
        assertEquals(
            "https://github.com/YasarSari001/BeatBox/releases/download/v3.9.59/BeatBox-windows.exe",
            DesktopUpdateChecker.downloadUrlFor("v3.9.59"),
        )
        assertEquals(DesktopUpdateChecker.DOWNLOAD_URL, DesktopUpdateChecker.downloadUrlFor("   "))

        assertEquals(
            "https://github.com/YasarSari001/BeatBox/releases/download/v3.9.59/BeatBox-windows.exe.sha256",
            DesktopUpdateChecker.checksumUrlFor("3.9.59"),
        )
        assertEquals(DesktopUpdateChecker.CHECKSUM_URL, DesktopUpdateChecker.checksumUrlFor(""))

        assertEquals(
            "https://api.github.com/repos/YasarSari001/BeatBox/releases/tags/v3.9.59",
            DesktopUpdateChecker.releaseApiUrlFor("v3.9.59"),
        )
        assertEquals(
            "https://api.github.com/repos/YasarSari001/BeatBox/releases/latest",
            DesktopUpdateChecker.releaseApiUrlFor(" "),
        )

        assertTrue(DesktopUpdateChecker.isRedirectOrOk(200))
        assertTrue(DesktopUpdateChecker.isRedirectOrOk(302))
        assertTrue(DesktopUpdateChecker.isRedirectOrOk(307))
        assertFalse(DesktopUpdateChecker.isRedirectOrOk(404))
        assertFalse(DesktopUpdateChecker.isRedirectOrOk(500))
    }
}

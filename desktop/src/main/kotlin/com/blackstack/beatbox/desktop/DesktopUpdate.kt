package com.blackstack.beatbox.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.util.Base64

/*
 * Masaüstü güncelleme denetimi.
 *
 * Android sürümüyle aynı `update.json` dosyası okunur: oradaki versionCode
 * bu uygulamanın sürüm koduyla karşılaştırılır. İndirme adresi dosyadan
 * gelmez; yayın dosyalarının adları sürümden bağımsız olduğu için
 * (BeatBox-windows.exe) adres her sürümde geçerli kalır.
 */

/** `update.json` içindeki yayın bilgisi. */
data class DesktopUpdate(
    val versionCode: Int,
    val versionName: String,
    val changelog: String,
    val sha256: String? = null,
)

object DesktopUpdateChecker {
    /**
     * Uygulamanın kendi sürümü. Değerler elle tutulmaz: build sırasında
     * `version.properties` dosyasından üretilen `BeatBoxVersion`'dan gelir.
     */
    const val VERSION_CODE = BeatBoxVersion.CODE
    const val VERSION_NAME = BeatBoxVersion.NAME

    /**
     * Sabit asset adı: her yeni sürümde aynı dosya adı yüklendiği için bu
     * adres sürümden bağımsız olarak çalışır.
     */
    const val DOWNLOAD_URL =
        "https://github.com/YasarSari001/BeatBox/releases/latest/download/BeatBox-windows.exe"

    /** Kurulum dosyasının SHA-256 doğrulama dosyası (aynı yayında bulunur). */
    const val CHECKSUM_URL =
        "https://github.com/YasarSari001/BeatBox/releases/latest/download/BeatBox-windows.exe.sha256"

    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/YasarSari001/BeatBox/releases/latest"

    private const val RELEASES_DOWNLOAD_BASE_URL =
        "https://github.com/YasarSari001/BeatBox/releases/download"

    private const val RELEASE_TAG_API_BASE_URL =
        "https://api.github.com/repos/YasarSari001/BeatBox/releases/tags"

    private const val INSTALLER_ASSET_NAME = "BeatBox-windows.exe"

    fun downloadUrlFor(versionName: String): String {
        val tag = versionName.trim().removePrefix("v")
        return if (tag.isNotBlank()) {
            "$RELEASES_DOWNLOAD_BASE_URL/v$tag/$INSTALLER_ASSET_NAME"
        } else {
            DOWNLOAD_URL
        }
    }

    fun checksumUrlFor(versionName: String): String {
        val tag = versionName.trim().removePrefix("v")
        return if (tag.isNotBlank()) {
            "$RELEASES_DOWNLOAD_BASE_URL/v$tag/$INSTALLER_ASSET_NAME.sha256"
        } else {
            CHECKSUM_URL
        }
    }

    internal fun releaseApiUrlFor(versionName: String): String {
        val tag = versionName.trim().removePrefix("v")
        return if (tag.isNotBlank()) {
            "$RELEASE_TAG_API_BASE_URL/v$tag"
        } else {
            LATEST_RELEASE_API_URL
        }
    }

    internal fun isRedirectOrOk(code: Int): Boolean =
        code in 200..299 || code == 301 || code == 302 || code == 303 || code == 307 || code == 308

    /** Sürüm dosyası; Android tarafıyla aynı kaynak. */
    private const val MANIFEST_URL =
        "https://raw.githubusercontent.com/YasarSari001/BeatBox/main/update.json"

    /**
     * Öncelikli kaynak: raw.githubusercontent.com dosyayı dakikalarca
     * önbellekte tutabildiği için GitHub Contents API'si önce denenir.
     */
    private const val API_URL =
        "https://api.github.com/repos/YasarSari001/BeatBox/contents/update.json"

    private const val USER_AGENT = "BeatBox-Desktop"

    /** Geçici kurulum dosyalarının ad kalıbı (temizlik için ortak tutulur). */
    private const val INSTALLER_PREFIX = "Neuro-update-"
    private const val LEGACY_INSTALLER_PREFIX = "BeatBox-update-"
    private const val INSTALLER_SUFFIX = ".exe"
    private const val UPDATER_SCRIPT_PREFIX = "Neuro-updater-"
    private const val UPDATER_SCRIPT_SUFFIX = ".ps1"
    private const val UPDATE_ERROR_LOG = "neuro-update-error.log"

    /** Denetimin sonucu; Hakkında ekranında gösterilir. */
    sealed interface Result {
        data class Available(val update: DesktopUpdate) : Result
        data object PendingRelease : Result
        data object UpToDate : Result
        data object Failed : Result
    }

    private enum class AssetStatus { PUBLISHED, NOT_PUBLISHED, ERROR }

    /** Ağdan sürüm dosyasını okuyup karşılaştırır. */
    suspend fun check(): Result = withContext(Dispatchers.IO) {
        val body = fetchBody() ?: return@withContext Result.Failed
        val update = parseManifest(body) ?: return@withContext Result.Failed
        if (!isNewer(update)) return@withContext Result.UpToDate
        when (checkAssetStatus(downloadUrlFor(update.versionName))) {
            AssetStatus.PUBLISHED -> Result.Available(update)
            AssetStatus.NOT_PUBLISHED -> Result.PendingRelease
            AssetStatus.ERROR -> Result.Failed
        }
    }

    private fun checkAssetStatus(url: String): AssetStatus {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = connection.responseCode
            when {
                isRedirectOrOk(code) -> AssetStatus.PUBLISHED
                code == 404 || code == 410 -> AssetStatus.NOT_PUBLISHED
                else -> AssetStatus.ERROR
            }
        } catch (e: Exception) {
            AssetStatus.ERROR
        } finally {
            connection?.disconnect()
        }
    }

    /** Yayındaki sürüm bu uygulamadan yeni mi? */
    fun isNewer(update: DesktopUpdate): Boolean = update.versionCode > VERSION_CODE

    /**
     * Kurulum paketini indirir ve geçici dosyayı döner.
     *
     * `onProgress` 0..1 arasında ilerleme bildirir; iptal edilirse yarım kalan
     * dosya silinir.
     */
    suspend fun downloadInstaller(
        expectedSha256: String? = null,
        versionName: String? = null,
        onProgress: suspend (Float) -> Unit,
    ): File =
        withContext(Dispatchers.IO) {
            val targetUrl = versionName?.takeIf { it.isNotBlank() }?.let(::downloadUrlFor) ?: DOWNLOAD_URL
            val target = File.createTempFile(INSTALLER_PREFIX, INSTALLER_SUFFIX)
            var connection: HttpURLConnection? = null
            try {
                connection = (URI.create(targetUrl).toURL().openConnection() as HttpURLConnection)
                    .apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", USER_AGENT)
                        setRequestProperty("Accept", "application/octet-stream")
                        setRequestProperty("Cache-Control", "no-cache")
                    }
                if (connection.responseCode !in 200..299) {
                    throw IOException("HTTP ${connection.responseCode}")
                }
                val total = connection.contentLengthLong
                connection.inputStream.use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0) {
                                onProgress((written.toDouble() / total).toFloat().coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                val expectedHash = expectedSha256?.let(::parseSha256)
                    ?: fetchExpectedSha256(versionName)
                    ?: throw SecurityException("Missing SHA-256 checksum for installer")
                if (!verifySha256(target, expectedHash)) {
                    throw SecurityException("Installer SHA-256 checksum mismatch")
                }
                target
            } catch (e: Throwable) {
                target.delete()
                throw e
            } finally {
                connection?.disconnect()
            }
        }

    /** Dosyanın SHA-256 özetini küçük harf hex olarak hesaplar. */
    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Dosyanın SHA-256 özeti beklenen değerle eşleşiyor mu? */
    fun verifySha256(file: File, expectedHash: String): Boolean {
        val normalized = parseSha256(expectedHash) ?: return false
        return computeSha256(file).equals(normalized, ignoreCase = true)
    }

    /** `sha256sum` çıktısı, `sha256:...` öneki veya düz hex metninden özeti ayıklar. */
    fun parseSha256(text: String): String? =
        SHA256_REGEX.find(text)?.value?.lowercase()

    /** GitHub Releases API JSON yanıtındaki hedef asset'in `digest` özetini okur. */
    fun parseReleaseAssetSha256(json: String, assetName: String = INSTALLER_ASSET_NAME): String? {
        val idx = json.indexOf("\"$assetName\"")
        if (idx < 0) return null
        val tail = json.substring(idx)
        val digestMatch = ASSET_DIGEST_REGEX.find(tail) ?: return null
        return parseSha256(digestMatch.groupValues[1])
    }

    private fun fetchExpectedSha256(versionName: String? = null): String? {
        val sidecarUrl = versionName?.takeIf { it.isNotBlank() }?.let(::checksumUrlFor) ?: CHECKSUM_URL
        val fromSidecar = readText("$sidecarUrl?ts=${System.currentTimeMillis()}")
            ?.let(::parseSha256)
        if (fromSidecar != null) return fromSidecar
        val apiUrl = versionName?.takeIf { it.isNotBlank() }?.let(::releaseApiUrlFor) ?: LATEST_RELEASE_API_URL
        val releaseJson = readText(
            "$apiUrl?ts=${System.currentTimeMillis()}",
            "application/vnd.github+json",
        ) ?: return null
        return parseReleaseAssetSha256(releaseJson, INSTALLER_ASSET_NAME)
    }

    /**
     * İndirilen kurulum paketini uygulama kapandıktan sonra başlatır.
     *
     * Kurulum dosyaları çalışan uygulama tarafından kilitli olduğu için önce
     * bu sürecin ve varsa tepside bekleyen diğer Neuro/BeatBox örneklerinin
     * bitmesi beklenir; ardından kurulum bitene dek beklenip başarılı olursa
     * yeni Neuro sürümü otomatik yeniden başlatılır.
     */
    fun installAfterExit(installer: File): Boolean = runCatching {
        val pid = ProcessHandle.current().pid()
        val path = installer.absolutePath
        val helper = if (isWindows()) {
            val localAppData = System.getenv("LOCALAPPDATA")
                ?: File(System.getProperty("user.home"), "AppData\\Local").absolutePath
            val errorLog = File(System.getProperty("java.io.tmpdir"), UPDATE_ERROR_LOG).absolutePath
            val script = buildWindowsUpdaterScript(
                pid = pid,
                installerPath = path,
                localAppDataDir = localAppData,
                errorLogPath = errorLog,
            )
            val scriptFile = File.createTempFile(UPDATER_SCRIPT_PREFIX, UPDATER_SCRIPT_SUFFIX)
            val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
            scriptFile.writeBytes(bom + script.toByteArray(Charsets.UTF_8))
            listOf(
                "powershell.exe",
                "-NoProfile",
                "-NonInteractive",
                "-WindowStyle",
                "Hidden",
                "-ExecutionPolicy",
                "Bypass",
                "-File",
                scriptFile.absolutePath,
            )
        } else {
            listOf(
                "sh",
                "-c",
                "while kill -0 \"\$1\" 2>/dev/null; do sleep 1; done; \"\$2\" &",
                "_",
                pid.toString(),
                path,
            )
        }
        ProcessBuilder(helper).start()
        true
    }.getOrDefault(false)

    /**
     * Windows'ta güncelleme kurulumunu uygulama kapandıktan sonra güvenli ve
     * senkron biçimde çalıştırıp bitince Neuro'yu yeniden başlatan PowerShell betiği.
     */
    internal fun buildWindowsUpdaterScript(
        pid: Long,
        installerPath: String,
        localAppDataDir: String,
        errorLogPath: String,
    ): String {
        fun psQuote(raw: String): String = "'${raw.replace("'", "''")}'"
        val qInstaller = psQuote(installerPath)
        val qLocalAppData = psQuote(localAppDataDir)
        val qErrorLog = psQuote(errorLogPath)
        return """
            ${'$'}ErrorActionPreference = 'Continue'
            ${'$'}installer = $qInstaller
            ${'$'}localAppData = $qLocalAppData
            ${'$'}errorLog = $qErrorLog
            try {
                ${'$'}deadline = (Get-Date).AddSeconds(15)
                while ((Get-Date) -lt ${'$'}deadline) {
                    ${'$'}proc = Get-Process -Id $pid -ErrorAction SilentlyContinue
                    if (${'$'}null -eq ${'$'}proc) { break }
                    Start-Sleep -Milliseconds 200
                }
                if (Get-Process -Id $pid -ErrorAction SilentlyContinue) {
                    Stop-Process -Id $pid -Force -ErrorAction SilentlyContinue
                }
                ${'$'}neuroDir = Join-Path ${'$'}localAppData 'Neuro\'
                ${'$'}beatBoxDir = Join-Path ${'$'}localAppData 'BeatBox\'
                Get-Process -ErrorAction SilentlyContinue | Where-Object {
                    ${'$'}_.Id -ne $pid -and ${'$'}_.Path -and (
                        ${'$'}_.Path.StartsWith(${'$'}neuroDir, [System.StringComparison]::OrdinalIgnoreCase) -or
                        ${'$'}_.Path.StartsWith(${'$'}beatBoxDir, [System.StringComparison]::OrdinalIgnoreCase)
                    )
                } | Stop-Process -Force -ErrorAction SilentlyContinue
                Start-Sleep -Milliseconds 600

                ${'$'}installProc = Start-Process -FilePath ${'$'}installer -Wait -PassThru
                ${'$'}code = if (${'$'}null -ne ${'$'}installProc) { ${'$'}installProc.ExitCode } else { -1 }
                if (${'$'}code -eq 0 -or ${'$'}code -eq 3010) {
                    Remove-Item -LiteralPath ${'$'}installer -Force -ErrorAction SilentlyContinue
                    ${'$'}neuroExe = Join-Path ${'$'}localAppData 'Neuro\Neuro.exe'
                    ${'$'}legacyExe = Join-Path ${'$'}localAppData 'BeatBox\BeatBox.exe'
                    if (Test-Path -LiteralPath ${'$'}neuroExe) {
                        Start-Process -FilePath ${'$'}neuroExe
                    } elseif (Test-Path -LiteralPath ${'$'}legacyExe) {
                        Start-Process -FilePath ${'$'}legacyExe
                    }
                } else {
                    "Update installer exited with code ${'$'}code (${'$'}installer)" | Out-File -LiteralPath ${'$'}errorLog -Encoding UTF8
                }
            } catch {
                ${'$'}_.Exception.ToString() | Out-File -LiteralPath ${'$'}errorLog -Encoding UTF8
            } finally {
                if (${'$'}PSCommandPath) {
                    Remove-Item -LiteralPath ${'$'}PSCommandPath -Force -ErrorAction SilentlyContinue
                }
            }
        """.trimIndent()
    }

    /**
     * Önceki oturumlardan kalan geçici kurulum ve betik dosyalarını siler.
     *
     * Aktif çalışan bir güncelleme betiğiyle çakışmamak için varsayılan olarak
     * yalnızca [minAgeMs] süreden eski artıklar silinir.
     */
    fun cleanupTempInstallers(minAgeMs: Long = 120_000L): Int {
        val dirPath = System.getProperty("java.io.tmpdir") ?: return 0
        val dir = File(dirPath)
        val cutoff = System.currentTimeMillis() - minAgeMs
        val stale = dir.listFiles { file ->
            if (!file.isFile) return@listFiles false
            val matchesInstaller = (file.name.startsWith(INSTALLER_PREFIX) ||
                file.name.startsWith(LEGACY_INSTALLER_PREFIX)) &&
                file.name.endsWith(INSTALLER_SUFFIX)
            val matchesScript = file.name.startsWith(UPDATER_SCRIPT_PREFIX) &&
                file.name.endsWith(UPDATER_SCRIPT_SUFFIX)
            (matchesInstaller || matchesScript) && file.lastModified() <= cutoff
        } ?: return 0
        return stale.count { it.delete() }
    }

    private fun isWindows(): Boolean =
        System.getProperty("os.name").orEmpty().lowercase().contains("win")

    /** JSON gövdesini ayrıştırır; zorunlu alanlar yoksa `null` döner. */
    fun parseManifest(body: String): DesktopUpdate? {
        val fields = mutableMapOf<String, String>()
        STRING_FIELD.findAll(body).forEach { match ->
            fields.putIfAbsent(match.groupValues[1], unescape(match.groupValues[2]))
        }
        val code = NUMBER_FIELD.find(body)?.groupValues?.get(1)?.toIntOrNull()
            ?: fields["versionCode"]?.toIntOrNull()
            ?: return null
        if (code <= 0) return null
        return DesktopUpdate(
            versionCode = code,
            versionName = fields["versionName"]?.trim()?.ifBlank { code.toString() }
                ?: code.toString(),
            changelog = fields["changelog"]?.trim().orEmpty(),
            sha256 = fields["sha256"]?.let(::parseSha256),
        )
    }

    private fun fetchBody(): String? = fetchFromApi() ?: fetchFromRaw()

    /** Contents API dosyayı base64 içerikle döner. */
    private fun fetchFromApi(): String? {
        val body = readText(
            "$API_URL?ts=${System.currentTimeMillis()}",
            "application/vnd.github+json",
        ) ?: return null
        val encoded = parseField(body, "content")?.filterNot { it.isWhitespace() }
        if (encoded.isNullOrBlank()) return null
        return runCatching {
            String(Base64.getMimeDecoder().decode(encoded), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun fetchFromRaw(): String? =
        readText("$MANIFEST_URL?ts=${System.currentTimeMillis()}")

    private fun parseField(body: String, key: String): String? =
        STRING_FIELD.findAll(body)
            .firstOrNull { it.groupValues[1] == key }
            ?.let { unescape(it.groupValues[2]) }

    private fun readText(url: String, accept: String? = null): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                // CDN önbelleğini atlamak için zaman damgası ve başlıklar kullanılır.
                setRequestProperty("Cache-Control", "no-cache, no-store")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", USER_AGENT)
                accept?.let { setRequestProperty("Accept", it) }
            }
            if (connection.responseCode !in 200..299) {
                null
            } else {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** JSON kaçış dizilerini (\n, \", \uXXXX …) çözer. */
    private fun unescape(raw: String): String {
        if ('\\' !in raw) return raw
        val out = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c != '\\' || i == raw.lastIndex) {
                out.append(c)
                i++
                continue
            }
            i++
            when (val escaped = raw[i]) {
                'n' -> out.append('\n')
                'r' -> out.append('\r')
                't' -> out.append('\t')
                'b' -> out.append('\b')
                'f' -> out.append('\u000C')
                '"' -> out.append('"')
                '\\' -> out.append('\\')
                '/' -> out.append('/')
                'u' -> {
                    val hex = raw.substring(i + 1, minOf(i + 5, raw.length))
                    val code = hex.toIntOrNull(16)
                    if (code != null) {
                        out.append(code.toChar())
                        i += 4
                    } else {
                        out.append('u')
                    }
                }
                else -> out.append(escaped)
            }
            i++
        }
        return out.toString()
    }

    private val STRING_FIELD =
        Regex("\"([A-Za-z_]+)\"\\s*:\\s*\"([^\"\\\\]*+(?:\\\\.[^\"\\\\]*+)*+)\"")
    private val NUMBER_FIELD = Regex("\"versionCode\"\\s*:\\s*(\\d+)")
    private val SHA256_REGEX = Regex("\\b[0-9a-fA-F]{64}\\b")
    private val ASSET_DIGEST_REGEX = Regex("\"digest\"\\s*:\\s*\"sha256:([0-9a-fA-F]{64})\"")
}

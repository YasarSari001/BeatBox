/*
 * BeatBox Project (C) 2026
 *
 * GitHub üzerindeki tek bir JSON dosyasından (update.json) sürüm bilgisini
 * okur. Yeni sürüm yayınlamak için o dosyadaki versionCode/apkUrl alanlarını
 * güncellemek yeterlidir; uygulama açılışta dosyayı okuyup kullanıcıya
 * güncelleme teklif eder.
 */

package com.blackstack.beatbox.updates

import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.blackstack.beatbox.BuildConfig
import com.blackstack.beatbox.i18n.appLanguageOf
import com.blackstack.beatbox.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/** `update.json` dosyasının uygulamadaki karşılığı. */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
)

object UpdateChecker {
    /**
     * Sürüm dosyası. Yayınlamak için bu dosyayı repoda güncellemek yeterli:
     * https://github.com/YasarSari001/BeatBox/blob/main/update.json
     */
    const val MANIFEST_URL =
        "https://raw.githubusercontent.com/YasarSari001/BeatBox/main/update.json"

    /**
     * Asıl kaynak: GitHub API. raw.githubusercontent.com dosyayı dakikalarca
     * önbellekte tuttuğu için yeni yayınlanan sürüm geç görünüyordu; API çok
     * daha kısa önbellek kullanır. Erişilemezse [MANIFEST_URL] denenir.
     */
    private const val API_URL =
        "https://api.github.com/repos/YasarSari001/BeatBox/contents/update.json"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val headClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /** JSON gövdesini ayrıştırır; zorunlu alanlar yoksa `null` döner. */
    fun parse(body: String): UpdateInfo? = try {
        val json = JSONObject(body)
        val code = json.optInt("versionCode", 0)
        val apk = json.optString("apkUrl").trim()
        if (code <= 0 || apk.isBlank()) {
            null
        } else {
            UpdateInfo(
                versionCode = code,
                versionName = json.optString("versionName").ifBlank { code.toString() },
                apkUrl = apk,
                changelog = json.optString("changelog").trim(),
            )
        }
    } catch (e: Exception) {
        null
    }

    private const val TAG = "UpdateChecker"

    /** Kontrolün sonucu; elle yapılan kontrolde kullanıcıya gösterilir. */
    sealed interface CheckResult {
        data class Available(val info: UpdateInfo) : CheckResult
        data object PendingRelease : CheckResult
        data object UpToDate : CheckResult
        data object Failed : CheckResult
    }

    private enum class AssetStatus { PUBLISHED, NOT_PUBLISHED, ERROR }

    /**
     * Manifest `releases/latest/download/` içeriyorsa sürüme özel etiket
     * adresine çevirir; böylece yeni yayın derlenirken eski APK indirilemez.
     */
    fun resolveDownloadUrl(info: UpdateInfo): String {
        val tag = info.versionName.trim().removePrefix("v")
        return if (tag.isNotBlank() && "/releases/latest/download/" in info.apkUrl) {
            info.apkUrl.replace("/releases/latest/download/", "/releases/download/v$tag/")
        } else {
            info.apkUrl
        }
    }

    internal fun isRedirectOrOk(code: Int): Boolean =
        code in 200..299 || code == 301 || code == 302 || code == 303 || code == 307 || code == 308

    private fun checkAssetStatus(url: String): AssetStatus = try {
        val request = Request.Builder()
            .url(url)
            .head()
            .header("Cache-Control", "no-cache, no-store")
            .header("Pragma", "no-cache")
            .build()
        headClient.newCall(request).execute().use { response ->
            when {
                isRedirectOrOk(response.code) -> AssetStatus.PUBLISHED
                response.code == 404 || response.code == 410 -> AssetStatus.NOT_PUBLISHED
                else -> {
                    Log.w(TAG, "asset HEAD HTTP ${response.code}")
                    AssetStatus.ERROR
                }
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "asset HEAD okunamadi", e)
        AssetStatus.ERROR
    }

    /** Ağdan sürüm dosyasını okur; hata/bağlantı yoksa `null`. */
    private fun fetchBody(): String? = fetchFromApi() ?: fetchFromRaw()

    /** GitHub Contents API'si dosyayı base64 içerikle döner. */
    private fun fetchFromApi(): String? = try {
        val request = Request.Builder()
            .url("$API_URL?ts=${System.currentTimeMillis()}")
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "api HTTP ${response.code}")
                null
            } else {
                val json = JSONObject(response.body?.string().orEmpty())
                val encoded = json.optString("content")
                    .replace("\n", "")
                    .replace("\r", "")
                if (encoded.isBlank()) {
                    null
                } else {
                    String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
                }
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "api okunamadi", e)
        null
    }

    private fun fetchFromRaw(): String? = try {
        val request = Request.Builder()
            // CDN önbelleğini atlamak için zaman damgası eklenir.
            .url("$MANIFEST_URL?ts=${System.currentTimeMillis()}")
            .header("Cache-Control", "no-cache, no-store")
            .header("Pragma", "no-cache")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "raw HTTP ${response.code}")
                return null
            }
            response.body?.string().orEmpty()
        }
    } catch (e: Exception) {
        Log.w(TAG, "raw okunamadi", e)
        null
    }

    /** Güncelleme var mı, güncel mi, yoksa sunucuya ulaşılamadı mı? */
    suspend fun check(): CheckResult = withContext(Dispatchers.IO) {
        val body = fetchBody() ?: return@withContext CheckResult.Failed
        val info = parse(body)
        if (info == null) {
            Log.w(TAG, "update.json ayristirilamadi")
            return@withContext CheckResult.Failed
        }
        Log.d(TAG, "update.json=${info.versionCode} current=${BuildConfig.VERSION_CODE}")
        if (!isNewer(info)) return@withContext CheckResult.UpToDate
        val resolvedUrl = resolveDownloadUrl(info)
        val resolvedInfo = if (resolvedUrl == info.apkUrl) info else info.copy(apkUrl = resolvedUrl)
        when (checkAssetStatus(resolvedUrl)) {
            AssetStatus.PUBLISHED -> CheckResult.Available(resolvedInfo)
            AssetStatus.NOT_PUBLISHED -> {
                Log.i(TAG, "Sürüm ${info.versionName} APK henüz yayında değil")
                CheckResult.PendingRelease
            }
            AssetStatus.ERROR -> CheckResult.Failed
        }
    }

    /** Otomatik kontrol için kısa yol: yalnızca yeni sürüm varsa döner. */
    suspend fun fetch(): UpdateInfo? = (check() as? CheckResult.Available)?.info

    fun isNewer(info: UpdateInfo): Boolean = info.versionCode > BuildConfig.VERSION_CODE
}

/**
 * APK'yı DownloadManager ile indirir, tamamlanınca paket yükleyiciyi açar.
 * Bilinmeyen kaynak izni yoksa kullanıcıyı ilgili ayar ekranına yönlendirir.
 */
object UpdateInstaller {

    // İndirme kaydı tercihlere yazılır: ekran dönerse ya da süreç ölürse
    // indirme kaybolmaz ve uygulama öne geldiğinde durum denetlenebilir.
    private const val PREF_DOWNLOAD_ID = "update_download_id"
    private const val PREF_DOWNLOAD_VERSION = "update_download_version"
    private const val PREF_DOWNLOAD_FILE = "update_download_file"
    private const val PREF_PENDING_PERM_CODE = "update_perm_pending_code"
    private const val PREF_PENDING_PERM_NAME = "update_perm_pending_name"
    private const val PREF_PENDING_PERM_URL = "update_perm_pending_url"
    private const val PREF_PENDING_PERM_LOG = "update_perm_pending_log"

    /** DownloadManager'da kayıt bulunamadı. */
    private const val DOWNLOAD_MISSING = -1

    @Volatile
    private var activeReceiver: BroadcastReceiver? = null

    private fun prefs(activity: Activity) =
        activity.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)

    private fun clearPending(activity: Activity) {
        prefs(activity).edit()
            .remove(PREF_DOWNLOAD_ID)
            .remove(PREF_DOWNLOAD_VERSION)
            .remove(PREF_DOWNLOAD_FILE)
            .apply()
    }

    fun clearPendingPermissionUpdate(activity: Activity) {
        prefs(activity).edit()
            .remove(PREF_PENDING_PERM_CODE)
            .remove(PREF_PENDING_PERM_NAME)
            .remove(PREF_PENDING_PERM_URL)
            .remove(PREF_PENDING_PERM_LOG)
            .apply()
    }

    private fun savePendingPermissionUpdate(activity: Activity, info: UpdateInfo) {
        prefs(activity).edit()
            .putInt(PREF_PENDING_PERM_CODE, info.versionCode)
            .putString(PREF_PENDING_PERM_NAME, info.versionName)
            .putString(PREF_PENDING_PERM_URL, info.apkUrl)
            .putString(PREF_PENDING_PERM_LOG, info.changelog)
            .apply()
    }

    /**
     * Kullanıcı "Bilinmeyen kaynaklardan yükleme" iznini verip geri
     * döndüğünde bekleyen indirmeyi otomatik başlatır.
     */
    fun resumeIfPermissionGranted(
        activity: Activity,
        isForeground: () -> Boolean = { true },
        onStarted: (UpdateInfo) -> Unit,
        onError: (String) -> Unit,
    ) {
        val sp = prefs(activity)
        val code = sp.getInt(PREF_PENDING_PERM_CODE, 0)
        if (code <= 0) return
        if (code <= BuildConfig.VERSION_CODE) {
            clearPendingPermissionUpdate(activity)
            return
        }
        if (!activity.packageManager.canRequestPackageInstalls()) return

        val url = sp.getString(PREF_PENDING_PERM_URL, null).orEmpty().trim()
        if (url.isBlank()) {
            clearPendingPermissionUpdate(activity)
            return
        }
        val info = UpdateInfo(
            versionCode = code,
            versionName = sp.getString(PREF_PENDING_PERM_NAME, null).orEmpty().ifBlank { code.toString() },
            apkUrl = url,
            changelog = sp.getString(PREF_PENDING_PERM_LOG, null).orEmpty(),
        )
        clearPendingPermissionUpdate(activity)
        if (downloadAndInstall(activity, info, isForeground, onError)) {
            onStarted(info)
        }
    }

    fun unregisterReceiver(activity: Activity) {
        val receiver = activeReceiver ?: return
        activeReceiver = null
        runCatching { activity.unregisterReceiver(receiver) }
    }

    private fun clearOldApkFiles(activity: Activity) {
        val dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return
        dir.listFiles { file ->
            file.isFile &&
                file.name.endsWith(".apk", ignoreCase = true) &&
                (file.name.startsWith("BeatBox-", ignoreCase = true) ||
                    file.name.startsWith("Neuro-", ignoreCase = true))
        }?.forEach { stale ->
            runCatching { stale.delete() }
        }
    }

    /**
     * APK'yı indirir ve yükleyiciyi açar. Her başarısızlık [onError] ile
     * açık metin olarak bildirilir; sessiz kalınmaz. İndirme sıraya alınırsa
     * `true`, izin veya hata nedeniyle başlamadıysa `false` döner.
     */
    fun downloadAndInstall(
        activity: Activity,
        info: UpdateInfo,
        isForeground: () -> Boolean = { true },
        onError: (String) -> Unit,
    ): Boolean {
        val strings = Strings(appLanguageOf(activity))

        if (!activity.packageManager.canRequestPackageInstalls()) {
            savePendingPermissionUpdate(activity, info)
            onError(strings.get("update_install_permission"))
            runCatching {
                activity.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${activity.packageName}")
                    )
                )
            }
            return false
        }

        clearPendingPermissionUpdate(activity)
        val manager = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

        // Aynı sürüm zaten iniyorsa ya da indiyse yenisini başlatmak yerine mevcut kaydı sürdür.
        val sp = prefs(activity)
        val existingId = sp.getLong(PREF_DOWNLOAD_ID, -1L)
        val existingVersion = sp.getInt(PREF_DOWNLOAD_VERSION, 0)
        if (existingId > 0L && existingVersion == info.versionCode) {
            val existingStatus = queryDownloadStatus(manager, existingId)
            if (existingStatus == DownloadManager.STATUS_RUNNING ||
                existingStatus == DownloadManager.STATUS_PENDING
            ) {
                Toast.makeText(activity, strings.get("update_downloading"), Toast.LENGTH_SHORT).show()
                return true
            }
            if (existingStatus == DownloadManager.STATUS_SUCCESSFUL) {
                checkPendingDownload(activity, canLaunchUi = true, onError = onError)
                return true
            }
        }

        // Eski APK kopyaları silinir; DownloadManager "-1.apk" üretip yanlış dosyaya yönlendirmesin.
        clearOldApkFiles(activity)

        val fileName = "Neuro-${info.versionName}.apk"
        val request = DownloadManager.Request(Uri.parse(info.apkUrl))
            .setTitle("Neuro ${info.versionName}")
            .setMimeType(APK_MIME)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(
                activity,
                Environment.DIRECTORY_DOWNLOADS,
                fileName
            )

        val downloadId = try {
            manager.enqueue(request)
        } catch (e: Exception) {
            Log.w("UpdateChecker", "download enqueue failed", e)
            onError(strings.get("update_install_failed"))
            return false
        }
        // Süreç ölürse ya da ekran dönerse indirme kaydı tercihlerden bulunur.
        sp.edit()
            .putLong(PREF_DOWNLOAD_ID, downloadId)
            .putInt(PREF_DOWNLOAD_VERSION, info.versionCode)
            .putString(PREF_DOWNLOAD_FILE, fileName)
            .apply()

        Toast.makeText(activity, strings.get("update_downloading"), Toast.LENGTH_SHORT).show()

        // Önceki alıcı varsa temizlenir. İndirme uygulama arka plandayken biterse
        // Android 10+ arka plan etkinlik engelini aşmamak için kayıt silinmez ve
        // kurulum kullanıcı uygulamaya döndüğünde [checkPendingDownload] ile açılır.
        unregisterReceiver(activity)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != downloadId) return
                unregisterReceiver(activity)
                checkPendingDownload(activity, canLaunchUi = isForeground(), onError = onError)
            }
        }
        activeReceiver = receiver
        ContextCompat.registerReceiver(
            activity,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
        return true
    }

    private fun queryDownloadStatus(manager: DownloadManager, downloadId: Long): Int =
        runCatching {
            manager.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                } else {
                    DOWNLOAD_MISSING
                }
            } ?: DOWNLOAD_MISSING
        }.getOrDefault(DOWNLOAD_MISSING)

    private fun queryDownloadedLocalFile(manager: DownloadManager, downloadId: Long): File? =
        runCatching {
            manager.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val localUri = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                    ?: return@use null
                Uri.parse(localUri).path?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
            }
        }.getOrNull()

    /**
     * Kayıtlı bir güncelleme indirmesi varsa durumunu denetler:
     * tamamlandıysa (ve uygulama ön plandaysa) kurulum ekranını açar,
     * başarısızsa açık hata verir. Sürüyor ise bir şey yapmaz.
     */
    fun checkPendingDownload(
        activity: Activity,
        canLaunchUi: Boolean = true,
        onError: (String) -> Unit,
    ) {
        val prefs = prefs(activity)
        val downloadId = prefs.getLong(PREF_DOWNLOAD_ID, -1L)
        if (downloadId <= 0L) return

        val targetVersion = prefs.getInt(PREF_DOWNLOAD_VERSION, 0)
        // Güncelleme zaten kurulduysa kurulum ekranı yeniden açılmaz.
        if (targetVersion in 1..BuildConfig.VERSION_CODE) {
            clearPending(activity)
            return
        }

        val manager = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        when (queryDownloadStatus(manager, downloadId)) {
            DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PENDING -> Unit
            DownloadManager.STATUS_SUCCESSFUL -> {
                // Arka planda yapılan startActivity çağrıları Android 10+ tarafından
                // sessizce yutulabildiği için ön plana dönüş beklenir.
                if (!canLaunchUi) return
                val fileName = prefs.getString(PREF_DOWNLOAD_FILE, null)
                clearPending(activity)
                openInstaller(activity, downloadId, fileName, onError)
            }
            else -> {
                clearPending(activity)
                onError(Strings(appLanguageOf(activity)).get("update_download_failed"))
            }
        }
    }

    /** İndirilen APK'yı paket yükleyiciye açar; açılamazsa hata bildirir. */
    private fun openInstaller(
        activity: Activity,
        downloadId: Long,
        fileName: String?,
        onError: (String) -> Unit,
    ) {
        val strings = Strings(appLanguageOf(activity))
        val manager = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val actualFile = queryDownloadedLocalFile(manager, downloadId)
            ?: fileName?.let {
                File(activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), it)
            }?.takeIf { it.exists() && it.length() > 0L }

        if (actualFile != null) {
            @Suppress("DEPRECATION")
            val archiveInfo = activity.packageManager.getPackageArchiveInfo(actualFile.absolutePath, 0)
            val archiveCode = archiveInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: -1L
            if (archiveCode in 1..BuildConfig.VERSION_CODE.toLong()) {
                Log.w("UpdateChecker", "İndirilen APK güncel değil: archive=$archiveCode current=${BuildConfig.VERSION_CODE}")
                runCatching { actualFile.delete() }
                onError(strings.get("update_install_failed"))
                return
            }
        }

        val uri = actualFile?.let { downloaded ->
            runCatching {
                FileProvider.getUriForFile(
                    activity,
                    "${activity.packageName}.fileprovider",
                    downloaded
                )
            }.getOrNull()
        } ?: runCatching { manager.getUriForDownloadedFile(downloadId) }.getOrNull()

        if (uri == null) {
            onError(strings.get("update_install_failed"))
            return
        }

        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (runCatching { activity.startActivity(install) }.isFailure) {
            onError(strings.get("update_install_failed"))
        }
    }

    private const val APK_MIME = "application/vnd.android.package-archive"
}

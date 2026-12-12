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
        data object UpToDate : CheckResult
        data object Failed : CheckResult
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
        if (isNewer(info)) CheckResult.Available(info) else CheckResult.UpToDate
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

    /** DownloadManager'da kayıt bulunamadı. */
    private const val DOWNLOAD_MISSING = -1

    private fun prefs(activity: Activity) =
        activity.getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)

    private fun clearPending(activity: Activity) {
        prefs(activity).edit()
            .remove(PREF_DOWNLOAD_ID)
            .remove(PREF_DOWNLOAD_VERSION)
            .remove(PREF_DOWNLOAD_FILE)
            .apply()
    }

    /**
     * APK'yı indirir ve yükleyiciyi açar. Her başarısızlık [onError] ile
     * açık metin olarak bildirilir; sessiz kalınmaz.
     */
    fun downloadAndInstall(activity: Activity, info: UpdateInfo, onError: (String) -> Unit) {
        val strings = Strings(appLanguageOf(activity))

        if (!activity.packageManager.canRequestPackageInstalls()) {
            onError(strings.get("update_install_permission"))
            runCatching {
                activity.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${activity.packageName}")
                    )
                )
            }
            return
        }

        val manager = activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val fileName = "BeatBox-${info.versionName}.apk"
        val request = DownloadManager.Request(Uri.parse(info.apkUrl))
            .setTitle("BeatBox ${info.versionName}")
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
            return
        }
        // Süreç ölürse ya da ekran dönerse indirme kaydı tercihlerden bulunur.
        prefs(activity).edit()
            .putLong(PREF_DOWNLOAD_ID, downloadId)
            .putInt(PREF_DOWNLOAD_VERSION, info.versionCode)
            .putString(PREF_DOWNLOAD_FILE, fileName)
            .apply()

        Toast.makeText(activity, strings.get("update_downloading"), Toast.LENGTH_SHORT).show()

        // Uygulama öndeyken indirme bitince kurulum hemen açılır. Bu alıcı
        // kaybolursa (ekran dönmesi, süreç ölümü) aynı işi uygulama öne
        // geldiğinde [checkPendingDownload] yapar.
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) != downloadId) return
                runCatching { context.unregisterReceiver(this) }
                checkPendingDownload(activity, onError)
            }
        }
        ContextCompat.registerReceiver(
            activity,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    /**
     * Kayıtlı bir güncelleme indirmesi varsa durumunu denetler:
     * tamamlandıysa kurulum ekranını açar, başarısızsa açık hata verir.
     * Sürüyor ise bir şey yapmaz.
     *
     * Uygulama her öne geldiğinde çağrılır; bu sayede ekran dönmesi ya da
     * süreç ölümü kurulumun açılmasını engellemez.
     */
    fun checkPendingDownload(activity: Activity, onError: (String) -> Unit) {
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
        val status = runCatching {
            manager.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                } else {
                    DOWNLOAD_MISSING
                }
            } ?: DOWNLOAD_MISSING
        }.getOrDefault(DOWNLOAD_MISSING)

        when (status) {
            DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PENDING -> Unit
            DownloadManager.STATUS_SUCCESSFUL -> {
                val fileName = prefs.getString(PREF_DOWNLOAD_FILE, null)
                // Kayıt önce silinir: kurulum açılırken tekrar tekrar
                // açılmaya çalışılmaz.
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
        val file = fileName?.let {
            File(activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), it)
        }
        val uri = file?.takeIf { it.exists() }?.let { downloaded ->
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
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { activity.startActivity(install) }.isFailure) {
            onError(strings.get("update_install_failed"))
        }
    }

    private const val APK_MIME = "application/vnd.android.package-archive"
}

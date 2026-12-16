package com.blackstack.beatbox.desktop

import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Windows bildirim (toast) göstericisi.
 *
 * Yerleşik [Windows.UI.Notifications] API'sini PowerShell üzerinden çağırır;
 * ek bağımlılık gerektirmez. Bildirim, şu anki parça değiştiğinde kullanıcıyı
 * bilgilendirir (kilit ekranında da görünür, Windows'un bildirim ayarına bağlı).
 */
object DesktopNotifications {

    private const val APP_ID = "BeatBox"

    /** Yeni parça başladığında bildirim gösterir. */
    fun showTrackNotification(title: String, artist: String) {
        showNotification("BeatBox", "$title — $artist")
    }

    /** Başlık ve mesajdan genel bir Windows bildirimi gösterir. */
    fun showNotification(title: String, message: String) {
        try {
            val escapedTitle = title.replace("'", "''").replace("\"", "\\\"")
            val escapedMessage = message.replace("'", "''").replace("\"", "\\\"")
            val ps = "Add-Type -AssemblyName System.Windows.Forms\n" +
                "\$null = [Windows.UI.Notifications.ToastNotificationManager, Windows.UI.Notifications, ContentType = WindowsRuntime]\n" +
                "\$template = [Windows.UI.Notifications.ToastTemplateType]::ToastText02\n" +
                "\$toastXml = [Windows.UI.Notifications.ToastNotificationManager]::GetTemplateContent(\$template)\n" +
                "\$textElements = \$toastXml.GetElementsByTagName(\"text\")\n" +
                "\$textElements.Item(0).AppendChild(\$toastXml.CreateTextNode('\$escapedTitle'))\n" +
                "\$textElements.Item(1).AppendChild(\$toastXml.CreateTextNode('\$escapedMessage'))\n" +
                "\$toast = [Windows.UI.Notifications.ToastNotification]::new(\$toastXml)\n" +
                "\$notifier = [Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier('$APP_ID')\n" +
                "\$notifier.Show(\$toast)"
            val process = ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", ps)
                .redirectErrorStream(true)
                .start()
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            reader.useLines { lines -> lines.toList() }
            process.waitFor()
        } catch (_: Exception) {
            // Bildirim gösterilemezse oynatma devam eder; kritik değil.
        }
    }
}

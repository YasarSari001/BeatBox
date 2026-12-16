package com.blackstack.beatbox.desktop

import java.util.concurrent.TimeUnit

/**
 * Windows'ta ekranın ve sistemin uyku moduna geçmesini engeller.
 *
 * `SetThreadExecutionState` çağrısı çağıran iş parçacığına bağlıdır ve
 * `ES_CONTINUOUS` bayrağıyla o iş parçacığı yaşadıkça geçerli kalır. Bu yüzden
 * istek, PowerShell ile başlatılan yardımcı bir süreçte tutulur; kapatılınca
 * süreç sonlanır ve Windows normal uyku davranışına döner.
 */
object DesktopKeepAwake {

    // ES_CONTINUOUS (0x80000000) | ES_SYSTEM_REQUIRED (0x1) | ES_DISPLAY_REQUIRED (0x2)
    private const val FLAGS = 0x80000003L

    /** Testlerde değiştirilebilen yardımcı süreç başlatıcı. */
    internal var starter: () -> Process? = { launchHelper() }

    private var helper: Process? = null

    /** Etkin durum isteği (true = ekran açık tutuluyor). */
    var enabled: Boolean = false
        private set

    /**
     * Ekran açık tutma isteğini açar/kapatır. Durum değişmediyse yeni süreç
     * başlatılmaz; aynı işlem tekrar çağrıldığında önceki yardımcı kapatılır.
     */
    @Synchronized
    fun setEnabled(keepAwake: Boolean) {
        if (keepAwake == enabled) return
        enabled = keepAwake
        stopHelper()
        if (keepAwake) {
            helper = runCatching { starter() }.getOrNull()
        }
    }

    /** Çıkışta açık isteği ve yardımcı süreci serbest bırakır. */
    @Synchronized
    fun release() {
        enabled = false
        stopHelper()
    }

    private fun stopHelper() {
        helper?.let { process ->
            runCatching { process.destroy() }
            runCatching { process.waitFor(500, TimeUnit.MILLISECONDS) }
            if (process.isAlive) runCatching { process.destroyForcibly() }
        }
        helper = null
    }

    private fun launchHelper(): Process {
        val script = """
            Add-Type -MemberDefinition '[DllImport("kernel32.dll")] public static extern uint SetThreadExecutionState(uint esFlags);' -Name NativePower -Namespace BeatBox
            [BeatBox.NativePower]::SetThreadExecutionState([uint32]$FLAGS) | Out-Null
            while (${'$'}true) { Start-Sleep -Seconds 3600 }
        """.trimIndent()
        return ProcessBuilder(
            "powershell.exe",
            "-NoProfile",
            "-ExecutionPolicy",
            "Bypass",
            "-WindowStyle",
            "Hidden",
            "-Command",
            script,
        ).redirectErrorStream(true).start()
    }
}

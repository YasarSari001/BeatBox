package com.blackstack.beatbox.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.edit
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.audio.AudioDspConfig
import com.blackstack.beatbox.audio.EqualizerMath

enum class OutputDeviceKind {
    BLUETOOTH,
    USB,
    WIRED,
    SPEAKER,
}

data class OutputDeviceDescriptor(
    val key: String,
    val displayName: String,
    val kind: OutputDeviceKind,
)

/**
 * Detects the active audio output device and persists per-device 10-band EQ /
 * DSP profiles (AutoEQ) so Bluetooth headphones, wired headsets, USB DACs,
 * and speakers switch automatically.
 */
object AudioDeviceProfileStore {
    private const val PREFS_NAME = "BeatBoxAudioDeviceProfiles"
    private const val KEY_AUTO_EQ_ENABLED = "auto_eq_enabled"
    private const val PREFIX_PROFILE = "profile_"

    fun detectActiveOutputDevice(context: Context, strings: Strings): OutputDeviceDescriptor {
        val manager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return OutputDeviceDescriptor("phone_speaker", strings.get("eq_device_speaker"), OutputDeviceKind.SPEAKER)

        val devices = runCatching {
            manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrDefault(emptyArray())

        // 1. Bluetooth (A2DP / BLE / SCO)
        val btDevice = devices.firstOrNull { info ->
            when (info.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
                else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (info.type == AudioDeviceInfo.TYPE_BLE_HEADSET || info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
            }
        }
        if (btDevice != null) {
            val rawName = btDevice.productName?.toString()?.trim().orEmpty()
            val label = rawName.ifBlank { strings.get("eq_device_bluetooth") }
            val key = "bt_${sanitizeKey(label)}"
            return OutputDeviceDescriptor(key, label, OutputDeviceKind.BLUETOOTH)
        }

        // 2. USB Audio / DAC
        val usbDevice = devices.firstOrNull { info ->
            info.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                info.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        if (usbDevice != null) {
            val rawName = usbDevice.productName?.toString()?.trim().orEmpty()
            val label = rawName.ifBlank { strings.get("eq_device_usb") }
            val key = "usb_${sanitizeKey(label)}"
            return OutputDeviceDescriptor(key, label, OutputDeviceKind.USB)
        }

        // 3. Wired Headphones / Headset
        val wiredDevice = devices.firstOrNull { info ->
            info.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                info.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        if (wiredDevice != null) {
            return OutputDeviceDescriptor(
                key = "wired_headphones",
                displayName = strings.get("eq_device_wired"),
                kind = OutputDeviceKind.WIRED,
            )
        }

        // 4. Default Speaker
        return OutputDeviceDescriptor(
            key = "phone_speaker",
            displayName = strings.get("eq_device_speaker"),
            kind = OutputDeviceKind.SPEAKER,
        )
    }

    fun isAutoEqEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_EQ_ENABLED, true)

    fun setAutoEqEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_AUTO_EQ_ENABLED, enabled)
            }
    }

    fun hasProfile(context: Context, deviceKey: String): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .contains("$PREFIX_PROFILE$deviceKey")

    fun saveProfile(context: Context, deviceKey: String, config: AudioDspConfig) {
        val encoded = EqualizerMath.encodeConfig(config)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString("$PREFIX_PROFILE$deviceKey", encoded)
            }
    }

    fun loadProfile(context: Context, deviceKey: String): AudioDspConfig? {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$PREFIX_PROFILE$deviceKey", null)
        return EqualizerMath.decodeConfig(raw)
    }

    private fun sanitizeKey(name: String): String =
        name.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_').ifBlank { "default" }
}

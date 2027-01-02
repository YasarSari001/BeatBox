package com.blackstack.beatbox.performance

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.Log
import android.view.Display
import android.view.View

/**
 * Pure display mode description so refresh-rate selection can be unit-tested without Android framework stubs.
 */
data class DisplayModeSpec(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float,
)

/**
 * Configures true high refresh rate (90 / 120 / 144 / 165Hz) on supporting Android devices.
 *
 * Keeps the user's current physical resolution to avoid accidental downscaling and
 * explicitly sets `View.requestedFrameRate` on Android 15+ so Adaptive Refresh Rate (ARR)
 * does not throttle active animations back down to 60Hz.
 */
object DisplayRefreshRateController {

    private const val TAG = "DisplayRefreshRate"
    private const val STANDARD_REFRESH_MAX_HZ = 60.5f

    /**
     * Picks the highest refresh rate mode matching [current]'s physical resolution.
     * Falls back to all [supported] modes only if none share the exact resolution.
     * Returns `null` when the display does not exceed standard 60Hz.
     */
    fun selectBestHighRefreshMode(
        current: DisplayModeSpec,
        supported: List<DisplayModeSpec>,
    ): DisplayModeSpec? {
        if (supported.isEmpty()) return null
        val sameResolution = supported.filter {
            it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
        }
        val pool = sameResolution.ifEmpty { supported }
        val best = pool.maxByOrNull { it.refreshRate } ?: return null
        return best.takeIf { it.refreshRate > STANDARD_REFRESH_MAX_HZ }
    }

    /**
     * Applies (or clears when [highRefreshEnabled] is false) high refresh rate on [activity]'s window.
     * Returns the targeted refresh rate in Hz (60f when disabled or unavailable).
     */
    fun apply(activity: Activity, highRefreshEnabled: Boolean): Float {
        return try {
            val window = activity.window ?: return 60f
            val attrs = window.attributes

            if (!highRefreshEnabled) {
                var changed = false
                if (attrs.preferredDisplayModeId != 0) {
                    attrs.preferredDisplayModeId = 0
                    changed = true
                }
                if (attrs.preferredRefreshRate != 0f) {
                    attrs.preferredRefreshRate = 0f
                    changed = true
                }
                if (changed) {
                    window.attributes = attrs
                }
                if (Build.VERSION.SDK_INT >= 35) {
                    window.decorView.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
                }
                return 60f
            }

            val display = resolveDisplay(activity) ?: return 60f
            val currentMode = display.mode ?: return 60f
            val supportedModes = display.supportedModes ?: return 60f

            val currentSpec = DisplayModeSpec(
                modeId = currentMode.modeId,
                physicalWidth = currentMode.physicalWidth,
                physicalHeight = currentMode.physicalHeight,
                refreshRate = currentMode.refreshRate,
            )
            val supportedSpecs = supportedModes.map {
                DisplayModeSpec(
                    modeId = it.modeId,
                    physicalWidth = it.physicalWidth,
                    physicalHeight = it.physicalHeight,
                    refreshRate = it.refreshRate,
                )
            }

            val bestMode = selectBestHighRefreshMode(currentSpec, supportedSpecs)
            if (bestMode == null) {
                return currentMode.refreshRate.coerceAtLeast(60f)
            }

            var changed = false
            if (attrs.preferredDisplayModeId != bestMode.modeId) {
                attrs.preferredDisplayModeId = bestMode.modeId
                changed = true
            }
            if (attrs.preferredRefreshRate != bestMode.refreshRate) {
                attrs.preferredRefreshRate = bestMode.refreshRate
                changed = true
            }
            if (changed) {
                window.attributes = attrs
            }
            if (Build.VERSION.SDK_INT >= 35) {
                window.decorView.requestedFrameRate = bestMode.refreshRate
            }
            bestMode.refreshRate
        } catch (e: Exception) {
            Log.w(TAG, "Failed to apply high refresh rate", e)
            60f
        }
    }

    private fun resolveDisplay(activity: Activity): Display? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { activity.display }.getOrNull()?.let { return it }
        }
        val dm = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        dm?.getDisplay(Display.DEFAULT_DISPLAY)?.let { return it }
        @Suppress("DEPRECATION")
        return runCatching { activity.windowManager.defaultDisplay }.getOrNull()
    }
}

package com.blackstack.beatbox.lyrics

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.blackstack.beatbox.Strings
import com.blackstack.beatbox.i18n.appLanguageOf

/**
 * Draggable transparent Floating Lyrics overlay rendered over other apps.
 *
 * Requires `SYSTEM_ALERT_WINDOW` permission; gracefully stops itself if the
 * user has not granted overlay access.
 */
class FloatingLyricsService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var primaryTextView: TextView? = null
    private var secondaryTextView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        isRunning = true
        createOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_UPDATE) {
            val primary = intent.getStringExtra(EXTRA_PRIMARY)
            val secondary = intent.getStringExtra(EXTRA_SECONDARY)
            applyText(primary, secondary)
        }
        return START_STICKY
    }

    private fun createOverlay() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm
        val prefs = getSharedPreferences("BeatBoxSettings", Context.MODE_PRIVATE)
        val strings = Strings(appLanguageOf(this))
        val density = resources.displayMetrics.density

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val padH = (16 * density).toInt()
            val padV = (10 * density).toInt()
            setPadding(padH, padV, (10 * density).toInt(), padV)
            background = GradientDrawable().apply {
                setColor(Color.argb(205, 16, 16, 26))
                cornerRadius = 22f * density
                setStroke((1 * density).toInt().coerceAtLeast(1), Color.argb(70, 168, 85, 247))
            }
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val primary = TextView(this).apply {
            text = lastPrimary.ifBlank { strings.get("floating_lyrics_empty") }
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        primaryTextView = primary

        val secondary = TextView(this).apply {
            text = lastSecondary
            setTextColor(Color.argb(210, 192, 132, 252))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            visibility = if (lastSecondary.isNotBlank()) View.VISIBLE else View.GONE
        }
        secondaryTextView = secondary

        textColumn.addView(primary)
        textColumn.addView(secondary)

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.argb(180, 255, 255, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding((10 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
            setOnClickListener { stopSelf() }
        }

        container.addView(textColumn)
        container.addView(closeBtn)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            (resources.displayMetrics.widthPixels * 0.86f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = prefs.getInt(KEY_OVERLAY_Y, (120 * density).toInt())
        }
        layoutParams = params

        var initialY = 0
        var initialTouchY = 0f
        container.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = params.y
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.y = (initialY + (event.rawY - initialTouchY).toInt()).coerceAtLeast(0)
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    prefs.edit().putInt(KEY_OVERLAY_Y, params.y).apply()
                    v.performClick()
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(container, params)
            rootView = container
        }.onFailure {
            stopSelf()
        }
    }

    private fun applyText(primary: String?, secondary: String?) {
        val p = primary.orEmpty().trim()
        val s = secondary.orEmpty().trim()
        lastPrimary = p
        lastSecondary = s
        primaryTextView?.post {
            if (p.isNotEmpty()) primaryTextView?.text = p
            secondaryTextView?.text = s
            secondaryTextView?.visibility = if (s.isNotEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        rootView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        rootView = null
        primaryTextView = null
        secondaryTextView = null
    }

    companion object {
        private const val ACTION_STOP = "com.blackstack.beatbox.FLOATING_LYRICS_STOP"
        private const val ACTION_UPDATE = "com.blackstack.beatbox.FLOATING_LYRICS_UPDATE"
        private const val EXTRA_PRIMARY = "primary"
        private const val EXTRA_SECONDARY = "secondary"
        private const val KEY_OVERLAY_Y = "floating_lyrics_y"

        @Volatile var isRunning: Boolean = false
            private set

        @Volatile private var lastPrimary: String = ""
        @Volatile private var lastSecondary: String = ""

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, FloatingLyricsService::class.java)
            return runCatching {
                context.startService(intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            isRunning = false
            runCatching {
                context.stopService(Intent(context, FloatingLyricsService::class.java))
            }
        }

        fun updateText(context: Context, primary: String, secondary: String? = null) {
            if (!isRunning) return
            val cleanP = primary.trim()
            val cleanS = secondary.orEmpty().trim()
            if (cleanP == lastPrimary && cleanS == lastSecondary) return
            lastPrimary = cleanP
            lastSecondary = cleanS
            runCatching {
                context.startService(
                    Intent(context, FloatingLyricsService::class.java).apply {
                        action = ACTION_UPDATE
                        putExtra(EXTRA_PRIMARY, cleanP)
                        putExtra(EXTRA_SECONDARY, cleanS)
                    }
                )
            }
        }
    }
}

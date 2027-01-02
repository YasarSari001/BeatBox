package com.blackstack.beatbox.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import com.blackstack.beatbox.MainActivity
import com.blackstack.beatbox.R
import com.blackstack.beatbox.playback.MediaPlaybackService
import java.io.File
import java.io.FileOutputStream

/**
 * Dynamic 4x1 home-screen widget with cover art, favorite toggle, progress bar,
 * and transport controls. Also coordinates updates to [BeatBoxLargeWidgetProvider].
 */
class BeatBoxWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id) }
    }

    companion object {
        const val PREFS = "BeatBoxSettings"
        const val KEY_TITLE = "widget_title"
        const val KEY_ARTIST = "widget_artist"
        const val KEY_PLAYING = "widget_playing"
        const val KEY_FAVORITE = "widget_favorite"
        const val KEY_PROGRESS = "widget_progress"
        const val KEY_LYRIC = "widget_lyric"
        private const val ART_FILE_NAME = "widget_art.jpg"
        private const val MAX_ART_PX = 144

        fun updateAll(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, BeatBoxWidgetProvider::class.java)
                )
                ids.forEach { id -> updateOne(context, manager, id) }
            } catch (_: Exception) {
            }
            BeatBoxLargeWidgetProvider.updateAll(context)
        }

        fun publishState(
            context: Context,
            title: String?,
            artist: String?,
            playing: Boolean,
            albumArt: Bitmap? = null,
            isFavorite: Boolean = false,
            progressPermille: Int = 0,
            activeLyric: String? = null,
        ) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_TITLE, title ?: "Neuro")
                .putString(KEY_ARTIST, artist.orEmpty())
                .putBoolean(KEY_PLAYING, playing)
                .putBoolean(KEY_FAVORITE, isFavorite)
                .putInt(KEY_PROGRESS, progressPermille.coerceIn(0, 1000))
                .apply {
                    if (activeLyric != null) putString(KEY_LYRIC, activeLyric)
                }
                .apply()
            if (albumArt != null) {
                runCatching {
                    val scaled = Bitmap.createScaledBitmap(albumArt, MAX_ART_PX, MAX_ART_PX, true)
                    val out = File(context.cacheDir, ART_FILE_NAME)
                    FileOutputStream(out).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                    }
                    if (scaled !== albumArt) scaled.recycle()
                }
            }
            updateAll(context)
        }

        fun publishLyricLine(context: Context, line: String?) {
            val clean = line.orEmpty().trim()
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getString(KEY_LYRIC, "") == clean) return
            prefs.edit().putString(KEY_LYRIC, clean).apply()
            BeatBoxLargeWidgetProvider.updateAll(context)
        }

        internal fun loadWidgetArt(context: Context): Bitmap? {
            val file = File(context.cacheDir, ART_FILE_NAME)
            if (!file.exists()) return null
            return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }

        internal fun bindCommonControls(context: Context, views: RemoteViews) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            views.setTextViewText(R.id.widget_title, prefs.getString(KEY_TITLE, "Neuro"))
            views.setTextViewText(R.id.widget_artist, prefs.getString(KEY_ARTIST, ""))
            views.setProgressBar(R.id.widget_progress, 1000, prefs.getInt(KEY_PROGRESS, 0), false)

            val art = loadWidgetArt(context)
            if (art != null) {
                views.setImageViewBitmap(R.id.widget_art, art)
            } else {
                views.setImageViewResource(R.id.widget_art, R.drawable.ic_notification_music)
            }

            val playing = prefs.getBoolean(KEY_PLAYING, false)
            views.setImageViewResource(
                R.id.widget_toggle,
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )
            val fav = prefs.getBoolean(KEY_FAVORITE, false)
            views.setImageViewResource(
                R.id.widget_fav,
                if (fav) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off
            )

            views.setOnClickPendingIntent(
                R.id.widget_toggle,
                serviceIntent(context, MediaPlaybackService.ACTION_TOGGLE, 1)
            )
            views.setOnClickPendingIntent(
                R.id.widget_prev,
                serviceIntent(context, MediaPlaybackService.ACTION_PREV, 2)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                serviceIntent(context, MediaPlaybackService.ACTION_NEXT, 3)
            )
            views.setOnClickPendingIntent(
                R.id.widget_fav,
                serviceIntent(context, MediaPlaybackService.ACTION_FAVORITE, 5)
            )
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 4, openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_beatbox)
            bindCommonControls(context, views)
            manager.updateAppWidget(id, views)
        }

        private fun serviceIntent(context: Context, action: String, code: Int): PendingIntent {
            val intent = Intent(context, MediaPlaybackService::class.java).setAction(action)
            return PendingIntent.getForegroundService(
                context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

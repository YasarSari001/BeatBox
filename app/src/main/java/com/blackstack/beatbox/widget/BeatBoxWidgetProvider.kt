package com.blackstack.beatbox.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.blackstack.beatbox.MainActivity
import com.blackstack.beatbox.R
import com.blackstack.beatbox.playback.MediaPlaybackService

/**
 * Ana ekran müzik aracı.
 *
 * Şarkı adı, sanatçı ve oynat/duraklat, ileri, geri düğmelerini gösterir.
 * Düğmeler [MediaPlaybackService]'e niyet gönderir; araç verisi
 * `BeatBoxSettings` tercihinden okunur (`widget_title`, `widget_artist`,
 * `widget_playing`). Böylece uygulama kapalıyken de son durum görünür.
 */
class BeatBoxWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id) }
    }

    companion object {
        private const val PREFS = "BeatBoxSettings"
        private const val KEY_TITLE = "widget_title"
        private const val KEY_ARTIST = "widget_artist"
        private const val KEY_PLAYING = "widget_playing"

        /** Uygulama durumu değiştikçe çağrılır; tüm araçları yeniler. */
        fun updateAll(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, BeatBoxWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return
                ids.forEach { id -> updateOne(context, manager, id) }
            } catch (_: Exception) {
            }
        }

        /** Şarkı bilgisini tercihe yazar ve araçları yeniler. */
        fun publishState(context: Context, title: String?, artist: String?, playing: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_TITLE, title ?: "BeatBox")
                .putString(KEY_ARTIST, artist.orEmpty())
                .putBoolean(KEY_PLAYING, playing)
                .apply()
            updateAll(context)
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val views = RemoteViews(context.packageName, R.layout.widget_beatbox)
            views.setTextViewText(R.id.widget_title, prefs.getString(KEY_TITLE, "BeatBox"))
            views.setTextViewText(R.id.widget_artist, prefs.getString(KEY_ARTIST, ""))
            val playing = prefs.getBoolean(KEY_PLAYING, false)
            views.setImageViewResource(
                R.id.widget_toggle,
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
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

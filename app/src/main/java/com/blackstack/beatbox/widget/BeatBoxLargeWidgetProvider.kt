package com.blackstack.beatbox.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.blackstack.beatbox.R

/**
 * Dynamic 4x2 home-screen widget displaying cover art, track info,
 * live active lyric line, progress bar, favorite toggle, and playback controls.
 */
class BeatBoxLargeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateOne(context, appWidgetManager, id) }
    }

    companion object {
        fun updateAll(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, BeatBoxLargeWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return
                ids.forEach { id -> updateOne(context, manager, id) }
            } catch (_: Exception) {
            }
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences(BeatBoxWidgetProvider.PREFS, Context.MODE_PRIVATE)
            val views = RemoteViews(context.packageName, R.layout.widget_beatbox_large)
            BeatBoxWidgetProvider.bindCommonControls(context, views)
            val lyric = prefs.getString(BeatBoxWidgetProvider.KEY_LYRIC, "").orEmpty()
            if (lyric.isNotBlank()) {
                views.setTextViewText(R.id.widget_lyric, lyric)
                views.setViewVisibility(R.id.widget_lyric, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_lyric, View.GONE)
            }
            manager.updateAppWidget(id, views)
        }
    }
}

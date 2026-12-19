package com.soniq.music.notifications

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.soniq.music.MainActivity
import com.soniq.music.R

class SoniqWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildViews(context, lastTitle, lastArtist, lastIsPlaying))
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.soniq.music.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.soniq.music.ACTION_NEXT"
        const val ACTION_PREV = "com.soniq.music.ACTION_PREV"

        @Volatile
        private var lastTitle: String = "SONIQ"

        @Volatile
        private var lastArtist: String = "Your music. Your world."

        @Volatile
        private var lastIsPlaying: Boolean = false

        fun updateAll(context: Context, title: String, artist: String, isPlaying: Boolean) {
            lastTitle = title
            lastArtist = artist
            lastIsPlaying = isPlaying

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SoniqWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(context, title, artist, isPlaying)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        private fun buildViews(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_soniq_player)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_artist, artist)
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
            )

            val openIntent = PendingIntent.getActivity(
                context,
                100,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openIntent)

            views.setOnClickPendingIntent(
                R.id.widget_prev,
                actionPendingIntent(context, 101, ACTION_PREV)
            )
            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                actionPendingIntent(context, 102, ACTION_PLAY_PAUSE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                actionPendingIntent(context, 103, ACTION_NEXT)
            )
            return views
        }

        private fun actionPendingIntent(context: Context, reqCode: Int, action: String): PendingIntent {
            val intent = Intent(context, WidgetActionReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

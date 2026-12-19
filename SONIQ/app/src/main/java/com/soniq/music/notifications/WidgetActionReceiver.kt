package com.soniq.music.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.soniq.music.player.SoniqPlaybackService

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val serviceIntent = Intent(context, SoniqPlaybackService::class.java).apply {
            this.action = action
        }
        runCatching { context.startService(serviceIntent) }
    }
}

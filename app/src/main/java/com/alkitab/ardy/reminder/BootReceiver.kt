package com.alkitab.ardy.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alkitab.ardy.AlkitabApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context.applicationContext as? AlkitabApp ?: return
            if (app.prefs.reminderEnabled) {
                ReminderScheduler.scheduleDaily(context, app.prefs.reminderHour, app.prefs.reminderMinute)
            }
        }
    }
}

package com.alkitab.ardy.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.alkitab.ardy.AlkitabApp
import com.alkitab.ardy.MainActivity
import com.alkitab.ardy.R

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as AlkitabApp
        showReminderNotification(context, app.prefs.reminderMessage)
        if (app.prefs.reminderEnabled) {
            ReminderScheduler.scheduleDaily(context, app.prefs.reminderHour, app.prefs.reminderMinute)
        }
    }

    companion object {
        const val CHANNEL_ID = "alkitab_reading_reminder"

        fun showReminderNotification(context: Context, message: String) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Pengingat Baca Alkitab",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi pengingat harian membaca Alkitab."
                }
                manager.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_cross)
                .setContentTitle("Waktunya Membaca Alkitab")
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                manager.notify(7702, notification)
            } catch (_: SecurityException) {
                // Izin POST_NOTIFICATIONS belum aktif
            }
        }
    }
}

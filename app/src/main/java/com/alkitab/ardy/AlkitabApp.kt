package com.alkitab.ardy

import android.app.Application
import com.alkitab.ardy.data.AlkitabDatabase
import com.alkitab.ardy.data.AlkitabRepository
import com.alkitab.ardy.data.PreferencesStore
import com.alkitab.ardy.reminder.ReminderScheduler

class AlkitabApp : Application() {

    val database: AlkitabDatabase by lazy {
        AlkitabDatabase.getInstance(this)
    }

    val prefs: PreferencesStore by lazy {
        PreferencesStore(this)
    }

    val repository: AlkitabRepository by lazy {
        AlkitabRepository(this, database.alkitabDao(), prefs)
    }

    override fun onCreate() {
        super.onCreate()
        if (prefs.reminderEnabled) {
            ReminderScheduler.scheduleDaily(
                this,
                prefs.reminderHour,
                prefs.reminderMinute
            )
        }
    }
}

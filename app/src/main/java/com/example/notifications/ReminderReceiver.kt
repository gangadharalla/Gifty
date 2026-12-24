package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TITLE) ?: "Gift Reminder"
        val body = intent.getStringExtra(ReminderNotificationHelper.EXTRA_BODY)
            ?: "An upcoming occasion is just around the corner."
        val id = intent.getIntExtra(ReminderNotificationHelper.EXTRA_ID, 1001)
        ReminderNotificationHelper.showNotification(context, id, title, body)
    }
}

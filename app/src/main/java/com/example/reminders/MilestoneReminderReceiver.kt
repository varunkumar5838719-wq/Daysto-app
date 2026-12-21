package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MilestoneReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "DaysTo Reminder"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "An upcoming countdown milestone is here."
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 1001)
        ReminderScheduler.postNotification(context, title, body, notifId)
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}

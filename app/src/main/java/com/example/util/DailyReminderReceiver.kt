package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = AppRepository.getInstance(appContext)
                val profile = repository.getUserProfile()
                val isReminderEnabled = profile?.isDailyReminderEnabled ?: true

                if (isReminderEnabled) {
                    val isCompleted = repository.isDailyChallengeCompletedToday()
                    if (!isCompleted) {
                        DailyNotificationHelper.showDailyReminderNotification(appContext)
                    }
                }
                
                // Re-schedule for tomorrow to keep continuous daily checks
                DailyReminderScheduler.scheduleDailyReminder(appContext)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}

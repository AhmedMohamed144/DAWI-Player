package com.dawi.player.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dawi.player.MainActivity

class InactivityReminderJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        if (InactivityReminderScheduler.notificationsAllowed(this) && NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            showReminder()
        }
        return false
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    private fun showReminder() {
        val manager = getSystemService(NotificationManager::class.java)
            ?: throw IllegalStateException("Android's notification manager is unavailable.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(com.dawi.player.R.string.app_name), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val name = getSharedPreferences("pulseplay_settings", MODE_PRIVATE)
            .getString("first_name", "").orEmpty().trim()
        val greeting = getString(com.dawi.player.R.string.your_music_is_here_when_you_need_it) +
            name.takeIf(String::isNotBlank)?.let { getString(com.dawi.player.R.string.reminder_name_suffix, it) }.orEmpty()
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(com.dawi.player.R.drawable.ic_dawi_mark)
                .setContentTitle(getString(com.dawi.player.R.string.app_name))
                .setContentText(greeting)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build(),
        )
    }

    companion object {
        private const val CHANNEL_ID = "inactivity_reminders"
        private const val NOTIFICATION_ID = 3407
    }
}

package com.dawi.player.notifications

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.os.Build

object InactivityReminderScheduler {
    private const val JOB_ID = 3407
    private const val THREE_DAYS_MS = 3L * 24L * 60L * 60L * 1000L
    private const val WEEK_MS = 7L * 24L * 60L * 60L * 1000L

    fun update(context: Context, frequency: String) {
        val scheduler = context.getSystemService(JobScheduler::class.java)
            ?: throw IllegalStateException(context.getString(com.dawi.player.R.string.scheduler_unavailable))
        if (frequency == "off") {
            scheduler.cancel(JOB_ID)
            return
        }
        val interval = when (frequency) {
            "3days" -> THREE_DAYS_MS
            "weekly" -> WEEK_MS
            else -> throw IllegalArgumentException(context.getString(com.dawi.player.R.string.scheduler_unknown_frequency))
        }
        val job = JobInfo.Builder(JOB_ID, ComponentName(context, InactivityReminderJobService::class.java))
            .setPeriodic(interval)
            .setPersisted(false)
            .build()
        if (scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS) {
            throw IllegalStateException(context.getString(com.dawi.player.R.string.scheduler_schedule_failed))
        }
    }

    fun notificationsAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
}

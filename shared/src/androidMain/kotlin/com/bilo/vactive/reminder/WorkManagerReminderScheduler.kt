package com.bilo.vactive.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.bilo.vactive.reminder.domain.ReminderNotification
import com.bilo.vactive.reminder.domain.ReminderScheduler
import java.util.concurrent.TimeUnit
import kotlin.time.Clock

/**
 * Inexact by design: WorkManager may fire a little late under Doze, which is fine for a class reminder and
 * needs no `SCHEDULE_EXACT_ALARM` permission.
 */
internal class WorkManagerReminderScheduler(
    private val context: Context,
    private val clock: Clock,
) : ReminderScheduler {
    override suspend fun schedule(notification: ReminderNotification) {
        val delayMillis = (notification.fireAt - clock.now()).inWholeMilliseconds.coerceAtLeast(0)
        val request =
            OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(
                    Data
                        .Builder()
                        .putString(KEY_ID, notification.reminderId)
                        .putString(KEY_TITLE, notification.title)
                        .putString(KEY_BODY, notification.body)
                        .build(),
                ).addTag(TAG)
                .build()
        // REPLACE: re-scheduling a class swaps its pending reminder.
        WorkManager
            .getInstance(
                context,
            ).enqueueUniqueWork(workName(notification.reminderId), ExistingWorkPolicy.REPLACE, request)
    }

    override suspend fun cancel(reminderId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(reminderId))
    }

    internal companion object {
        const val KEY_ID = "id"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val TAG = "class-reminder"
        const val CHANNEL_ID = "class_reminders"

        fun workName(reminderId: String) = "reminder-$reminderId"
    }
}

/** Posts the notification when the delay elapses. */
internal class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : Worker(context, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val granted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted) return Result.success()

        val manager = ctx.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                WorkManagerReminderScheduler.CHANNEL_ID,
                "Class reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val id = inputData.getString(WorkManagerReminderScheduler.KEY_ID).orEmpty()
        val launch =
            ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let {
                PendingIntent.getActivity(
                    ctx,
                    id.hashCode(),
                    it,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }
        val notification =
            android.app.Notification
                .Builder(ctx, WorkManagerReminderScheduler.CHANNEL_ID)
                .setSmallIcon(ctx.applicationInfo.icon)
                .setContentTitle(inputData.getString(WorkManagerReminderScheduler.KEY_TITLE))
                .setContentText(inputData.getString(WorkManagerReminderScheduler.KEY_BODY))
                .setContentIntent(launch)
                .setAutoCancel(true)
                .build()
        manager.notify(id.hashCode(), notification)
        return Result.success()
    }
}

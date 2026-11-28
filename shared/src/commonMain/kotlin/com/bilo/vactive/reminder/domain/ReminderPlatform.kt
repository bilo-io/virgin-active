package com.bilo.vactive.reminder.domain

import kotlin.time.Instant

/** What the platform scheduler shows when the reminder fires. */
data class ReminderNotification(
    val reminderId: String,
    val title: String,
    val body: String,
    val fireAt: Instant,
)

/** Platform local-notification scheduling: WorkManager on Android, `UNUserNotificationCenter` on iOS. */
interface ReminderScheduler {
    /** Replaces any pending notification with the same [ReminderNotification.reminderId]. */
    suspend fun schedule(notification: ReminderNotification)

    suspend fun cancel(reminderId: String)
}

/** Platform calendar hand-off: calendar insert intent on Android, EventKit on iOS. */
interface CalendarGateway {
    suspend fun addEvent(request: ReminderRequest): CalendarOutcome
}

/** Platform notification permission. */
interface NotificationPermissions {
    suspend fun status(): PermissionStatus

    /** Shows the system prompt when allowed and returns the resulting status. */
    suspend fun request(): PermissionStatus

    /** Opens this app's page in the system settings. */
    fun openSettings()
}

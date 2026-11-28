package com.bilo.vactive.reminder.domain

import kotlinx.coroutines.flow.Flow

/**
 * Device-local reminders. No network. T5 calls [cancelReminder] when a booking is cancelled.
 */
interface ReminderRepository {
    /** Emits the reminder for [classId], or null when none is set (or it has already fired). */
    fun observeReminder(classId: String): Flow<ScheduledReminder?>

    fun isReminderSet(classId: String): Flow<Boolean>

    /** Lead times whose reminder is still in the future for [request]. */
    fun availableLeadTimes(request: ReminderRequest): List<LeadTime>

    /** Schedules (replacing any earlier reminder for the class). Never throws. */
    suspend fun scheduleReminder(
        request: ReminderRequest,
        leadTime: LeadTime = LeadTime.Default,
    ): ScheduleResult

    /** Cancels and forgets the reminder; a no-op when none exists. */
    suspend fun cancelReminder(classId: String)

    suspend fun addToCalendar(request: ReminderRequest): CalendarOutcome
}

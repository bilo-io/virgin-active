package com.bilo.vactive.testing

import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.LeadTime
import com.bilo.vactive.reminder.domain.ReminderRepository
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.domain.ScheduleResult
import com.bilo.vactive.reminder.domain.ScheduledReminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Records which reminders were cancelled; nothing is ever scheduled. */
class FakeReminderRepository : ReminderRepository {
    val cancelled = mutableListOf<String>()

    override fun observeReminder(classId: String): Flow<ScheduledReminder?> = flowOf(null)

    override fun isReminderSet(classId: String): Flow<Boolean> = flowOf(false)

    override fun availableLeadTimes(request: ReminderRequest): List<LeadTime> = LeadTime.entries

    override suspend fun scheduleReminder(
        request: ReminderRequest,
        leadTime: LeadTime,
    ): ScheduleResult = ScheduleResult.Failed

    override suspend fun cancelReminder(classId: String) {
        cancelled += classId
    }

    override suspend fun addToCalendar(request: ReminderRequest): CalendarOutcome = CalendarOutcome.Failed
}

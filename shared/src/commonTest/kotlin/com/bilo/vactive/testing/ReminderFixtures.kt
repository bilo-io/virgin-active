package com.bilo.vactive.testing

import com.bilo.vactive.reminder.domain.CalendarGateway
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.LeadTime
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.PermissionStatus
import com.bilo.vactive.reminder.domain.ReminderNotification
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.domain.ReminderScheduler
import com.bilo.vactive.reminder.presentation.CalendarFeedback
import com.bilo.vactive.reminder.presentation.LeadTimeOption
import com.bilo.vactive.reminder.presentation.PermissionPrompt
import com.bilo.vactive.reminder.presentation.ReminderError
import com.bilo.vactive.reminder.presentation.ReminderUiState
import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant

/** Classes shaped like docs/2-API.md section 5: venue offset in `startsAt`, IANA `timezone`. */
object ReminderFixtures {
    /** Sat 16 May 2026, 08:00 in Cape Town (`+02:00`); 06:00Z, i.e. 25 h after [Fixtures.NOW]. */
    val capeTown =
        ReminderRequest(
            classId = "sp-power-spin::2026-05-16",
            title = "Power Spin",
            trainer = "Thabo Ndlovu",
            clubName = "Virgin Active Sea Point",
            startsAt = Instant.parse("2026-05-16T08:00:00+02:00"),
            endsAt = Instant.parse("2026-05-16T09:00:00+02:00"),
            timeZoneId = "Africa/Johannesburg",
        )

    /** Mon 23 Nov 2026, 18:30 in London (`Z`). */
    val london =
        ReminderRequest(
            classId = "hiit::2026-11-23",
            title = "Weekend Warrior HIIT",
            trainer = "Sipho Dlamini",
            clubName = "Virgin Active Canary Wharf",
            startsAt = Instant.parse("2026-11-23T18:30:00Z"),
            endsAt = Instant.parse("2026-11-23T19:15:00Z"),
            timeZoneId = "Europe/London",
        )
}

class FakeReminderScheduler : ReminderScheduler {
    /** Pending notifications by id, like the OS would hold them. */
    val pending = linkedMapOf<String, ReminderNotification>()
    val cancelled = mutableListOf<String>()
    var failWith: Exception? = null

    override suspend fun schedule(notification: ReminderNotification) {
        failWith?.let { throw it }
        pending[notification.reminderId] = notification
    }

    override suspend fun cancel(reminderId: String) {
        cancelled += reminderId
        pending.remove(reminderId)
    }
}

class FakeCalendarGateway(
    var outcome: CalendarOutcome = CalendarOutcome.Opened,
) : CalendarGateway {
    val requests = mutableListOf<ReminderRequest>()

    override suspend fun addEvent(request: ReminderRequest): CalendarOutcome {
        requests += request
        return outcome
    }
}

class FakeNotificationPermissions(
    var current: PermissionStatus = PermissionStatus.Granted,
    var onRequest: PermissionStatus = PermissionStatus.Granted,
) : NotificationPermissions {
    var requestCount = 0
    var settingsOpened = 0

    override suspend fun status() = current

    override suspend fun request(): PermissionStatus {
        requestCount++
        current = onRequest
        return onRequest
    }

    override fun openSettings() {
        settingsOpened++
    }
}

/** One [com.bilo.vactive.reminder.presentation.ReminderUiState] per visual state, shared by screenshot tests. */
object ReminderUiStates {
    private val options = LeadTime.entries.map { LeadTimeOption(it, enabled = true) }
    val idle = ReminderUiState(leadTimeOptions = options)
    val pickerOpen = idle.copy(pickerOpen = true)

    /** Day-before is gone: the class is less than a day away. */
    val pickerWithPastOption =
        pickerOpen.copy(leadTimeOptions = options.map { it.copy(enabled = it.leadTime != LeadTime.Day1) })
    val reminderSet = idle.copy(reminderTime = LocalDateTime(2026, 5, 16, 7, 0))
    val rationale = idle.copy(permissionPrompt = PermissionPrompt.Rationale)
    val permissionDenied = idle.copy(permissionPrompt = PermissionPrompt.Denied)
    val calendarOpened = idle.copy(calendarFeedback = CalendarFeedback.Opened)
    val error = idle.copy(error = ReminderError.ScheduleFailed)
}

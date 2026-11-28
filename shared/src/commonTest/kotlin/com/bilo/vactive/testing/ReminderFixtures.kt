package com.bilo.vactive.testing

import com.bilo.vactive.reminder.domain.CalendarGateway
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.PermissionStatus
import com.bilo.vactive.reminder.domain.ReminderNotification
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.domain.ReminderScheduler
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

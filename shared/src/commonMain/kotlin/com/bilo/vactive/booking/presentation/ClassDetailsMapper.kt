package com.bilo.vactive.booking.presentation

import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.UserBookingStatus
import com.bilo.vactive.timetable.presentation.spokenDate
import com.bilo.vactive.timetable.presentation.timeRange
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Classes without an end time get a nominal hour, for the reminder's calendar event. */
private val DEFAULT_DURATION = 1.hours

internal fun ClassSession.toUi(
    now: Instant,
    clubName: String?,
): ClassDetailsUi {
    val status = detailsStatus(now)
    return ClassDetailsUi(
        id = id,
        clubId = clubId,
        title = title,
        trainer = trainer,
        type = type,
        date = startsAt.date.spokenDate(),
        timeRange = timeRange(startsAt, endsAt),
        spots = spots,
        available = available.coerceAtLeast(0),
        waitlistCount = waitlistCount,
        status = status,
        startsSoon = startsWithin(ClassSession.CANCELLATION_WARNING_WINDOW, now),
        reminder = if (status == ClassDetailsStatus.Booked) toReminderRequest(clubName) else null,
    )
}

internal fun ClassSession.detailsStatus(now: Instant): ClassDetailsStatus =
    when {
        status == ClassStatus.CANCELLED -> ClassDetailsStatus.Cancelled
        isPast(now) -> ClassDetailsStatus.Past
        userBookingStatus == UserBookingStatus.BOOKED -> ClassDetailsStatus.Booked
        userBookingStatus == UserBookingStatus.WAITLISTED -> ClassDetailsStatus.Waitlisted
        isFull -> ClassDetailsStatus.Full
        else -> ClassDetailsStatus.Available
    }

internal fun ClassSession.toReminderRequest(clubName: String?): ReminderRequest =
    ReminderRequest(
        classId = id,
        title = title,
        trainer = trainer,
        clubName = clubName,
        startsAt = startsAt.instant,
        endsAt = endsAt?.instant ?: (startsAt.instant + DEFAULT_DURATION),
        timeZoneId = timezone ?: startsAt.offset.toString(),
    )

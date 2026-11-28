package com.bilo.vactive.timetable.data

import com.bilo.vactive.core.domain.VenueDateTime
import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.ClassType
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.domain.TimetableDay
import com.bilo.vactive.timetable.domain.UserBookingStatus
import kotlinx.datetime.LocalDate

/** Sorts days by date and classes by start time (the API doesn't). Drops entries with unparseable dates. */
fun TimetableResponseDto.toDomain(): Timetable =
    Timetable(
        clubId = clubId,
        weekStart = weekStart.toLocalDateOrNull(),
        weekEnd = weekEnd.toLocalDateOrNull(),
        selectedDate = selectedDate.toLocalDateOrNull(),
        days =
            days
                .mapNotNull { it.toDomain() }
                .sortedBy { it.date },
    )

fun TimetableDayDto.toDomain(): TimetableDay? {
    val day = date.toLocalDateOrNull() ?: return null
    return TimetableDay(day, classes.mapNotNull { it.toDomain() }.sortedWith(ClassStartOrder))
}

/** `null` if `startsAt` can't be parsed: a class without a start time can't be shown or booked safely. */
fun ClassInstanceDto.toDomain(): ClassSession? {
    val start = VenueDateTime.parseOrNull(startsAt) ?: return null
    return ClassSession(
        id = classId,
        clubId = clubId,
        title = title,
        trainer = trainer,
        type = ClassType.fromApi(type),
        startsAt = start,
        endsAt = VenueDateTime.parseOrNull(endsAt),
        timezone = timezone,
        spots = spots,
        available = available,
        waitlistCount = waitlistCount,
        status = ClassStatus.fromApi(status),
        userBookingStatus = UserBookingStatus.fromApi(userBookingStatus),
    )
}

/** By start instant, then title and id so equal start times have a stable order. */
private val ClassStartOrder: Comparator<ClassSession> =
    compareBy<ClassSession> { it.startsAt.instant }.thenBy { it.title }.thenBy { it.id }

private fun String?.toLocalDateOrNull(): LocalDate? = this?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

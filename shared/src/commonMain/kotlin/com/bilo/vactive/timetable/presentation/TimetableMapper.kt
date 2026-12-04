package com.bilo.vactive.timetable.presentation

import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.domain.UserBookingStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A successful load: the week, the club's display name (if known) and the clock reading it was classified with. */
internal data class LoadedTimetable(
    val timetable: Timetable,
    val clubName: String?,
    val now: Instant,
)

internal fun LoadedTimetable.defaultFilter(): DayFilter {
    val today = venueToday(timetable, now)
    return if (today != null && timetable.day(today) != null) DayFilter.Day(today) else DayFilter.All
}

internal fun LoadedTimetable.toUiState(
    filter: DayFilter,
    previous: TimetableUiState,
): TimetableUiState {
    val days = timetable.days
    val shown =
        when (filter) {
            DayFilter.All -> days.filter { it.classes.isNotEmpty() }
            is DayFilter.Day -> days.filter { it.date == filter.date }
        }
    return previous.copy(
        phase = TimetableUiState.Phase.Content,
        clubName = clubName,
        chips =
            listOf(DayFilter.All) + days.map { DayFilter.Day(it.date) },
        selected = filter,
        sections =
            shown.map { day ->
                DaySection(day.date, day.classes.map { it.toRow(now) })
            },
        error = null,
    )
}

internal fun ClassSession.toRow(now: Instant) =
    ClassRowUi(
        id = id,
        clubId = clubId,
        title = title,
        trainer = trainer,
        type = type,
        startsAt = startsAt.time,
        endsAt = endsAt?.time,
        availability = availability(),
        isPast = isPast(now),
    )

internal fun ClassSession.availability(): Availability =
    when {
        status == ClassStatus.CANCELLED -> Availability.Cancelled
        userBookingStatus == UserBookingStatus.BOOKED -> Availability.Booked
        userBookingStatus == UserBookingStatus.WAITLISTED -> Availability.Waitlisted
        isFull -> Availability.Full
        else -> Availability.Spots(available)
    }

/** Today at the club (its IANA zone, else the offset the API sent), not on the device. */
internal fun venueToday(
    timetable: Timetable,
    now: Instant,
): LocalDate? {
    val sample = timetable.days.firstNotNullOfOrNull { it.classes.firstOrNull() }
    val zone =
        sample?.timezone?.let { runCatching { TimeZone.of(it) }.getOrNull() }
            ?: sample?.startsAt?.offset?.asTimeZone()
    return zone?.let { now.toLocalDateTime(it).date } ?: timetable.selectedDate
}

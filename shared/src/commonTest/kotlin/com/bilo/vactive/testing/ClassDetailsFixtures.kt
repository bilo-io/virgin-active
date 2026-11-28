package com.bilo.vactive.testing

import com.bilo.vactive.booking.presentation.BookingConfirmation
import com.bilo.vactive.booking.presentation.CancelPrompt
import com.bilo.vactive.booking.presentation.ClassDetailsError
import com.bilo.vactive.booking.presentation.ClassDetailsUiState
import com.bilo.vactive.booking.presentation.toUi
import com.bilo.vactive.core.domain.VenueDateTime
import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.ClassType
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.domain.TimetableDay
import com.bilo.vactive.timetable.domain.UserBookingStatus

/**
 * Sea Point classes around [Fixtures.NOW] (Fri 15 May 2026, 07:00 in Cape Town), shaped like the API's
 * `ClassInstance`: [later] starts in 25 h (outside the 12-hour window), [soon] in 10 h 30 (inside it).
 */
object ClassDetailsFixtures {
    const val CLUB_ID = "club_sea_point"
    const val CLUB_NAME = "Virgin Active Sea Point"
    const val LATER_ID = "sp-power-spin::2026-05-16"
    const val SOON_ID = "sp-rpm-spin::2026-05-15"
    const val PAST_ID = "sp-sunrise-yoga::2026-05-11"

    @Suppress("LongParameterList") // mirrors the API's ClassInstance fields
    fun session(
        id: String = LATER_ID,
        title: String = "Power Spin",
        trainer: String = "Thabo Ndlovu",
        type: ClassType = ClassType.SPIN,
        startsAt: String = "2026-05-16T08:00:00+02:00",
        endsAt: String = "2026-05-16T08:45:00+02:00",
        spots: Int = 18,
        available: Int = 5,
        waitlistCount: Int = 0,
        status: ClassStatus = ClassStatus.AVAILABLE,
        user: UserBookingStatus = UserBookingStatus.NONE,
    ) = ClassSession(
        id = id,
        clubId = CLUB_ID,
        title = title,
        trainer = trainer,
        type = type,
        startsAt = VenueDateTime.parse(startsAt),
        endsAt = VenueDateTime.parse(endsAt),
        timezone = "Africa/Johannesburg",
        spots = spots,
        available = available,
        waitlistCount = waitlistCount,
        status = status,
        userBookingStatus = user,
    )

    val later = session()
    val laterFull = session(available = 0, waitlistCount = 3, status = ClassStatus.FULL)
    val laterBooked = session(available = 4, user = UserBookingStatus.BOOKED)
    val laterWaitlisted =
        session(available = 0, waitlistCount = 4, status = ClassStatus.FULL, user = UserBookingStatus.WAITLISTED)
    val laterCancelled = session(status = ClassStatus.CANCELLED)
    val soonBooked =
        session(
            id = SOON_ID,
            title = "RPM Spin",
            startsAt = "2026-05-15T17:30:00+02:00",
            endsAt = "2026-05-15T18:15:00+02:00",
            available = 11,
            user = UserBookingStatus.BOOKED,
        )
    val soonWaitlisted =
        soonBooked.copy(available = 0, status = ClassStatus.FULL, userBookingStatus = UserBookingStatus.WAITLISTED)
    val past =
        session(
            id = PAST_ID,
            title = "Sunrise Yoga",
            trainer = "Lerato Molefe",
            type = ClassType.YOGA,
            startsAt = "2026-05-11T07:00:00+02:00",
            endsAt = "2026-05-11T08:00:00+02:00",
            spots = 20,
            available = 19,
        )

    /** The club's week holding just [sessions] (the lookup searches every day). */
    fun week(vararg sessions: ClassSession): Timetable =
        Timetable(
            clubId = CLUB_ID,
            weekStart = null,
            weekEnd = null,
            selectedDate = null,
            days = sessions.groupBy { it.startsAt.date }.map { (date, classes) -> TimetableDay(date, classes) },
        )

    /** A content state as the view model would build it at [Fixtures.NOW]. */
    fun content(
        session: ClassSession,
        confirmation: BookingConfirmation? = null,
        cancelPrompt: CancelPrompt? = null,
    ) = ClassDetailsUiState(
        phase = ClassDetailsUiState.Phase.Content,
        details = session.toUi(Fixtures.NOW, CLUB_NAME),
        confirmation = confirmation,
        cancelPrompt = cancelPrompt,
    )

    val loading = ClassDetailsUiState()
    val notFound = ClassDetailsUiState(phase = ClassDetailsUiState.Phase.NotFound)
    val error = ClassDetailsUiState(phase = ClassDetailsUiState.Phase.Error, error = ClassDetailsError.Network)
}

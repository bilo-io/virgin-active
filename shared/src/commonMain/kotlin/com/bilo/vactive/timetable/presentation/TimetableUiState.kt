package com.bilo.vactive.timetable.presentation

import androidx.compose.runtime.Immutable
import com.bilo.vactive.timetable.domain.ClassType
import kotlinx.datetime.LocalDate

/** Everything the timetable screen renders. Built only by [TimetableViewModel]. */
@Immutable
data class TimetableUiState(
    val phase: Phase = Phase.Loading,
    val clubName: String? = null,
    val chips: List<DayChip> = emptyList(),
    val selected: DayFilter = DayFilter.All,
    /** The day sections for [selected]. A single-day filter always has exactly one section, even if empty. */
    val sections: List<DaySection> = emptyList(),
    /** `true` only for a user-initiated pull-to-refresh. Silent refreshes keep the content as is. */
    val isRefreshing: Boolean = false,
    val error: TimetableError? = null,
) {
    enum class Phase { Loading, Content, Error }

    /** `true` when the current filter shows no classes at all. */
    val isEmpty: Boolean get() = sections.all { it.classes.isEmpty() }
}

sealed interface DayFilter {
    data object All : DayFilter

    data class Day(
        val date: LocalDate,
    ) : DayFilter
}

/** One filter chip. [label] is the short weekday ("Mon") from the API's date; [description] is for screen readers. */
@Immutable
data class DayChip(
    val filter: DayFilter,
    val label: String,
    val description: String,
)

@Immutable
data class DaySection(
    val date: LocalDate,
    /** "Thu, May 14". */
    val header: String,
    val classes: List<ClassRowUi>,
)

@Immutable
data class ClassRowUi(
    val id: String,
    val clubId: String,
    val title: String,
    val trainer: String,
    val type: ClassType,
    /** Venue-local, as the API sent it: "6:00 AM – 6:45 AM". */
    val timeRange: String,
    val availability: Availability,
    /** Started already: greyed out, not openable for booking. */
    val isPast: Boolean,
) {
    /** Past and cancelled classes can't be booked: greyed out and not clickable. */
    val isOpenable: Boolean get() = !isPast && availability != Availability.Cancelled
}

/** What the row's status slot shows. Precedence: cancelled, booked, waitlisted, full, spots. */
sealed interface Availability {
    data object Booked : Availability

    data object Waitlisted : Availability

    data object Cancelled : Availability

    data object Full : Availability

    data class Spots(
        val count: Int,
    ) : Availability
}

/** A failure the user can read. [canRetry] controls whether the screen offers a retry button. */
enum class TimetableError(
    val canRetry: Boolean,
) {
    Network(true),
    Timeout(true),
    Server(true),
    RateLimited(true),
    DateOutOfRange(true),
    ClubNotFound(false),
    SessionExpired(false),
    NoHomeClub(false),
    Unknown(true),
}

sealed interface TimetableEffect {
    /** A pull-to-refresh failed while older content is still on screen. */
    data class RefreshFailed(
        val error: TimetableError,
    ) : TimetableEffect
}

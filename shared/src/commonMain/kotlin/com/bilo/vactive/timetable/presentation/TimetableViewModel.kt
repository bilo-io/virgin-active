package com.bilo.vactive.timetable.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.domain.TimetableRepository
import com.bilo.vactive.timetable.domain.UserBookingStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Loads one club's current week and exposes it filtered by day.
 *
 * [clubId] `null` means the signed-in member's home club. Refresh on return: the screen calls [onResume] on every
 * lifecycle `ON_RESUME`, and the tab's back-stack entry resumes again after ClassDetails is popped or the user
 * returns to the tab, so a booking made elsewhere shows up without a manual refresh. It reloads silently
 * (content stays, no spinner) and is skipped while a load is already running, which also swallows the resume
 * that fires right after the first composition.
 */
class TimetableViewModel(
    private val clubId: String?,
    private val repository: TimetableRepository,
    private val session: SessionManager,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(TimetableUiState())
    val state: StateFlow<TimetableUiState> = _state.asStateFlow()

    private val _effects = Channel<TimetableEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var loaded: Loaded? = null
    private var loadJob: Job? = null

    init {
        load(showSpinner = true)
    }

    fun onSelectDay(filter: DayFilter) {
        val current = loaded ?: return
        _state.update { render(current, filter, it) }
    }

    fun onRetry() = load(showSpinner = true)

    /** Pull-to-refresh: keeps the content, shows the refresh indicator, reports a failure as an effect. */
    fun onRefresh() {
        if (loadJob?.isActive == true) return
        _state.update { it.copy(isRefreshing = true) }
        load(showSpinner = false, reportFailure = true)
    }

    fun onResume() {
        if (loaded == null || loadJob?.isActive == true) return
        load(showSpinner = false)
    }

    private fun load(
        showSpinner: Boolean,
        reportFailure: Boolean = false,
    ) {
        if (loadJob?.isActive == true) return
        if (showSpinner) _state.update { TimetableUiState(phase = TimetableUiState.Phase.Loading) }
        loadJob =
            viewModelScope.launch {
                val club = resolveClub()
                if (club == null) {
                    fail(TimetableError.NoHomeClub, showSpinner || loaded == null, reportFailure)
                    return@launch
                }
                when (val result = repository.timetable(club.id)) {
                    is AppResult.Success -> {
                        val data = Loaded(result.value, club.name, clock.now())
                        loaded = data
                        _state.update { render(data, it.selectionOrDefault(data), it).copy(isRefreshing = false) }
                    }

                    is AppResult.Failure -> {
                        fail(result.error.toTimetableError(), loaded == null, reportFailure)
                    }
                }
            }
    }

    private fun fail(
        error: TimetableError,
        asScreen: Boolean,
        report: Boolean,
    ) {
        if (asScreen) {
            _state.value = TimetableUiState(phase = TimetableUiState.Phase.Error, error = error)
        } else {
            _state.update { it.copy(isRefreshing = false) }
            if (report) _effects.trySend(TimetableEffect.RefreshFailed(error))
        }
    }

    private data class Club(
        val id: String,
        val name: String?,
    )

    private fun resolveClub(): Club? {
        val home = (session.state.value as? SessionState.LoggedIn)?.user?.homeClub
        val id = clubId ?: home?.id ?: return null
        return Club(id, home?.takeIf { it.id == id }?.name)
    }

    private data class Loaded(
        val timetable: Timetable,
        val clubName: String?,
        val now: Instant,
    )

    /** Keeps the user's chip if it still exists in the new week; otherwise today's day, or All. */
    private fun TimetableUiState.selectionOrDefault(data: Loaded): DayFilter {
        val dates = data.timetable.days.map { it.date }
        val current = selected
        val stillValid =
            phase == TimetableUiState.Phase.Content && (current is DayFilter.All || current in dates.asFilters())
        return if (stillValid) current else defaultFilter(data)
    }

    private fun List<LocalDate>.asFilters() = map { DayFilter.Day(it) }

    private fun defaultFilter(data: Loaded): DayFilter {
        val today = venueToday(data.timetable, data.now)
        return if (today != null && data.timetable.day(today) != null) DayFilter.Day(today) else DayFilter.All
    }

    private fun render(
        data: Loaded,
        filter: DayFilter,
        previous: TimetableUiState,
    ): TimetableUiState {
        val days = data.timetable.days
        val shown =
            when (filter) {
                DayFilter.All -> days.filter { it.classes.isNotEmpty() }
                is DayFilter.Day -> days.filter { it.date == filter.date }
            }
        return previous.copy(
            phase = TimetableUiState.Phase.Content,
            clubName = data.clubName,
            chips =
                listOf(DayChip(DayFilter.All, "All", "All days")) +
                    days.map { DayChip(DayFilter.Day(it.date), it.date.shortWeekday(), it.date.spokenDate()) },
            selected = filter,
            sections =
                shown.map { day ->
                    DaySection(day.date, day.date.sectionHeader(), day.classes.map { it.toRow(data.now) })
                },
            error = null,
        )
    }

    private fun ClassSession.toRow(now: Instant) =
        ClassRowUi(
            id = id,
            clubId = clubId,
            title = title,
            trainer = trainer,
            type = type,
            timeRange = timeRange(startsAt, endsAt),
            availability = availability(),
            isPast = isPast(now),
        )

    private fun ClassSession.availability(): Availability =
        when {
            userBookingStatus == UserBookingStatus.BOOKED -> Availability.Booked
            userBookingStatus == UserBookingStatus.WAITLISTED -> Availability.Waitlisted
            status == ClassStatus.CANCELLED -> Availability.Cancelled
            isFull -> Availability.Full
            else -> Availability.Spots(available)
        }

    /** Today at the club (its IANA zone, else the offset the API sent), not on the device. */
    private fun venueToday(
        timetable: Timetable,
        now: Instant,
    ): LocalDate? {
        val sample = timetable.days.firstNotNullOfOrNull { it.classes.firstOrNull() }
        val zone =
            sample?.timezone?.let { runCatching { TimeZone.of(it) }.getOrNull() }
                ?: sample?.startsAt?.offset?.asTimeZone()
        return zone?.let { now.toLocalDateTime(it).date } ?: timetable.selectedDate
    }
}

internal fun DomainError.toTimetableError(): TimetableError =
    when (this) {
        DomainError.Network -> TimetableError.Network
        DomainError.Timeout -> TimetableError.Timeout
        is DomainError.Server -> TimetableError.Server
        is DomainError.RateLimited -> TimetableError.RateLimited
        DomainError.DateOutOfRange, DomainError.InvalidDate -> TimetableError.DateOutOfRange
        DomainError.NotFound.Club -> TimetableError.ClubNotFound
        DomainError.SessionExpired -> TimetableError.SessionExpired
        else -> TimetableError.Unknown
    }

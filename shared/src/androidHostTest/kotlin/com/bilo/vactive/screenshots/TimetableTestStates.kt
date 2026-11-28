package com.bilo.vactive.screenshots

import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.FakeTimetableRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.Fixtures
import com.bilo.vactive.testing.TimetableFixtures
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.presentation.DayFilter
import com.bilo.vactive.timetable.presentation.TimetableUiState
import com.bilo.vactive.timetable.presentation.TimetableViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Builds real [TimetableUiState]s by running the real view model against fixtures, so screenshots can't drift. */
@OptIn(ExperimentalCoroutinesApi::class)
object TimetableTestStates {
    val seaPointNow: Instant = Fixtures.NOW

    fun state(
        timetable: Timetable = TimetableFixtures.seaPointWeek,
        user: User = AuthFixtures.avidUser,
        now: Instant = seaPointNow,
        filter: DayFilter? = null,
    ): TimetableUiState {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val auth = FakeAuthRepository(SessionState.LoggedIn(user))
            val vm =
                TimetableViewModel(
                    null,
                    FakeTimetableRepository(AppResult.Success(timetable)),
                    SessionManager(auth),
                    FixedClock(now),
                )
            if (filter != null) vm.onSelectDay(filter)
            return vm.state.value
        } finally {
            Dispatchers.resetMain()
        }
    }

    fun day(
        year: Int = 2026,
        month: Int = 5,
        day: Int,
    ) = DayFilter.Day(LocalDate(year, month, day))

    /** Sea Point with one class made full and nothing else changed, so one list shows every status. */
    fun seaPointWithFullClass(): Timetable {
        val week = TimetableFixtures.seaPointWeek
        return week.copy(
            days =
                week.days.map { d ->
                    d.copy(
                        classes =
                            d.classes.map {
                                if (it.id == "sp-pilates-core::2026-05-12") {
                                    it.copy(status = ClassStatus.FULL, available = 0)
                                } else {
                                    it
                                }
                            },
                    )
                },
        )
    }

    fun seaPointWithEmptyFriday(): Timetable {
        val week = TimetableFixtures.seaPointWeek
        return week.copy(days = week.days.map { if (it.date.day == 15) it.copy(classes = emptyList()) else it })
    }
}

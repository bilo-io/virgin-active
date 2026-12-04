package com.bilo.vactive.screenshots

import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.TimetableFixtures
import com.bilo.vactive.timetable.presentation.DayFilter
import com.bilo.vactive.timetable.presentation.TimetableError
import com.bilo.vactive.timetable.presentation.TimetableScreen
import com.bilo.vactive.timetable.presentation.TimetableUiState
import org.junit.Test
import kotlin.time.Instant

/** Screenshots of the stateless timetable screen. Sea Point is `+02:00`, Aldersgate (London) `+01:00`. */
class TimetableScreenshotTest : ScreenshotTest() {
    private fun shoot(state: TimetableUiState) {
        setContent {
            TimetableScreen(state = state, onSelectDay = {}, onOpenClass = { _, _ -> }, onRetry = {}, onRefresh = {})
        }
        capture()
    }

    @Test
    fun loading() = shoot(TimetableUiState())

    @Test
    fun loadingMidShimmer() {
        // Frozen clock, then half a sweep: the light band sits mid-row in every bone.
        composeRule.mainClock.autoAdvance = false
        setContent {
            TimetableScreen(
                state = TimetableUiState(),
                onSelectDay = {},
                onOpenClass = { _, _ -> },
                onRetry = {},
                onRefresh = {},
            )
        }
        composeRule.mainClock.advanceTimeBy(SHIMMER_HALF_SWEEP_MILLIS)
        capture()
    }

    @Test
    fun errorNetwork() = shoot(TimetableUiState(phase = TimetableUiState.Phase.Error, error = TimetableError.Network))

    @Test
    fun errorClubNotFoundNoRetry() =
        shoot(TimetableUiState(phase = TimetableUiState.Phase.Error, error = TimetableError.ClubNotFound))

    @Test
    fun capeTownAll() = shoot(TimetableTestStates.state(filter = DayFilter.All))

    @Test
    fun capeTownSingleDay() = shoot(TimetableTestStates.state(filter = TimetableTestStates.day(day = 13)))

    @Test
    fun capeTownTodayDefault() = shoot(TimetableTestStates.state())

    @Test
    fun mixedStatuses() =
        shoot(
            TimetableTestStates.state(
                timetable = TimetableTestStates.seaPointWithFullClass(),
                // Mon 11 May 06:30 in Cape Town: Power Spin (booked) has started, the rest of the week is ahead.
                now = Instant.parse("2026-05-11T04:30:00Z"),
                filter = DayFilter.All,
            ),
        )

    @Test
    fun emptyDay() = shoot(TimetableTestStates.state(timetable = TimetableTestStates.seaPointWithEmptyFriday()))

    @Test
    fun londonAll() =
        shoot(
            TimetableTestStates.state(
                timetable = TimetableFixtures.aldersgateWeek,
                user = AuthFixtures.swimmerUser,
                filter = DayFilter.All,
            ),
        )

    @Test
    fun londonSingleDay() =
        shoot(
            TimetableTestStates.state(
                timetable = TimetableFixtures.aldersgateWeek,
                user = AuthFixtures.swimmerUser,
                filter = TimetableTestStates.day(day = 13),
            ),
        )
}

private const val SHIMMER_HALF_SWEEP_MILLIS = 550L

package com.bilo.vactive.timetable.presentation

import app.cash.turbine.test
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.FakeTimetableRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.TimetableFixtures
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.Timetable
import com.bilo.vactive.timetable.domain.TimetableRepository
import com.bilo.vactive.timetable.domain.UserBookingStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TimetableViewModelTest {
    private val clock = FixedClock()
    private val repository = FakeTimetableRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        clubId: String? = null,
        user: User? = AuthFixtures.avidUser,
    ): TimetableViewModel {
        val auth = FakeAuthRepository(if (user != null) SessionState.LoggedIn(user) else SessionState.LoggedOut())
        return TimetableViewModel(clubId, repository, SessionManager(auth), clock)
    }

    private val friday = LocalDate(2026, 5, 15)

    private fun TimetableUiState.row(id: String) = sections.flatMap { it.classes }.single { it.id == id }

    @Test
    fun `loads the home club week and shows today's chip selected`() {
        val vm = viewModel()
        val state = vm.state.value
        assertEquals("club_sea_point", repository.calls.single().first)
        assertEquals(TimetableUiState.Phase.Content, state.phase)
        assertEquals("Virgin Active Sea Point", state.clubName)
        assertEquals(listOf("All", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), state.chips.map { it.label })
        assertEquals(DayFilter.Day(friday), state.selected)
        assertEquals(listOf("Fri, May 15"), state.sections.map { it.header })
    }

    @Test
    fun `starts in loading before the repository answers`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val slow =
                object : TimetableRepository {
                    override suspend fun timetable(
                        clubId: String,
                        date: LocalDate?,
                    ): AppResult<Timetable> {
                        gate.await()
                        return repository.result
                    }
                }
            val auth = FakeAuthRepository(SessionState.LoggedIn(AuthFixtures.avidUser))
            val vm = TimetableViewModel(null, slow, SessionManager(auth), clock)
            assertEquals(TimetableUiState.Phase.Loading, vm.state.value.phase)
            gate.complete(Unit)
            assertEquals(TimetableUiState.Phase.Content, vm.state.value.phase)
        }

    @Test
    fun `explicit clubId wins over the home club and has no name`() {
        repository.result = AppResult.Success(TimetableFixtures.aldersgateWeek)
        val vm = viewModel(clubId = "club_aldersgate")
        assertEquals("club_aldersgate", repository.calls.single().first)
        assertNull(vm.state.value.clubName)
    }

    @Test
    fun `london member sees her club's name and London wall-clock times`() {
        repository.result = AppResult.Success(TimetableFixtures.aldersgateWeek)
        val vm = viewModel(user = AuthFixtures.swimmerUser)
        val state = vm.state.value
        assertEquals("Virgin Active Aldersgate", state.clubName)
        val ranges =
            state.sections
                .single()
                .classes
                .map { it.timeRange }
        assertEquals(listOf("6:30 AM – 7:00 AM", "5:00 PM – 6:00 PM"), ranges)
    }

    @Test
    fun `default chip is All when today is outside the returned week`() {
        clock.now = Instant.parse("2026-05-20T05:00:00Z")
        val vm = viewModel()
        assertEquals(DayFilter.All, vm.state.value.selected)
        assertEquals(7, vm.state.value.sections.size)
    }

    @Test
    fun `today is read in the club's zone not UTC`() {
        // 23:30 UTC Thu is already 01:30 Fri in Cape Town.
        clock.now = Instant.parse("2026-05-14T23:30:00Z")
        assertEquals(DayFilter.Day(friday), viewModel().state.value.selected)
    }

    @Test
    fun `selecting chips filters the list`() {
        val vm = viewModel()
        vm.onSelectDay(DayFilter.Day(LocalDate(2026, 5, 12)))
        assertEquals(
            listOf("Aqua Lanes", "Pilates Core"),
            vm.state.value.sections
                .single()
                .classes
                .map { it.title },
        )
        vm.onSelectDay(DayFilter.All)
        assertEquals(7, vm.state.value.sections.size)
        assertEquals(DayFilter.All, vm.state.value.selected)
    }

    @Test
    fun `a day without classes is an empty day`() {
        val week = TimetableFixtures.seaPointWeek
        repository.result =
            AppResult.Success(
                week.copy(days = week.days.map { if (it.date.day == 15) it.copy(classes = emptyList()) else it }),
            )
        val vm = viewModel()
        assertTrue(vm.state.value.isEmpty)
        assertEquals(1, vm.state.value.sections.size)
        vm.onSelectDay(DayFilter.All)
        assertFalse(vm.state.value.isEmpty)
        assertEquals(6, vm.state.value.sections.size)
    }

    @Test
    fun `a class starting exactly now is past, a minute later is not`() {
        val vm = viewModel()
        // Deep Stretch Yoga starts 07:00 +02:00 = 05:00Z = NOW.
        assertTrue(
            vm.state.value
                .row("sp-deep-stretch::2026-05-15")
                .isPast,
        )
        assertFalse(
            vm.state.value
                .row("sp-rpm-spin::2026-05-15")
                .isPast,
        )
        clock.now = Instant.parse("2026-05-15T04:59:00Z")
        vm.onResume()
        assertFalse(
            vm.state.value
                .row("sp-deep-stretch::2026-05-15")
                .isPast,
        )
    }

    @Test
    fun `availability precedence is booked, waitlisted, full, spots`() {
        val vm = viewModel()
        vm.onSelectDay(DayFilter.Day(LocalDate(2026, 5, 11)))
        assertEquals(
            Availability.Booked,
            vm.state.value
                .row("sp-power-spin::2026-05-11")
                .availability,
        )
        assertEquals(
            Availability.Waitlisted,
            vm.state.value
                .row("sp-hiit-lab::2026-05-11")
                .availability,
        )
        vm.onSelectDay(DayFilter.Day(friday))
        assertEquals(
            Availability.Full,
            vm.state.value
                .row("sp-deep-stretch::2026-05-15")
                .availability,
        )
        assertEquals(
            Availability.Spots(18),
            vm.state.value
                .row("sp-rpm-spin::2026-05-15")
                .availability,
        )
    }

    @Test
    fun `rows are sorted by start time and carry the 12 hour range`() {
        val vm = viewModel()
        val rows =
            vm.state.value.sections
                .single()
                .classes
        assertEquals(listOf("7:00 AM – 8:00 AM", "5:30 PM – 6:15 PM"), rows.map { it.timeRange })
        assertEquals("club_sea_point", rows.first().clubId)
    }

    @Test
    fun `network error then retry succeeds`() {
        repository.result = AppResult.Failure(DomainError.Network)
        val vm = viewModel()
        assertEquals(TimetableUiState.Phase.Error, vm.state.value.phase)
        assertEquals(TimetableError.Network, vm.state.value.error)
        assertTrue(
            vm.state.value.error!!
                .canRetry,
        )

        repository.result = AppResult.Success(TimetableFixtures.seaPointWeek)
        vm.onRetry()
        assertEquals(TimetableUiState.Phase.Content, vm.state.value.phase)
        assertNull(vm.state.value.error)
        assertEquals(2, repository.calls.size)
    }

    @Test
    fun `errors map to friendly kinds with retry only where it can help`() {
        val expected =
            mapOf(
                DomainError.Timeout to (TimetableError.Timeout to true),
                DomainError.Server() to (TimetableError.Server to true),
                DomainError.DateOutOfRange to (TimetableError.DateOutOfRange to true),
                DomainError.NotFound.Club to (TimetableError.ClubNotFound to false),
                DomainError.SessionExpired to (TimetableError.SessionExpired to false),
                DomainError.Unknown() to (TimetableError.Unknown to true),
            )
        expected.forEach { (domain, kind) ->
            repository.result = AppResult.Failure(domain)
            val error = viewModel().state.value.error
            assertEquals(kind.first, error)
            assertEquals(kind.second, error!!.canRetry)
        }
    }

    @Test
    fun `a signed-out session is a session error, a user without a club is a no-club error`() {
        assertEquals(TimetableError.SessionExpired, viewModel(user = null).state.value.error)
        val clubless = viewModel(user = AuthFixtures.avidUser.copy(homeClub = null))
        assertEquals(TimetableError.NoHomeClub, clubless.state.value.error)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `a clock tick greys out a class that has started since the load`() {
        clock.now = Instant.parse("2026-05-15T04:00:00Z")
        val vm = viewModel()
        assertFalse(
            vm.state.value
                .row("sp-deep-stretch::2026-05-15")
                .isPast,
        )
        clock.now = Instant.parse("2026-05-15T05:30:00Z")
        vm.onTick()
        assertTrue(
            vm.state.value
                .row("sp-deep-stretch::2026-05-15")
                .isPast,
        )
        assertFalse(
            vm.state.value
                .row("sp-deep-stretch::2026-05-15")
                .isOpenable,
        )
        assertEquals(1, repository.calls.size)
    }

    @Test
    fun `a cancelled class shows cancelled even if booked and is not openable`() {
        val week = TimetableFixtures.seaPointWeek
        repository.result =
            AppResult.Success(
                week.copy(
                    days =
                        week.days.map { day ->
                            day.copy(
                                classes =
                                    day.classes.map {
                                        if (it.id == "sp-rpm-spin::2026-05-15") {
                                            it.copy(
                                                status = ClassStatus.CANCELLED,
                                                userBookingStatus = UserBookingStatus.BOOKED,
                                            )
                                        } else {
                                            it
                                        }
                                    },
                            )
                        },
                ),
            )
        val row = viewModel().state.value.row("sp-rpm-spin::2026-05-15")
        assertEquals(Availability.Cancelled, row.availability)
        assertFalse(row.isOpenable)
    }

    @Test
    fun `returning to the tab retries a failed first load`() {
        repository.result = AppResult.Failure(DomainError.Network)
        val vm = viewModel()
        repository.result = AppResult.Success(TimetableFixtures.seaPointWeek)
        vm.onResume()
        assertEquals(TimetableUiState.Phase.Content, vm.state.value.phase)
    }

    @Test
    fun `a session that ended while away replaces stale rows with the error`() {
        val vm = viewModel()
        repository.result = AppResult.Failure(DomainError.SessionExpired)
        vm.onResume()
        assertEquals(TimetableUiState.Phase.Error, vm.state.value.phase)
        assertEquals(TimetableError.SessionExpired, vm.state.value.error)
    }

    @Test
    fun `resume reloads silently so an external booking shows up`() {
        val vm = viewModel()
        vm.onSelectDay(DayFilter.Day(friday))
        assertEquals(
            Availability.Spots(18),
            vm.state.value
                .row("sp-rpm-spin::2026-05-15")
                .availability,
        )

        val week = TimetableFixtures.seaPointWeek
        repository.result =
            AppResult.Success(
                week.copy(
                    days =
                        week.days.map { day ->
                            day.copy(
                                classes =
                                    day.classes.map {
                                        if (it.id == "sp-rpm-spin::2026-05-15") {
                                            it.copy(userBookingStatus = UserBookingStatus.BOOKED)
                                        } else {
                                            it
                                        }
                                    },
                            )
                        },
                ),
            )
        vm.onResume()
        val state = vm.state.value
        assertEquals(Availability.Booked, state.row("sp-rpm-spin::2026-05-15").availability)
        assertEquals(DayFilter.Day(friday), state.selected)
        assertFalse(state.isRefreshing)
        assertEquals(2, repository.calls.size)
    }

    @Test
    fun `a failed silent resume keeps the content`() {
        val vm = viewModel()
        repository.result = AppResult.Failure(DomainError.Network)
        vm.onResume()
        assertEquals(TimetableUiState.Phase.Content, vm.state.value.phase)
        assertFalse(
            vm.state.value.sections
                .isEmpty(),
        )
    }

    @Test
    fun `failed pull to refresh keeps content and emits an effect`() =
        runTest {
            val vm = viewModel()
            vm.effects.test {
                repository.result = AppResult.Failure(DomainError.Timeout)
                vm.onRefresh()
                assertEquals(TimetableEffect.RefreshFailed(TimetableError.Timeout), awaitItem())
                assertFalse(vm.state.value.isRefreshing)
                assertEquals(TimetableUiState.Phase.Content, vm.state.value.phase)
            }
        }

    @Test
    fun `user's chip survives a refresh`() {
        val vm = viewModel()
        vm.onSelectDay(DayFilter.Day(LocalDate(2026, 5, 13)))
        vm.onRefresh()
        assertEquals(DayFilter.Day(LocalDate(2026, 5, 13)), vm.state.value.selected)
    }

    @Test
    fun `state flow emits loading then content`() =
        runTest {
            val vm = viewModel()
            vm.state.test {
                assertIs<TimetableUiState>(awaitItem())
                vm.onSelectDay(DayFilter.All)
                assertEquals(DayFilter.All, awaitItem().selected)
            }
        }

    @Test
    fun `time formatting handles midnight, noon and padding`() {
        val t = { h: Int, m: Int -> LocalTime(h, m) }
        assertEquals("12:05 AM", t(0, 5).clock12())
        assertEquals("12:00 PM", t(12, 0).clock12())
        assertEquals("1:30 PM", t(13, 30).clock12())
        assertEquals("Thu, May 14", LocalDate(2026, 5, 14).sectionHeader())
        assertEquals("Thursday 14 May", LocalDate(2026, 5, 14).spokenDate())
    }
}

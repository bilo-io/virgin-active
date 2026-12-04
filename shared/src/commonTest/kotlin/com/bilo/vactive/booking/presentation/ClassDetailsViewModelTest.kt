package com.bilo.vactive.booking.presentation

import app.cash.turbine.test
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.booking.domain.BookingResult
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.ClassDetailsFixtures
import com.bilo.vactive.testing.ClassDetailsFixtures.LATER_ID
import com.bilo.vactive.testing.ClassDetailsFixtures.SOON_ID
import com.bilo.vactive.testing.ClassDetailsFixtures.week
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.FakeBookingRepository
import com.bilo.vactive.testing.FakeReminderRepository
import com.bilo.vactive.testing.FakeTimetableRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.UserBookingStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ClassDetailsViewModelTest {
    private val clock = FixedClock()
    private val timetable = FakeTimetableRepository()
    private val bookings = FakeBookingRepository()
    private val reminders = FakeReminderRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        noticeScope.cancel()
        Dispatchers.resetMain()
    }

    /** Every notice the view model sent, in order. */
    private val notices = mutableListOf<Notice>()
    private val noticeScope = CoroutineScope(Dispatchers.Unconfined)
    private val lastNotice get() = notices.lastOrNull()

    private fun viewModel(
        vararg sessions: ClassSession,
        classId: String = sessions.firstOrNull()?.id ?: LATER_ID,
    ): ClassDetailsViewModel {
        timetable.result = AppResult.Success(week(*sessions))
        val auth = FakeAuthRepository(SessionState.LoggedIn(AuthFixtures.avidUser))
        return ClassDetailsViewModel(
            clubId = ClassDetailsFixtures.CLUB_ID,
            classId = classId,
            timetable = timetable,
            bookings = bookings,
            reminders = reminders,
            session = SessionManager(auth),
            clock = clock,
        ).also { vm -> noticeScope.launch { vm.notices.collect { notices += it } } }
    }

    private fun serverNowHas(session: ClassSession) {
        timetable.result = AppResult.Success(week(session))
    }

    private val ClassDetailsViewModel.details get() = assertNotNull(state.value.details)

    // Loading

    @Test
    fun `finds the class by id in the club's week`() {
        val vm = viewModel(ClassDetailsFixtures.past, ClassDetailsFixtures.later, classId = LATER_ID)
        val state = vm.state.value
        assertEquals(ClassDetailsUiState.Phase.Content, state.phase)
        assertEquals("Power Spin", vm.details.title)
        assertEquals(LocalDate(2026, 5, 16), vm.details.date)
        assertEquals(LocalTime(8, 0), vm.details.startsAt)
        assertEquals(LocalTime(8, 45), vm.details.endsAt)
        assertEquals(ClassDetailsStatus.Available, vm.details.status)
        assertEquals(PrimaryAction.Book, state.primaryAction)
        assertEquals(listOf(ClassDetailsFixtures.CLUB_ID), timetable.calls.map { it.first })
    }

    @Test
    fun `a class missing from the week is not found`() {
        val vm = viewModel(ClassDetailsFixtures.later, classId = "sp-nope::2026-05-16")
        assertEquals(ClassDetailsUiState.Phase.NotFound, vm.state.value.phase)
    }

    @Test
    fun `an unknown club is not found`() {
        timetable.result = AppResult.Failure(DomainError.NotFound.Club)
        val vm =
            ClassDetailsViewModel(
                "club_x",
                LATER_ID,
                timetable,
                bookings,
                reminders,
                SessionManager(FakeAuthRepository()),
                clock,
            )
        assertEquals(ClassDetailsUiState.Phase.NotFound, vm.state.value.phase)
    }

    @Test
    fun `a past class is not bookable`() {
        val vm = viewModel(ClassDetailsFixtures.past)
        assertEquals(ClassDetailsStatus.Past, vm.details.status)
        assertEquals(PrimaryAction.None, vm.state.value.primaryAction)
    }

    @Test
    fun `a booked class that has started shows as past, with no cancel`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        clock.now = Instant.parse("2026-05-16T06:30:00Z")
        vm.onRetry()
        assertEquals(ClassDetailsStatus.Past, vm.details.status)
        assertEquals(PrimaryAction.None, vm.state.value.primaryAction)
    }

    @Test
    fun `a cancelled class is not bookable`() {
        val vm = viewModel(ClassDetailsFixtures.laterCancelled)
        assertEquals(ClassDetailsStatus.Cancelled, vm.details.status)
        assertEquals(PrimaryAction.None, vm.state.value.primaryAction)
    }

    @Test
    fun `full, booked and waitlisted map to their actions`() {
        assertEquals(PrimaryAction.JoinWaitlist, viewModel(ClassDetailsFixtures.laterFull).state.value.primaryAction)
        val booked = viewModel(ClassDetailsFixtures.laterBooked)
        assertEquals(PrimaryAction.CancelBooking, booked.state.value.primaryAction)
        assertNotNull(booked.details.reminder).let {
            assertEquals(ClassDetailsFixtures.CLUB_NAME, it.clubName)
            assertEquals("Africa/Johannesburg", it.timeZoneId)
            assertEquals(Instant.parse("2026-05-16T06:00:00Z"), it.startsAt)
        }
        assertEquals(
            PrimaryAction.LeaveWaitlist,
            viewModel(ClassDetailsFixtures.laterWaitlisted).state.value.primaryAction,
        )
    }

    @Test
    fun `a load failure shows a retryable error and retry recovers`() {
        timetable.result = AppResult.Failure(DomainError.Network)
        val vm =
            ClassDetailsViewModel(
                ClassDetailsFixtures.CLUB_ID,
                LATER_ID,
                timetable,
                bookings,
                reminders,
                SessionManager(FakeAuthRepository()),
                clock,
            )
        assertEquals(ClassDetailsUiState.Phase.Error, vm.state.value.phase)
        assertEquals(ClassDetailsError.Network, vm.state.value.error)
        serverNowHas(ClassDetailsFixtures.later)
        vm.onRetry()
        assertEquals(ClassDetailsUiState.Phase.Content, vm.state.value.phase)
    }

    // Booking

    @Test
    fun `book goes to the booked confirmation with the booking id`() =
        runTest {
            val vm = viewModel(ClassDetailsFixtures.later)
            bookings.bookResult = AppResult.Success(BookingResult.Booked("c8771da0", ClassDetailsFixtures.laterBooked))
            val gate = CompletableDeferred<Unit>()
            bookings.gate = gate
            vm.state.test {
                assertEquals(ClassDetailsUiState.Phase.Content, awaitItem().phase)
                vm.onBook()
                assertTrue(awaitItem().isSubmitting)
                gate.complete(Unit)
                val done = expectMostRecentItem()
                assertFalse(done.isSubmitting)
                assertEquals(ClassDetailsStatus.Booked, done.details?.status)
                assertEquals(BookingConfirmation("c8771da0", null), done.confirmation)
                assertNotNull(done.details?.reminder)
            }
            assertEquals(listOf(ClassDetailsFixtures.CLUB_ID to LATER_ID), bookings.bookCalls)
            assertEquals(listOf<Notice>(Notice.Booked), notices)
        }

    @Test
    fun `join waitlist on a full class shows the position`() {
        val vm = viewModel(ClassDetailsFixtures.laterFull)
        bookings.bookResult =
            AppResult.Success(BookingResult.Waitlisted(4, "0472bb43", ClassDetailsFixtures.laterWaitlisted))
        vm.onBook()
        val state = vm.state.value
        assertEquals(ClassDetailsStatus.Waitlisted, state.details?.status)
        assertEquals(BookingConfirmation("0472bb43", 4), state.confirmation)
        assertEquals(Notice.Waitlisted(4, filledUp = false), lastNotice)
    }

    @Test
    fun `a class that filled up between view and tap lands on the waitlist (202 for Book)`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult =
            AppResult.Success(BookingResult.Waitlisted(1, "w-1", ClassDetailsFixtures.laterWaitlisted))
        vm.onBook()
        assertEquals(ClassDetailsStatus.Waitlisted, vm.details.status)
        assertEquals(Notice.Waitlisted(1, filledUp = true), lastNotice)
    }

    @Test
    fun `a 409 after a retry is success and the class is refetched`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Success(BookingResult.Booked(bookingId = null, session = null))
        serverNowHas(ClassDetailsFixtures.laterBooked.copy(available = 2))
        vm.onBook()
        assertEquals(2, timetable.calls.size)
        assertEquals(ClassDetailsStatus.Booked, vm.details.status)
        assertEquals(2, vm.details.available)
        assertEquals(BookingConfirmation(null, null), vm.state.value.confirmation)
        assertEquals(Notice.Booked, lastNotice)
    }

    @Test
    fun `a first-attempt 409 says already booked and refreshes`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Failure(DomainError.AlreadyBooked)
        serverNowHas(ClassDetailsFixtures.laterBooked)
        vm.onBook()
        assertEquals(Notice.AlreadyBooked, lastNotice)
        assertEquals(ClassDetailsStatus.Booked, vm.details.status)
    }

    @Test
    fun `409 already waitlisted says so and refreshes`() {
        val vm = viewModel(ClassDetailsFixtures.laterFull)
        bookings.bookResult = AppResult.Failure(DomainError.AlreadyWaitlisted)
        serverNowHas(ClassDetailsFixtures.laterWaitlisted)
        vm.onBook()
        assertEquals(Notice.AlreadyWaitlisted, lastNotice)
        assertEquals(ClassDetailsStatus.Waitlisted, vm.details.status)
    }

    @Test
    fun `422 ClassInPast says so and refreshes`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Failure(DomainError.ClassInPast)
        vm.onBook()
        assertEquals(Notice.ClassInPast, lastNotice)
        assertEquals(2, timetable.calls.size)
    }

    @Test
    fun `404 ClassNotFound says so and the refetch shows not found`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Failure(DomainError.NotFound.Class)
        timetable.result = AppResult.Success(week(ClassDetailsFixtures.past))
        vm.onBook()
        assertEquals(ClassDetailsUiState.Phase.NotFound, vm.state.value.phase)
    }

    @Test
    fun `429 after the retries offers try again, which re-sends the booking`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Failure(DomainError.RateLimited(retryAfter = 1.hours))
        vm.onBook()
        val notice = assertNotNull(lastNotice)
        assertEquals(Notice.Failed(ClassDetailsError.RateLimited), notice)
        assertTrue(notice.canRetry)
        assertEquals(ClassDetailsStatus.Available, vm.details.status)

        bookings.bookResult = AppResult.Success(BookingResult.Booked("b-2", ClassDetailsFixtures.laterBooked))
        vm.onRetryNotice()
        assertEquals(2, bookings.bookCalls.size)
        assertEquals(ClassDetailsStatus.Booked, vm.details.status)
    }

    @Test
    fun `network and server failures are retryable notices`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Failure(DomainError.Server("req-1"))
        vm.onBook()
        assertEquals(Notice.Failed(ClassDetailsError.Server), lastNotice)
        bookings.bookResult = AppResult.Failure(DomainError.Network)
        vm.onBook()
        assertEquals(Notice.Failed(ClassDetailsError.Network), lastNotice)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test
    fun `a second tap while booking is ignored`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        val gate = CompletableDeferred<Unit>()
        bookings.gate = gate
        bookings.bookResult = AppResult.Success(BookingResult.Booked("b-1", ClassDetailsFixtures.laterBooked))
        vm.onBook()
        vm.onBook()
        assertTrue(vm.state.value.isSubmitting)
        gate.complete(Unit)
        vm.onBook()
        assertEquals(1, bookings.bookCalls.size)
        assertEquals(ClassDetailsStatus.Booked, vm.details.status)
    }

    @Test
    fun `a class that started since the screen opened is never sent to the server`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        clock.now = Instant.parse("2026-05-16T06:01:00Z")
        vm.onBook()
        assertEquals(emptyList(), bookings.bookCalls)
        assertEquals(Notice.ClassInPast, lastNotice)
        assertEquals(ClassDetailsStatus.Past, vm.details.status)
    }

    @Test
    fun `an older refresh never overwrites a newer write`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        // Cancel succeeds; its refresh is still waiting on the server when the user books again.
        val slowTimetable = CompletableDeferred<Unit>()
        timetable.gate = slowTimetable
        serverNowHas(ClassDetailsFixtures.later)
        vm.onCancelClick()
        vm.onCancelConfirm()
        bookings.bookResult = AppResult.Success(BookingResult.Booked("b-2", ClassDetailsFixtures.laterBooked))
        vm.onBook()
        slowTimetable.complete(Unit)
        assertEquals(ClassDetailsStatus.Booked, vm.details.status)
        assertEquals(BookingConfirmation("b-2", null), vm.state.value.confirmation)
    }

    @Test
    fun `the not-found notice survives the refresh that shows not found`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Failure(DomainError.NotFound.Class)
        timetable.result = AppResult.Success(week(ClassDetailsFixtures.past))
        vm.onBook()
        assertEquals(Notice.ClassNotFound, lastNotice)
    }

    @Test
    fun `the same failure twice is reported twice`() {
        val vm = viewModel(ClassDetailsFixtures.later)
        bookings.bookResult = AppResult.Failure(DomainError.Network)
        vm.onBook()
        vm.onBook()
        assertEquals(List<Notice>(2) { Notice.Failed(ClassDetailsError.Network) }, notices)
    }

    // Cancelling

    @Test
    fun `cancelling outside 12 h asks for a plain confirmation`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        vm.onCancelClick()
        assertEquals(CancelPrompt(leavingWaitlist = false, withinWarningWindow = false), vm.state.value.cancelPrompt)
        assertEquals(emptyList(), bookings.cancelCalls)
    }

    @Test
    fun `cancelling inside 12 h warns about forfeiting the cost`() {
        val vm = viewModel(ClassDetailsFixtures.soonBooked)
        assertTrue(vm.details.startsSoon)
        vm.onCancelClick()
        assertEquals(CancelPrompt(leavingWaitlist = false, withinWarningWindow = true), vm.state.value.cancelPrompt)
    }

    @Test
    fun `dismissing the dialog keeps the booking`() {
        val vm = viewModel(ClassDetailsFixtures.soonBooked)
        vm.onCancelClick()
        vm.onCancelDismiss()
        assertNull(vm.state.value.cancelPrompt)
        assertEquals(emptyList(), bookings.cancelCalls)
    }

    @Test
    fun `confirming cancels, removes the reminder and shows the class as bookable`() {
        val vm = viewModel(ClassDetailsFixtures.soonBooked)
        vm.onCancelClick()
        serverNowHas(ClassDetailsFixtures.soonBooked.copy(userBookingStatus = UserBookingStatus.NONE, available = 12))
        vm.onCancelConfirm()
        assertEquals(listOf(ClassDetailsFixtures.CLUB_ID to SOON_ID), bookings.cancelCalls)
        assertEquals(listOf(SOON_ID), reminders.cancelled)
        assertEquals(ClassDetailsStatus.Available, vm.details.status)
        assertEquals(12, vm.details.available)
        assertNull(vm.state.value.confirmation)
        assertNull(vm.state.value.cancelPrompt)
        assertEquals(Notice.Cancelled, lastNotice)
    }

    @Test
    fun `cancel is optimistic when the refetch fails`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        vm.onCancelClick()
        timetable.result = AppResult.Failure(DomainError.Network)
        vm.onCancelConfirm()
        assertEquals(ClassDetailsStatus.Available, vm.details.status)
        assertEquals(5, vm.details.available)
        assertEquals(ClassDetailsUiState.Phase.Content, vm.state.value.phase)
    }

    @Test
    fun `leaving the waitlist inside 12 h has no cost warning`() {
        val vm = viewModel(ClassDetailsFixtures.soonWaitlisted)
        vm.onCancelClick()
        assertEquals(CancelPrompt(leavingWaitlist = true, withinWarningWindow = false), vm.state.value.cancelPrompt)
        serverNowHas(ClassDetailsFixtures.soonWaitlisted.copy(userBookingStatus = UserBookingStatus.NONE))
        vm.onCancelConfirm()
        assertEquals(1, bookings.cancelCalls.size)
        assertEquals(listOf(SOON_ID), reminders.cancelled)
        assertEquals(ClassDetailsStatus.Full, vm.details.status)
        assertEquals(Notice.LeftWaitlist, lastNotice)
    }

    @Test
    fun `a cancel that finds nothing still drops the reminder and refreshes`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        bookings.cancelResult = AppResult.Failure(DomainError.NotFound.Booking)
        serverNowHas(ClassDetailsFixtures.later)
        vm.onCancelClick()
        vm.onCancelConfirm()
        assertEquals(Notice.NothingToCancel, lastNotice)
        assertEquals(listOf(LATER_ID), reminders.cancelled)
        assertEquals(ClassDetailsStatus.Available, vm.details.status)
    }

    @Test
    fun `confirming after the class started never sends the cancel`() {
        val vm = viewModel(ClassDetailsFixtures.soonBooked)
        vm.onCancelClick()
        clock.now = Instant.parse("2026-05-15T15:31:00Z")
        vm.onCancelConfirm()
        assertEquals(emptyList(), bookings.cancelCalls)
        assertEquals(Notice.ClassInPast, lastNotice)
        assertEquals(ClassDetailsStatus.Past, vm.details.status)
    }

    @Test
    fun `retrying a failed cancel after the class started never sends it`() {
        val vm = viewModel(ClassDetailsFixtures.soonBooked)
        bookings.cancelResult = AppResult.Failure(DomainError.Network)
        vm.onCancelClick()
        vm.onCancelConfirm()
        clock.now = Instant.parse("2026-05-15T15:31:00Z")
        vm.onRetryNotice()
        assertEquals(1, bookings.cancelCalls.size)
        assertEquals(ClassDetailsStatus.Past, vm.details.status)
    }

    @Test
    fun `a cancel 404 for the club keeps the reminder and says the class is gone`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        bookings.cancelResult = AppResult.Failure(DomainError.NotFound.Club)
        vm.onCancelClick()
        vm.onCancelConfirm()
        assertEquals(Notice.ClassNotFound, lastNotice)
        assertEquals(emptyList(), reminders.cancelled)
    }

    @Test
    fun `cancelling on a full class with a waitlist keeps it full`() {
        val full = ClassDetailsFixtures.laterBooked.copy(available = 0, waitlistCount = 2, status = ClassStatus.FULL)
        val vm = viewModel(full)
        vm.onCancelClick()
        timetable.result = AppResult.Failure(DomainError.Network)
        vm.onCancelConfirm()
        assertEquals(0, vm.details.available)
        assertEquals(ClassDetailsStatus.Full, vm.details.status)
    }

    @Test
    fun `a failed cancel keeps the booking and the reminder, and can be retried`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        bookings.cancelResult = AppResult.Failure(DomainError.Timeout)
        vm.onCancelClick()
        vm.onCancelConfirm()
        assertEquals(Notice.Failed(ClassDetailsError.Timeout), lastNotice)
        assertEquals(ClassDetailsStatus.Booked, vm.details.status)
        assertEquals(emptyList(), reminders.cancelled)

        bookings.cancelResult = AppResult.Success(Unit)
        vm.onRetryNotice()
        assertEquals(2, bookings.cancelCalls.size)
        assertEquals(listOf(LATER_ID), reminders.cancelled)
    }

    @Test
    fun `a second confirm while cancelling is ignored`() {
        val vm = viewModel(ClassDetailsFixtures.laterBooked)
        bookings.gate = CompletableDeferred()
        vm.onCancelClick()
        vm.onCancelConfirm()
        vm.onCancelClick()
        vm.onCancelConfirm()
        assertEquals(1, bookings.cancelCalls.size)
        assertNull(vm.state.value.cancelPrompt)
    }

    @Test
    fun `cancelling a booking on a full class frees a spot until the refetch lands`() {
        val full = ClassDetailsFixtures.laterBooked.copy(available = 0, status = ClassStatus.FULL)
        val vm = viewModel(full)
        vm.onCancelClick()
        timetable.result = AppResult.Failure(DomainError.Network)
        vm.onCancelConfirm()
        assertEquals(1, vm.details.available)
        assertEquals(ClassDetailsStatus.Available, vm.details.status)
    }
}

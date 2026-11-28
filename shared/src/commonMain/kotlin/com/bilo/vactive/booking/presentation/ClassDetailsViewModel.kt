package com.bilo.vactive.booking.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.booking.domain.BookingRepository
import com.bilo.vactive.booking.domain.BookingResult
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.reminder.domain.ReminderRepository
import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.TimetableRepository
import com.bilo.vactive.timetable.domain.UserBookingStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * One class: its details, and booking, joining the waitlist, cancelling and leaving the waitlist.
 *
 * The API has no class-by-id endpoint, so the class is looked up in the club's current week by [classId].
 * After every write the class is re-read from the timetable (silently), so the screen always shows the server's
 * view; the timetable and home tabs reload on resume when the user goes back.
 */
@Suppress("TooManyFunctions") // one function per UI event
class ClassDetailsViewModel(
    private val clubId: String,
    private val classId: String,
    private val timetable: TimetableRepository,
    private val bookings: BookingRepository,
    private val reminders: ReminderRepository,
    private val session: SessionManager,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(ClassDetailsUiState())
    val state: StateFlow<ClassDetailsUiState> = _state.asStateFlow()

    // Buffered: a result that lands while the screen is in the background is shown when it comes back.
    private val _notices = Channel<Notice>(Channel.BUFFERED)

    /** One-off snackbar messages. */
    val notices: Flow<Notice> = _notices.receiveAsFlow()

    private var current: ClassSession? = null
    private var loadJob: Job? = null
    private var retryLast: (() -> Unit)? = null

    init {
        load(showSpinner = true)
    }

    fun onRetry() = load(showSpinner = true)

    /** "Book class" and "Join waitlist": the server decides which one it becomes (`201` or `202`). */
    fun onBook() {
        val tappedBook = _state.value.primaryAction == PrimaryAction.Book
        actionable(BOOK_ACTIONS) ?: return
        startWrite()
        viewModelScope.launch {
            when (val result = bookings.book(clubId, classId)) {
                is AppResult.Success -> onBooked(result.value, tappedBook)
                is AppResult.Failure -> onBookFailed(result.error)
            }
        }
    }

    /** "Cancel booking" / "Leave waitlist": opens the confirmation, with the 12-hour warning when it applies. */
    fun onCancelClick() {
        val leavingWaitlist = _state.value.primaryAction == PrimaryAction.LeaveWaitlist
        val session = actionable(CANCEL_ACTIONS) ?: return
        // Only a booking can cost money: leaving a waitlist inside the window gets the plain confirmation.
        val withinWindow =
            !leavingWaitlist && session.startsWithin(ClassSession.CANCELLATION_WARNING_WINDOW, clock.now())
        _state.update { it.copy(cancelPrompt = CancelPrompt(leavingWaitlist, withinWindow)) }
    }

    fun onCancelDismiss() = _state.update { it.copy(cancelPrompt = null) }

    fun onCancelConfirm() {
        val prompt = _state.value.cancelPrompt ?: return
        _state.update { it.copy(cancelPrompt = null) }
        cancel(prompt.leavingWaitlist)
    }

    /** The snackbar's "Try again": repeats the request that failed. */
    fun onRetryNotice() {
        val retry = retryLast ?: return
        retryLast = null
        retry()
    }

    /**
     * The class, if one of [allowed] is on offer and nothing is in flight. A class that has started since the screen
     * loaded is never sent to the server (it accepts some writes it shouldn't): it flips to past instead.
     */
    private fun actionable(allowed: Set<PrimaryAction>): ClassSession? {
        val session = current
        val state = _state.value
        val offered = session != null && !state.isSubmitting && state.primaryAction in allowed
        if (offered && session.isPast(clock.now())) {
            notify(Notice.ClassInPast)
            show(session)
        }
        return session?.takeIf { offered && !it.isPast(clock.now()) }
    }

    /** Re-checked on confirm and on retry, not just when the dialog opened: the class may have started since. */
    private fun cancel(leavingWaitlist: Boolean) {
        actionable(CANCEL_ACTIONS) ?: return
        startWrite()
        viewModelScope.launch {
            when (val result = bookings.cancel(clubId, classId)) {
                is AppResult.Success -> {
                    reminders.cancelReminder(classId)
                    current?.let { show(it.afterCancel()) }
                    _state.update { it.copy(confirmation = null) }
                    notify(if (leavingWaitlist) Notice.LeftWaitlist else Notice.Cancelled)
                    refresh()
                }

                is AppResult.Failure -> {
                    onCancelFailed(result.error, leavingWaitlist)
                }
            }
        }
    }

    private suspend fun onCancelFailed(
        error: DomainError,
        leavingWaitlist: Boolean,
    ) {
        when (error) {
            DomainError.NotFound.Booking -> {
                // Already gone on the server (cancelled elsewhere): drop the stale reminder too.
                reminders.cancelReminder(classId)
                notify(Notice.NothingToCancel)
                refresh()
            }

            is DomainError.NotFound -> {
                notify(error.toNotice())
                refresh()
            }

            else -> {
                notify(error.toNotice(), retry = { cancel(leavingWaitlist) })
            }
        }
    }

    /** A silent refresh started before this write could land after it with older data: drop it. */
    private fun startWrite() {
        loadJob?.cancel()
        _state.update { it.copy(isSubmitting = true) }
    }

    private fun onBooked(
        result: BookingResult,
        tappedBook: Boolean,
    ) {
        val waitlisted = result as? BookingResult.Waitlisted
        _state.update { it.copy(confirmation = BookingConfirmation(result.bookingId, waitlisted?.position)) }
        val updated = result.session ?: current?.withUserStatus(waitlisted != null)
        updated?.let(::show)
        notify(
            if (waitlisted == null) {
                Notice.Booked
            } else {
                Notice.Waitlisted(waitlisted.position, filledUp = tappedBook)
            },
        )
        // A retried 409 (booking landed, response lost) has no class in it: read the real state.
        if (result.session == null) refresh()
    }

    private fun onBookFailed(error: DomainError) {
        when (error) {
            DomainError.AlreadyBooked, DomainError.AlreadyWaitlisted, DomainError.ClassInPast, is DomainError.NotFound,
            -> {
                notify(error.toNotice())
                refresh()
            }

            else -> {
                notify(error.toNotice(), retry = ::onBook)
            }
        }
    }

    private fun notify(
        notice: Notice,
        retry: (() -> Unit)? = null,
    ) {
        retryLast = retry.takeIf { notice.canRetry }
        _state.update { it.copy(isSubmitting = false) }
        _notices.trySend(notice)
    }

    /** Re-reads the class without a spinner after a write; replaces any older refresh. A failure keeps the screen. */
    private fun refresh() {
        loadJob?.cancel()
        load(showSpinner = false)
    }

    private fun load(showSpinner: Boolean) {
        if (loadJob?.isActive == true) return
        if (showSpinner) _state.update { it.copy(phase = ClassDetailsUiState.Phase.Loading, error = null) }
        loadJob =
            viewModelScope.launch {
                when (val result = timetable.timetable(clubId)) {
                    is AppResult.Success -> {
                        val found =
                            result.value.days
                                .flatMap { it.classes }
                                .firstOrNull { it.id == classId }
                        if (found == null) {
                            showNotFound()
                        } else {
                            show(found)
                        }
                    }

                    is AppResult.Failure -> {
                        onLoadFailed(result.error, showSpinner)
                    }
                }
            }
    }

    private fun onLoadFailed(
        error: DomainError,
        showSpinner: Boolean,
    ) {
        when {
            error is DomainError.NotFound -> {
                showNotFound()
            }

            showSpinner || current == null -> {
                _state.update { it.copy(phase = ClassDetailsUiState.Phase.Error, error = error.toDetailsError()) }
            }

            // A silent refresh failed: keep the content; the write it followed already reported its result.
            else -> {
                Unit
            }
        }
    }

    private fun showNotFound() {
        current = null
        _state.update { ClassDetailsUiState(phase = ClassDetailsUiState.Phase.NotFound) }
    }

    private fun show(session: ClassSession) {
        current = session
        val details = session.toUi(clock.now(), clubName())
        _state.update {
            it.copy(
                phase = ClassDetailsUiState.Phase.Content,
                details = details,
                error = null,
                // A confirmation only makes sense while the class still says so.
                confirmation =
                    it.confirmation.takeIf {
                        details.status == ClassDetailsStatus.Booked || details.status == ClassDetailsStatus.Waitlisted
                    },
            )
        }
    }

    private fun clubName(): String? {
        val home = (session.state.value as? SessionState.LoggedIn)?.user?.homeClub
        return home?.takeIf { it.id == clubId }?.name
    }

    private companion object {
        val BOOK_ACTIONS = setOf(PrimaryAction.Book, PrimaryAction.JoinWaitlist)
        val CANCEL_ACTIONS = setOf(PrimaryAction.CancelBooking, PrimaryAction.LeaveWaitlist)
    }
}

/** What the screen shows until the refetch lands, after a booking whose response carried no class. */
private fun ClassSession.withUserStatus(waitlisted: Boolean): ClassSession =
    if (waitlisted) {
        copy(userBookingStatus = UserBookingStatus.WAITLISTED)
    } else {
        copy(userBookingStatus = UserBookingStatus.BOOKED)
    }

/**
 * Optimistic: the user's place is freed until the refetch shows the server's numbers. With a waitlist the server
 * hands a freed spot to the next in line, so the class stays full.
 */
private fun ClassSession.afterCancel(): ClassSession =
    when (userBookingStatus) {
        UserBookingStatus.BOOKED -> {
            if (waitlistCount > 0) {
                copy(userBookingStatus = UserBookingStatus.NONE)
            } else {
                copy(
                    userBookingStatus = UserBookingStatus.NONE,
                    available = (available + 1).coerceAtMost(spots),
                    status = if (status == ClassStatus.FULL) ClassStatus.AVAILABLE else status,
                )
            }
        }

        UserBookingStatus.WAITLISTED -> {
            copy(userBookingStatus = UserBookingStatus.NONE, waitlistCount = (waitlistCount - 1).coerceAtLeast(0))
        }

        else -> {
            copy(userBookingStatus = UserBookingStatus.NONE)
        }
    }

internal fun DomainError.toDetailsError(): ClassDetailsError =
    when (this) {
        DomainError.Network -> ClassDetailsError.Network
        DomainError.Timeout -> ClassDetailsError.Timeout
        is DomainError.Server -> ClassDetailsError.Server
        is DomainError.RateLimited -> ClassDetailsError.RateLimited
        DomainError.SessionExpired -> ClassDetailsError.SessionExpired
        else -> ClassDetailsError.Unknown
    }

internal fun DomainError.toNotice(): Notice =
    when (this) {
        DomainError.AlreadyBooked -> Notice.AlreadyBooked
        DomainError.AlreadyWaitlisted -> Notice.AlreadyWaitlisted
        DomainError.ClassInPast -> Notice.ClassInPast
        DomainError.NotFound.Booking -> Notice.NothingToCancel
        is DomainError.NotFound -> Notice.ClassNotFound
        DomainError.SessionExpired -> Notice.SessionExpired
        else -> Notice.Failed(toDetailsError())
    }

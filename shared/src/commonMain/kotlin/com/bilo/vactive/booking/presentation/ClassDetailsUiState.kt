package com.bilo.vactive.booking.presentation

import androidx.compose.runtime.Immutable
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.timetable.domain.ClassType

/** Everything the class details screen renders. Built only by [ClassDetailsViewModel]. */
@Immutable
data class ClassDetailsUiState(
    val phase: Phase = Phase.Loading,
    val details: ClassDetailsUi? = null,
    /** A book / cancel request is in flight: the action button shows progress and ignores taps. */
    val isSubmitting: Boolean = false,
    /** Set right after a successful booking in this visit: carries the booking id / waitlist position. */
    val confirmation: BookingConfirmation? = null,
    /** The cancel / leave-waitlist confirmation dialog, when open. */
    val cancelPrompt: CancelPrompt? = null,
    /** A one-off message for the snackbar; the screen calls `onNoticeShown` once it is displayed. */
    val notice: Notice? = null,
    val error: ClassDetailsError? = null,
) {
    enum class Phase { Loading, Content, NotFound, Error }

    /** The single action the screen offers for the class's current state. */
    val primaryAction: PrimaryAction
        get() =
            when (details?.status) {
                ClassDetailsStatus.Available -> PrimaryAction.Book
                ClassDetailsStatus.Full -> PrimaryAction.JoinWaitlist
                ClassDetailsStatus.Booked -> PrimaryAction.CancelBooking
                ClassDetailsStatus.Waitlisted -> PrimaryAction.LeaveWaitlist
                ClassDetailsStatus.Past, ClassDetailsStatus.Cancelled, null -> PrimaryAction.None
            }
}

/** The class as the screen shows it. Times are venue-local as the API sent them. */
@Immutable
data class ClassDetailsUi(
    val id: String,
    val clubId: String,
    val title: String,
    val trainer: String,
    val type: ClassType,
    /** "Friday 15 May". */
    val date: String,
    /** "5:30 PM – 6:15 PM". */
    val timeRange: String,
    val spots: Int,
    val available: Int,
    val waitlistCount: Int,
    val status: ClassDetailsStatus,
    /** Starts within the 12-hour window: cancelling may forfeit the cost. */
    val startsSoon: Boolean,
    /** What the reminder actions need; only set while the user is booked on an upcoming class. */
    val reminder: ReminderRequest?,
)

/** Precedence: cancelled, past, booked, waitlisted, full, available. */
enum class ClassDetailsStatus { Available, Full, Booked, Waitlisted, Past, Cancelled }

enum class PrimaryAction { Book, JoinWaitlist, CancelBooking, LeaveWaitlist, None }

/** [bookingId] and [waitlistPosition] can be `null` when a retried POST came back `409` (the booking landed). */
@Immutable
data class BookingConfirmation(
    val bookingId: String?,
    val waitlistPosition: Int?,
)

@Immutable
data class CancelPrompt(
    val leavingWaitlist: Boolean,
    /** Inside 12 h of the start: warn that the cost may be forfeited (the API doesn't enforce it). */
    val withinWarningWindow: Boolean,
)

/** Snackbar messages. [canRetry] adds a "Try again" action that calls `onRetryNotice`. */
sealed interface Notice {
    val canRetry: Boolean get() = false

    data object Booked : Notice

    /** [filledUp]: the user tapped "Book" but the class filled in the meantime (`202` instead of `201`). */
    data class Waitlisted(
        val position: Int?,
        val filledUp: Boolean,
    ) : Notice

    data object Cancelled : Notice

    data object LeftWaitlist : Notice

    data object AlreadyBooked : Notice

    data object AlreadyWaitlisted : Notice

    data object ClassInPast : Notice

    data object ClassNotFound : Notice

    data object NothingToCancel : Notice

    data object SessionExpired : Notice

    data class Failed(
        val reason: ClassDetailsError,
    ) : Notice {
        override val canRetry: Boolean get() = reason.canRetry
    }
}

enum class ClassDetailsError(
    val canRetry: Boolean,
) {
    Network(true),
    Timeout(true),
    Server(true),
    RateLimited(true),
    SessionExpired(false),
    Unknown(true),
}

package com.bilo.vactive.android.e2e.robots

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.bilo.vactive.android.e2e.E2eRule

/** Class details, booking, waitlist and cancel (F3), plus the reminder block on the confirmation (F4). */
class ClassDetailsRobot(
    private val e2e: E2eRule,
) {
    private val rule get() = e2e.compose

    fun awaitLoaded() = apply { rule.waitFor(hasTestTag(CONTENT)) }

    /** "19 of 20 spots left" → 19. */
    fun spotsLeft(): Int =
        rule
            .nodes(hasText(SPOTS_LEFT_SUFFIX, substring = true))
            .flatMap { it.texts }
            .firstNotNullOfOrNull {
                SPOTS_LEFT
                    .find(it)
                    ?.groupValues
                    ?.get(1)
                    ?.toInt()
            }
            ?: throw AssertionError("No \"x of y spots left\" on the details screen")

    fun awaitSpotsLeft(expected: Int) =
        apply {
            rule.await("$expected spots left") { runCatching { spotsLeft() }.getOrNull() == expected }
        }

    fun tapBook() = tapPrimary(BOOK)

    fun tapJoinWaitlist() = tapPrimary(JOIN_WAITLIST)

    /** Waits for the confirmation card and returns the booking id it shows. */
    fun awaitConfirmation(): String {
        rule.waitFor(hasTestTag(CONFIRMATION))
        return rule
            .nodes(hasTestTag(CONFIRMATION))
            .flatMap { it.texts }
            .firstNotNullOfOrNull { BOOKING_ID.find(it)?.groupValues?.get(1) }
            ?: throw AssertionError("The confirmation card shows no booking id")
    }

    fun awaitBooked() = apply { rule.waitFor(hasText(BOOKED_BANNER)) }

    fun hasWarningBanner(): Boolean = rule.nodes(hasTestTag(WARNING_BANNER)).isNotEmpty()

    /** Waits for "You are on the waitlist" and returns the position line under it ("You are number 1 …"). */
    fun awaitWaitlisted(): String {
        rule.waitFor(hasText(WAITLISTED_BANNER, substring = true))
        return rule
            .nodes(hasText(WAITLISTED_BANNER, substring = true))
            .flatMap { it.texts }
            .firstOrNull { it != WAITLISTED_BANNER }
            .orEmpty()
    }

    /**
     * Taps "Cancel Booking" / "Leave Waitlist" and confirms. Returns `true` when the 12-hour forfeit warning
     * dialog was the one shown (the class starts within 12 hours).
     */
    fun cancelAndConfirm(expectedButtonLabel: String = CANCEL_BOOKING): Boolean {
        rule
            .onNodeWithTag(CANCEL)
            .assertTextContains(expectedButtonLabel, substring = true)
            .tap()
        rule.await("the cancel dialog") {
            rule.nodes(hasTestTag(DIALOG)).isNotEmpty() || rule.nodes(hasTestTag(WARNING_DIALOG)).isNotEmpty()
        }
        val warned = rule.nodes(hasTestTag(WARNING_DIALOG)).isNotEmpty()
        rule.onNodeWithTag(CONFIRM).performClick()
        rule.waitFor(hasTestTag(PRIMARY))
        return warned
    }

    fun leaveWaitlistAndConfirm(): Boolean = cancelAndConfirm(LEAVE_WAITLIST)

    fun assertPrimaryAction(label: String) = apply { rule.waitFor(hasTestTag(PRIMARY) and hasText(label)) }

    fun back() = apply { rule.onNodeWithTag(BACK).performClick() }

    // Reminder (F4): the block sits under the confirmation card while the user is booked on an upcoming class.

    fun openReminderPicker() =
        apply {
            rule.waitFor(hasText(SET_REMINDER)).tap()
            rule.waitFor(hasText(REMIND_ME))
        }

    fun chooseLeadTime(label: String) = apply { rule.waitFor(hasText(label)).tap() }

    /** Confirms and returns the "Reminder set · …" line. */
    fun confirmReminder(): String {
        rule.waitFor(hasText(CONFIRM_REMINDER)).tap()
        rule.waitFor(hasText(REMINDER_SET, substring = true))
        return rule
            .onAllNodes(hasText(REMINDER_SET, substring = true))
            .onFirst()
            .fetchSemanticsNode()
            .texts
            .first()
    }

    private fun tapPrimary(label: String) =
        apply {
            rule
                .waitFor(hasTestTag(PRIMARY))
                .assertTextContains(label, substring = true)
                .tap()
        }

    /**
     * Scrolls the control into view and taps it, after clearing any snackbar. Booking shows "You're booked in!"
     * just as the reminder picker opens; when the 12-hour warning banner pushes the picker down, "Confirm reminder"
     * lands under that snackbar and a plain click hits the snackbar instead.
     */
    private fun SemanticsNodeInteraction.tap() {
        rule.dismissSnackbars()
        performScrollTo()
        performClick()
    }

    companion object {
        const val BOOK = "Book Class"
        const val JOIN_WAITLIST = "Join Waitlist"
        const val CANCEL_BOOKING = "Cancel Booking"
        const val LEAVE_WAITLIST = "Leave Waitlist"
        const val LEAD_15_MINUTES = "15 minutes before"
        const val LEAD_1_HOUR = "1 hour before"
        private const val CONTENT = "class_details_content"
        private const val PRIMARY = "book_button"
        private const val CANCEL = "cancel_button"
        private const val CONFIRMATION = "confirmation_card"
        private const val WARNING_BANNER = "warning_banner"
        private const val DIALOG = "cancel_dialog"
        private const val WARNING_DIALOG = "cancel_warning_dialog"
        private const val CONFIRM = "cancel_confirm"
        private const val BACK = "back"
        private const val BOOKED_BANNER = "You are booked for this class"
        private const val WAITLISTED_BANNER = "You are on the waitlist"
        private const val SET_REMINDER = "Set Reminder"
        private const val REMIND_ME = "Remind me"
        private const val CONFIRM_REMINDER = "Confirm reminder"
        private const val REMINDER_SET = "Reminder set ·"
        private const val SPOTS_LEFT_SUFFIX = "spots left"
        private val SPOTS_LEFT = Regex("""(\d+) of \d+ spots left""")
        private val BOOKING_ID = Regex("""Booking ID: (\S+)""")
    }
}

package com.bilo.vactive.screenshots

import com.bilo.vactive.booking.presentation.BookingConfirmation
import com.bilo.vactive.booking.presentation.CancelPrompt
import com.bilo.vactive.booking.presentation.ClassDetailsActions
import com.bilo.vactive.booking.presentation.ClassDetailsScreen
import com.bilo.vactive.booking.presentation.ClassDetailsUiState
import com.bilo.vactive.reminder.presentation.ReminderActions
import com.bilo.vactive.testing.ClassDetailsFixtures
import com.bilo.vactive.testing.ReminderUiStates
import org.junit.Test

/** The class details screen in every state, at the fixed clock (Fri 15 May 2026, 07:00 in Cape Town). */
class ClassDetailsScreenshotTest : ScreenshotTest() {
    private fun render(state: ClassDetailsUiState) {
        setContent {
            ClassDetailsScreen(
                state = state,
                actions = ClassDetailsActions(),
                reminderContent = {
                    ReminderActions(
                        state = ReminderUiStates.idle,
                        onSetReminder = {},
                        onLeadTimeSelected = {},
                        onConfirmReminder = {},
                        onRemoveReminder = {},
                        onAddToCalendar = {},
                        onAllowNotifications = {},
                        onOpenSettings = {},
                    )
                },
            )
        }
    }

    private fun shoot(state: ClassDetailsUiState) {
        render(state)
        capture()
    }

    @Test
    fun available() = shoot(ClassDetailsFixtures.content(ClassDetailsFixtures.later))

    @Test
    fun full() = shoot(ClassDetailsFixtures.content(ClassDetailsFixtures.laterFull))

    @Test
    fun bookedConfirmation() =
        shoot(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.laterBooked,
                confirmation = BookingConfirmation("c8771da0-6f1e-4b8a", null),
            ),
        )

    @Test
    fun bookedStartsWithin12Hours() = shoot(ClassDetailsFixtures.content(ClassDetailsFixtures.soonBooked))

    @Test
    fun waitlisted() =
        shoot(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.laterWaitlisted,
                confirmation = BookingConfirmation("0472bb43", 4),
            ),
        )

    @Test
    fun waitlistedPositionUnknown() = shoot(ClassDetailsFixtures.content(ClassDetailsFixtures.laterWaitlisted))

    @Test
    fun past() = shoot(ClassDetailsFixtures.content(ClassDetailsFixtures.past))

    @Test
    fun cancelled() = shoot(ClassDetailsFixtures.content(ClassDetailsFixtures.laterCancelled))

    @Test
    fun submitting() = shoot(ClassDetailsFixtures.content(ClassDetailsFixtures.later).copy(isSubmitting = true))

    @Test
    fun cancelWarningDialog() {
        composeRule.mainClock.autoAdvance = false
        render(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.soonBooked,
                cancelPrompt = CancelPrompt(leavingWaitlist = false, withinWarningWindow = true),
            ),
        )
        // A fixed clock, so the dialog's enter transition is always fully settled.
        composeRule.mainClock.advanceTimeBy(DIALOG_SETTLE_MILLIS)
        captureScreen()
    }

    @Test
    fun cancelDialog() {
        composeRule.mainClock.autoAdvance = false
        render(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.laterBooked,
                cancelPrompt = CancelPrompt(leavingWaitlist = false, withinWarningWindow = false),
            ),
        )
        // A fixed clock, so the dialog's enter transition is always fully settled.
        composeRule.mainClock.advanceTimeBy(DIALOG_SETTLE_MILLIS)
        captureScreen()
    }

    @Test
    fun loading() = shoot(ClassDetailsFixtures.loading)

    @Test
    fun error() = shoot(ClassDetailsFixtures.error)

    @Test
    fun notFound() = shoot(ClassDetailsFixtures.notFound)
}

private const val DIALOG_SETTLE_MILLIS = 2_000L

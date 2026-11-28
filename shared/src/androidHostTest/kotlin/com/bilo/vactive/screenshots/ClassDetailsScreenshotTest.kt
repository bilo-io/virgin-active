package com.bilo.vactive.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.bilo.vactive.booking.presentation.BookingConfirmation
import com.bilo.vactive.booking.presentation.CancelPrompt
import com.bilo.vactive.booking.presentation.ClassDetailsActions
import com.bilo.vactive.booking.presentation.ClassDetailsScreen
import com.bilo.vactive.booking.presentation.ClassDetailsUiState
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.reminder.presentation.ReminderActions
import com.bilo.vactive.testing.ClassDetailsFixtures
import com.bilo.vactive.testing.ReminderUiStates
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The class details screen in every state, at the fixed clock (Fri 15 May 2026, 07:00 in Cape Town). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ClassDetailsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(state: ClassDetailsUiState) {
        composeRule.setContent {
            VActiveTheme {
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
    }

    private fun capture(state: ClassDetailsUiState) {
        render(state)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun available() = capture(ClassDetailsFixtures.content(ClassDetailsFixtures.later))

    @Test
    fun full() = capture(ClassDetailsFixtures.content(ClassDetailsFixtures.laterFull))

    @Test
    fun bookedConfirmation() =
        capture(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.laterBooked,
                confirmation = BookingConfirmation("c8771da0-6f1e-4b8a", null),
            ),
        )

    @Test
    fun bookedStartsWithin12Hours() = capture(ClassDetailsFixtures.content(ClassDetailsFixtures.soonBooked))

    @Test
    fun waitlisted() =
        capture(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.laterWaitlisted,
                confirmation = BookingConfirmation("0472bb43", 4),
            ),
        )

    @Test
    fun waitlistedPositionUnknown() = capture(ClassDetailsFixtures.content(ClassDetailsFixtures.laterWaitlisted))

    @Test
    fun past() = capture(ClassDetailsFixtures.content(ClassDetailsFixtures.past))

    @Test
    fun cancelled() = capture(ClassDetailsFixtures.content(ClassDetailsFixtures.laterCancelled))

    @Test
    fun submitting() = capture(ClassDetailsFixtures.content(ClassDetailsFixtures.later).copy(isSubmitting = true))

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun cancelWarningDialog() {
        render(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.soonBooked,
                cancelPrompt = CancelPrompt(leavingWaitlist = false, withinWarningWindow = true),
            ),
        )
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun cancelDialog() {
        render(
            ClassDetailsFixtures.content(
                ClassDetailsFixtures.laterBooked,
                cancelPrompt = CancelPrompt(leavingWaitlist = false, withinWarningWindow = false),
            ),
        )
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    @Test
    fun loading() = capture(ClassDetailsFixtures.loading)

    @Test
    fun error() = capture(ClassDetailsFixtures.error)

    @Test
    fun notFound() = capture(ClassDetailsFixtures.notFound)
}

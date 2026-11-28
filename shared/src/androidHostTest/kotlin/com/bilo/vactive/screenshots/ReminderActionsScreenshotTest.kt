package com.bilo.vactive.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.reminder.presentation.ReminderActions
import com.bilo.vactive.reminder.presentation.ReminderUiState
import com.bilo.vactive.testing.ReminderUiStates
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `ReminderActions` in every state, as it sits on the booking confirmation screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ReminderActionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(state: ReminderUiState) {
        composeRule.setContent {
            VActiveTheme {
                Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) {
                    ReminderActions(
                        state = state,
                        onSetReminder = {},
                        onLeadTimeSelected = {},
                        onConfirmReminder = {},
                        onRemoveReminder = {},
                        onAddToCalendar = {},
                        onAllowNotifications = {},
                        onOpenSettings = {},
                    )
                }
            }
        }
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun idle() = capture(ReminderUiStates.idle)

    @Test
    fun leadTimePickerOpen() = capture(ReminderUiStates.pickerOpen)

    @Test
    fun leadTimePickerWithPastOption() = capture(ReminderUiStates.pickerWithPastOption)

    @Test
    fun reminderSet() = capture(ReminderUiStates.reminderSet)

    @Test
    fun notificationRationale() = capture(ReminderUiStates.rationale)

    @Test
    fun permissionDenied() = capture(ReminderUiStates.permissionDenied)

    @Test
    fun calendarOpened() = capture(ReminderUiStates.calendarOpened)

    @Test
    fun error() = capture(ReminderUiStates.error)
}

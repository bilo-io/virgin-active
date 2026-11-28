package com.bilo.vactive.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bilo.vactive.reminder.presentation.ReminderActions
import com.bilo.vactive.reminder.presentation.ReminderUiState
import com.bilo.vactive.testing.ReminderUiStates
import org.junit.Test

/** `ReminderActions` in every state, as it sits on the booking confirmation screen. */
class ReminderActionsScreenshotTest : ScreenshotTest() {
    private fun capture(state: ReminderUiState) {
        setContent {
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
        capture()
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

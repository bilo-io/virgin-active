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
    private fun shoot(state: ReminderUiState) {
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
    fun idle() = shoot(ReminderUiStates.idle)

    @Test
    fun leadTimePickerOpen() = shoot(ReminderUiStates.pickerOpen)

    @Test
    fun leadTimePickerWithPastOption() = shoot(ReminderUiStates.pickerWithPastOption)

    @Test
    fun reminderSet() = shoot(ReminderUiStates.reminderSet)

    @Test
    fun notificationRationale() = shoot(ReminderUiStates.rationale)

    @Test
    fun permissionDenied() = shoot(ReminderUiStates.permissionDenied)

    @Test
    fun calendarOpened() = shoot(ReminderUiStates.calendarOpened)

    @Test
    fun error() = shoot(ReminderUiStates.error)
}

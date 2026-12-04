package com.bilo.vactive.reminder.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.reminder.domain.LeadTime
import kotlinx.datetime.LocalDateTime

private val previewOptions = LeadTime.entries.map { LeadTimeOption(it, enabled = true) }

@Preview
@Composable
private fun ReminderActionsIdlePreview() = PreviewHost(ReminderUiState(leadTimeOptions = previewOptions))

@Preview
@Composable
private fun ReminderActionsPickerPreview() =
    PreviewHost(ReminderUiState(leadTimeOptions = previewOptions, pickerOpen = true))

@Preview
@Composable
private fun ReminderActionsSetPreview() =
    PreviewHost(ReminderUiState(leadTimeOptions = previewOptions, reminderTime = LocalDateTime(2026, 5, 16, 7, 0)))

@Preview
@Composable
private fun ReminderActionsDeniedPreview() =
    PreviewHost(ReminderUiState(leadTimeOptions = previewOptions, permissionPrompt = PermissionPrompt.Denied))

@Composable
private fun PreviewHost(state: ReminderUiState) {
    VActiveTheme {
        ReminderActions(
            state = state,
            onSetReminder = {},
            onLeadTimeSelected = {},
            onConfirmReminder = {},
            onRemoveReminder = {},
            onAddToCalendar = {},
            onAllowNotifications = {},
            onOpenSettings = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

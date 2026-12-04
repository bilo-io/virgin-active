package com.bilo.vactive.reminder.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.reminder.domain.LeadTime
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.reminder_add_to_calendar
import com.bilo.vactive.resources.reminder_allow
import com.bilo.vactive.resources.reminder_calendar_added
import com.bilo.vactive.resources.reminder_calendar_denied
import com.bilo.vactive.resources.reminder_calendar_opened
import com.bilo.vactive.resources.reminder_confirm
import com.bilo.vactive.resources.reminder_denied
import com.bilo.vactive.resources.reminder_error_calendar
import com.bilo.vactive.resources.reminder_error_past
import com.bilo.vactive.resources.reminder_error_schedule
import com.bilo.vactive.resources.reminder_is_set
import com.bilo.vactive.resources.reminder_lead_15m
import com.bilo.vactive.resources.reminder_lead_1d
import com.bilo.vactive.resources.reminder_lead_1h
import com.bilo.vactive.resources.reminder_open_settings
import com.bilo.vactive.resources.reminder_picker_title
import com.bilo.vactive.resources.reminder_rationale
import com.bilo.vactive.resources.reminder_remove
import com.bilo.vactive.resources.reminder_set
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Stateful entry point for the booking confirmation screen: "Set Reminder" and "Add to Calendar" for
 * [request]. Drop it under the booking confirmation card.
 */
@Composable
fun ReminderRoute(
    request: ReminderRequest,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<ReminderViewModel>(key = request.classId, parameters = { parametersOf(request) })
    val state by viewModel.state.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }
    ReminderActions(
        state = state,
        onSetReminder = viewModel::onSetReminderClick,
        onLeadTimeSelected = viewModel::onLeadTimeSelected,
        onConfirmReminder = viewModel::onConfirmReminder,
        onRemoveReminder = viewModel::onRemoveReminder,
        onAddToCalendar = viewModel::onAddToCalendar,
        onAllowNotifications = viewModel::onAllowNotifications,
        onOpenSettings = viewModel::onOpenSettings,
        modifier = modifier,
    )
}

/** Stateless: renders [state] and reports taps. */
@Composable
@Suppress("LongParameterList")
fun ReminderActions(
    state: ReminderUiState,
    onSetReminder: () -> Unit,
    onLeadTimeSelected: (LeadTime) -> Unit,
    onConfirmReminder: () -> Unit,
    onRemoveReminder: () -> Unit,
    onAddToCalendar: () -> Unit,
    onAllowNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.reminderTime != null) {
            ReminderSetRow(
                label = VActiveTheme.dateFormat.shortDateTime(state.reminderTime, separator = ", "),
                onRemove = onRemoveReminder,
            )
        } else {
            Button(
                onClick = onSetReminder,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
            ) { Text(stringResource(Res.string.reminder_set)) }
            if (state.pickerOpen) {
                LeadTimePicker(state = state, onSelected = onLeadTimeSelected, onConfirm = onConfirmReminder)
            }
        }
        PermissionMessage(state.permissionPrompt, onAllowNotifications, onOpenSettings)
        OutlinedButton(
            onClick = onAddToCalendar,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
        ) { Text(stringResource(Res.string.reminder_add_to_calendar)) }
        CalendarMessage(state.calendarFeedback, onOpenSettings)
        state.error?.let { Message(stringResource(it.messageRes()), error = true) }
    }
}

@Composable
private fun ReminderSetRow(
    label: String,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(Res.string.reminder_is_set, label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRemove) { Text(stringResource(Res.string.reminder_remove)) }
    }
}

@Composable
private fun LeadTimePicker(
    state: ReminderUiState,
    onSelected: (LeadTime) -> Unit,
    onConfirm: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(Res.string.reminder_picker_title),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 4.dp),
        )
        state.leadTimeOptions.forEach { option ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = option.leadTime == state.selectedLeadTime,
                            enabled = option.enabled,
                            role = Role.RadioButton,
                            onClick = { onSelected(option.leadTime) },
                        ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = option.leadTime == state.selectedLeadTime,
                    onClick = null,
                    enabled = option.enabled,
                    modifier = Modifier.padding(12.dp),
                )
                Text(
                    text = stringResource(option.leadTime.labelRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        if (option.enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }
        Button(
            onClick = onConfirm,
            enabled = !state.busy && state.leadTimeOptions.any { it.enabled && it.leadTime == state.selectedLeadTime },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
        ) { Text(stringResource(Res.string.reminder_confirm)) }
    }
}

@Composable
private fun PermissionMessage(
    prompt: PermissionPrompt,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    when (prompt) {
        PermissionPrompt.None -> {
            // Nothing to show.
        }

        PermissionPrompt.Rationale -> {
            MessageWithAction(stringResource(Res.string.reminder_rationale), Res.string.reminder_allow, onAllow)
        }

        PermissionPrompt.Denied -> {
            MessageWithAction(
                stringResource(Res.string.reminder_denied),
                Res.string.reminder_open_settings,
                onOpenSettings,
            )
        }
    }
}

@Composable
private fun CalendarMessage(
    feedback: CalendarFeedback,
    onOpenSettings: () -> Unit,
) {
    when (feedback) {
        CalendarFeedback.None -> {
            // Nothing to show.
        }

        CalendarFeedback.Opened -> {
            Message(stringResource(Res.string.reminder_calendar_opened))
        }

        CalendarFeedback.Added -> {
            Message(stringResource(Res.string.reminder_calendar_added))
        }

        CalendarFeedback.PermissionDenied -> {
            MessageWithAction(
                stringResource(Res.string.reminder_calendar_denied),
                Res.string.reminder_open_settings,
                onOpenSettings,
            )
        }
    }
}

@Composable
private fun MessageWithAction(
    text: String,
    actionLabel: StringResource,
    onAction: () -> Unit,
) {
    Column {
        Message(text)
        TextButton(onClick = onAction) { Text(stringResource(actionLabel)) }
    }
}

@Composable
private fun Message(
    text: String,
    error: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun LeadTime.labelRes(): StringResource =
    when (this) {
        LeadTime.Minutes15 -> Res.string.reminder_lead_15m
        LeadTime.Hour1 -> Res.string.reminder_lead_1h
        LeadTime.Day1 -> Res.string.reminder_lead_1d
    }

private fun ReminderError.messageRes(): StringResource =
    when (this) {
        ReminderError.LeadTimeInPast -> Res.string.reminder_error_past
        ReminderError.ScheduleFailed -> Res.string.reminder_error_schedule
        ReminderError.CalendarFailed -> Res.string.reminder_error_calendar
    }

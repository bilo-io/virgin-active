package com.bilo.vactive.reminder.presentation

import androidx.compose.runtime.Immutable
import com.bilo.vactive.reminder.domain.LeadTime
import kotlinx.datetime.LocalDateTime

/** A lead-time choice; [enabled] is false when `startsAt - lead` is already past. */
@Immutable
data class LeadTimeOption(
    val leadTime: LeadTime,
    val enabled: Boolean,
)

enum class PermissionPrompt {
    None,

    /** Explain why, then let the user retry. */
    Rationale,

    /** Blocked: offer "Open settings". */
    Denied,
}

enum class CalendarFeedback {
    None,
    Opened,
    Added,
    PermissionDenied,
}

enum class ReminderError {
    LeadTimeInPast,
    ScheduleFailed,
    CalendarFailed,
}

@Immutable
data class ReminderUiState(
    /** When the reminder fires, in the venue's own time; null when no reminder is set. */
    val reminderTime: LocalDateTime? = null,
    val leadTimeOptions: List<LeadTimeOption> = emptyList(),
    val selectedLeadTime: LeadTime = LeadTime.Default,
    val pickerOpen: Boolean = false,
    val busy: Boolean = false,
    val permissionPrompt: PermissionPrompt = PermissionPrompt.None,
    val calendarFeedback: CalendarFeedback = CalendarFeedback.None,
    val error: ReminderError? = null,
) {
    val isReminderSet: Boolean get() = reminderTime != null
}

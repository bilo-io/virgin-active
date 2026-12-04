package com.bilo.vactive.reminder.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.LeadTime
import com.bilo.vactive.reminder.domain.NotificationPermissions
import com.bilo.vactive.reminder.domain.PermissionStatus
import com.bilo.vactive.reminder.domain.ReminderRepository
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.domain.ScheduleResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Suppress("TooManyFunctions") // one function per UI event
class ReminderViewModel(
    private val request: ReminderRequest,
    private val repository: ReminderRepository,
    private val permissions: NotificationPermissions,
) : ViewModel() {
    private val _state = MutableStateFlow(ReminderUiState(leadTimeOptions = options()))
    val state: StateFlow<ReminderUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeReminder(request.classId).collect { reminder ->
                _state.update {
                    it.copy(
                        reminderTime = reminder?.let { venueLocalTime(it.remindAt, it.timeZoneId) },
                        pickerOpen = if (reminder != null) false else it.pickerOpen,
                    )
                }
            }
        }
    }

    fun onSetReminderClick() = _state.update { it.copy(pickerOpen = !it.pickerOpen, error = null) }

    fun onLeadTimeSelected(leadTime: LeadTime) = _state.update { it.copy(selectedLeadTime = leadTime, error = null) }

    /** Confirms the picker: schedules, asking for notification permission first when needed. */
    fun onConfirmReminder() {
        viewModelScope.launch { schedule(allowPrompt = true) }
    }

    /** "Allow" on the rationale: shows the system prompt, then schedules if granted. */
    fun onAllowNotifications() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            handlePermission(permissions.request())
        }
    }

    fun onRemoveReminder() {
        viewModelScope.launch {
            repository.cancelReminder(request.classId)
            _state.update { it.copy(error = null) }
        }
    }

    fun onOpenSettings() = permissions.openSettings()

    /** Back on screen, maybe from Settings: a permission granted there clears the "turned off" message. */
    fun onScreenResumed() {
        if (state.value.permissionPrompt == PermissionPrompt.None) return
        viewModelScope.launch {
            if (permissions.status() == PermissionStatus.Granted) {
                _state.update { it.copy(permissionPrompt = PermissionPrompt.None) }
            }
        }
    }

    fun onAddToCalendar() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, calendarFeedback = CalendarFeedback.None) }
            val outcome = repository.addToCalendar(request)
            _state.update {
                when (outcome) {
                    CalendarOutcome.Opened -> {
                        it.copy(busy = false, calendarFeedback = CalendarFeedback.Opened)
                    }

                    CalendarOutcome.Added -> {
                        it.copy(busy = false, calendarFeedback = CalendarFeedback.Added)
                    }

                    CalendarOutcome.PermissionDenied -> {
                        it.copy(busy = false, calendarFeedback = CalendarFeedback.PermissionDenied)
                    }

                    CalendarOutcome.Failed -> {
                        it.copy(busy = false, error = ReminderError.CalendarFailed)
                    }
                }
            }
        }
    }

    private suspend fun schedule(allowPrompt: Boolean) {
        _state.update { it.copy(busy = true, error = null, permissionPrompt = PermissionPrompt.None) }
        val result = repository.scheduleReminder(request, state.value.selectedLeadTime)
        when (result) {
            is ScheduleResult.Scheduled -> {
                _state.update { it.copy(busy = false, pickerOpen = false) }
            }

            is ScheduleResult.LeadTimeInPast -> {
                _state.update {
                    it.copy(
                        busy = false,
                        error = ReminderError.LeadTimeInPast,
                        leadTimeOptions = options(),
                        selectedLeadTime = result.nextValid ?: it.selectedLeadTime,
                    )
                }
            }

            ScheduleResult.Failed -> {
                _state.update { it.copy(busy = false, error = ReminderError.ScheduleFailed) }
            }

            is ScheduleResult.PermissionRequired -> {
                if (allowPrompt && result.status == PermissionStatus.NotDetermined) {
                    handlePermission(permissions.request())
                } else {
                    showPrompt(result.status)
                }
            }
        }
    }

    private suspend fun handlePermission(status: PermissionStatus) {
        if (status == PermissionStatus.Granted) schedule(allowPrompt = false) else showPrompt(status)
    }

    private fun showPrompt(status: PermissionStatus) =
        _state.update {
            it.copy(
                busy = false,
                permissionPrompt =
                    if (status ==
                        PermissionStatus.NeedsRationale
                    ) {
                        PermissionPrompt.Rationale
                    } else {
                        PermissionPrompt.Denied
                    },
            )
        }

    private fun options(): List<LeadTimeOption> {
        val available = repository.availableLeadTimes(request).toSet()
        return LeadTime.entries.map { LeadTimeOption(it, it in available) }
    }
}

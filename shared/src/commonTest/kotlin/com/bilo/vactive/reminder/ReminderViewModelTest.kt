package com.bilo.vactive.reminder

import com.bilo.vactive.reminder.data.SettingsReminderRepository
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.LeadTime
import com.bilo.vactive.reminder.domain.PermissionStatus
import com.bilo.vactive.reminder.presentation.CalendarFeedback
import com.bilo.vactive.reminder.presentation.PermissionPrompt
import com.bilo.vactive.reminder.presentation.ReminderError
import com.bilo.vactive.reminder.presentation.ReminderViewModel
import com.bilo.vactive.testing.FakeCalendarGateway
import com.bilo.vactive.testing.FakeNotificationPermissions
import com.bilo.vactive.testing.FakeReminderScheduler
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.ReminderFixtures
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderViewModelTest {
    private val clock = FixedClock()
    private val scheduler = FakeReminderScheduler()
    private val calendar = FakeCalendarGateway()
    private val permissions = FakeNotificationPermissions()
    private val request = ReminderFixtures.capeTown

    private fun viewModel(): ReminderViewModel {
        val repository = SettingsReminderRepository(scheduler, calendar, permissions, MapSettings(), clock)
        return ReminderViewModel(request, repository, permissions)
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun startsIdleWithAllLeadTimesEnabled() =
        runTest {
            val state = viewModel().state.value
            assertNull(state.reminderTime)
            assertFalse(state.pickerOpen)
            assertEquals(LeadTime.Default, state.selectedLeadTime)
            assertTrue(state.leadTimeOptions.all { it.enabled })
        }

    @Test
    fun setReminderOpensThePickerAndConfirmShowsVenueLocalTime() =
        runTest {
            val vm = viewModel()
            vm.onSetReminderClick()
            assertTrue(vm.state.value.pickerOpen)
            vm.onConfirmReminder()
            // 1 h before 08:00 in Cape Town, not 05:00Z.
            assertEquals(LocalDateTime(2026, 5, 16, 7, 0), vm.state.value.reminderTime)
            assertFalse(vm.state.value.pickerOpen)
            assertEquals(1, scheduler.pending.size)
        }

    @Test
    fun removeClearsTheReminder() =
        runTest {
            val vm = viewModel()
            vm.onConfirmReminder()
            vm.onRemoveReminder()
            assertNull(vm.state.value.reminderTime)
            assertTrue(scheduler.pending.isEmpty())
        }

    @Test
    fun firstTimeAsksForPermissionThenSchedules() =
        runTest {
            permissions.current = PermissionStatus.NotDetermined
            val vm = viewModel()
            vm.onConfirmReminder()
            assertEquals(1, permissions.requestCount)
            assertTrue(vm.state.value.isReminderSet)
        }

    @Test
    fun deniedAtThePromptShowsTheDeniedMessageAndSchedulesNothing() =
        runTest {
            permissions.current = PermissionStatus.NotDetermined
            permissions.onRequest = PermissionStatus.Denied
            val vm = viewModel()
            vm.onConfirmReminder()
            assertEquals(PermissionPrompt.Denied, vm.state.value.permissionPrompt)
            assertFalse(vm.state.value.isReminderSet)
            vm.onOpenSettings()
            assertEquals(1, permissions.settingsOpened)
        }

    @Test
    fun rationaleThenAllowSchedules() =
        runTest {
            permissions.current = PermissionStatus.NeedsRationale
            val vm = viewModel()
            vm.onConfirmReminder()
            assertEquals(PermissionPrompt.Rationale, vm.state.value.permissionPrompt)
            assertEquals(0, permissions.requestCount)
            vm.onAllowNotifications()
            assertEquals(PermissionPrompt.None, vm.state.value.permissionPrompt)
            assertTrue(vm.state.value.isReminderSet)
        }

    @Test
    fun alreadyDeniedShowsTheDeniedMessageWithoutPrompting() =
        runTest {
            permissions.current = PermissionStatus.Denied
            val vm = viewModel()
            vm.onConfirmReminder()
            assertEquals(PermissionPrompt.Denied, vm.state.value.permissionPrompt)
            assertEquals(0, permissions.requestCount)
        }

    @Test
    fun turningNotificationsOnInSettingsClearsTheMessageOnReturn() =
        runTest {
            permissions.current = PermissionStatus.Denied
            val vm = viewModel()
            vm.onConfirmReminder()
            vm.onScreenResumed()
            assertEquals(PermissionPrompt.Denied, vm.state.value.permissionPrompt, "still off: keep the message")
            permissions.current = PermissionStatus.Granted
            vm.onScreenResumed()
            assertEquals(PermissionPrompt.None, vm.state.value.permissionPrompt)
            assertNull(vm.state.value.reminderTime, "returning only clears the message; Confirm still schedules")
        }

    @Test
    fun pastLeadTimeIsReportedAndFallsBackToAValidOne() =
        runTest {
            // 90 minutes before class: the 1 day option is gone.
            clock.now = request.startsAt - kotlin.time.Duration.parse("90m")
            val vm = viewModel()
            assertFalse(
                vm.state.value.leadTimeOptions
                    .first { it.leadTime == LeadTime.Day1 }
                    .enabled,
            )
            vm.onLeadTimeSelected(LeadTime.Day1)
            vm.onConfirmReminder()
            assertEquals(ReminderError.LeadTimeInPast, vm.state.value.error)
            assertEquals(LeadTime.Hour1, vm.state.value.selectedLeadTime)
            vm.onConfirmReminder()
            assertTrue(vm.state.value.isReminderSet)
        }

    @Test
    fun schedulerFailureShowsAnError() =
        runTest {
            scheduler.failWith = IllegalStateException("boom")
            val vm = viewModel()
            vm.onConfirmReminder()
            assertEquals(ReminderError.ScheduleFailed, vm.state.value.error)
            assertFalse(vm.state.value.busy)
        }

    @Test
    fun calendarOutcomesMapToFeedback() =
        runTest {
            val vm = viewModel()
            val expected =
                mapOf(
                    CalendarOutcome.Opened to CalendarFeedback.Opened,
                    CalendarOutcome.Added to CalendarFeedback.Added,
                    CalendarOutcome.PermissionDenied to CalendarFeedback.PermissionDenied,
                )
            expected.forEach { (outcome, feedback) ->
                calendar.outcome = outcome
                vm.onAddToCalendar()
                assertEquals(feedback, vm.state.value.calendarFeedback)
            }
            calendar.outcome = CalendarOutcome.Failed
            vm.onAddToCalendar()
            assertEquals(ReminderError.CalendarFailed, vm.state.value.error)
            assertEquals(CalendarFeedback.None, vm.state.value.calendarFeedback)
        }
}

package com.bilo.vactive.reminder

import app.cash.turbine.test
import com.bilo.vactive.reminder.data.SettingsReminderRepository
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.LeadTime
import com.bilo.vactive.reminder.domain.PermissionStatus
import com.bilo.vactive.reminder.domain.ReminderRepository
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.reminder.domain.ScheduleResult
import com.bilo.vactive.reminder.presentation.venueLocalTime
import com.bilo.vactive.testing.FakeCalendarGateway
import com.bilo.vactive.testing.FakeNotificationPermissions
import com.bilo.vactive.testing.FakeReminderScheduler
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.ReminderFixtures
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SettingsReminderRepositoryTest {
    private val clock = FixedClock()
    private val scheduler = FakeReminderScheduler()
    private val calendar = FakeCalendarGateway()
    private val permissions = FakeNotificationPermissions()
    private val settings = MapSettings()
    private val repository = newRepository()

    private fun newRepository() = SettingsReminderRepository(scheduler, calendar, permissions, settings, clock)

    private val capeTown = ReminderFixtures.capeTown
    private val london = ReminderFixtures.london

    private fun scheduled(result: ScheduleResult) = assertIs<ScheduleResult.Scheduled>(result).reminder

    @Test
    fun reminderTimeIsStartMinusLeadTime() =
        runTest {
            LeadTime.entries.forEach { lead ->
                val reminder = scheduled(repository.scheduleReminder(capeTown, lead))
                assertEquals(capeTown.startsAt - lead.duration, reminder.remindAt)
                assertEquals(reminder.remindAt, scheduler.pending.getValue(capeTown.classId).fireAt)
            }
        }

    @Test
    fun defaultLeadTimeIsOneHour() =
        runTest {
            assertEquals(LeadTime.Hour1, scheduled(repository.scheduleReminder(capeTown)).leadTime)
        }

    @Test
    fun reminderDueExactlyNowIsRejected() =
        runTest {
            clock.now = capeTown.startsAt - LeadTime.Hour1.duration
            val result = repository.scheduleReminder(capeTown, LeadTime.Hour1)
            assertIs<ScheduleResult.LeadTimeInPast>(result)
            assertTrue(scheduler.pending.isEmpty())
        }

    @Test
    fun reminderOneMillisecondAheadIsAccepted() =
        runTest {
            clock.now = capeTown.startsAt - LeadTime.Hour1.duration - 1.milliseconds
            assertIs<ScheduleResult.Scheduled>(repository.scheduleReminder(capeTown, LeadTime.Hour1))
        }

    @Test
    fun pastLeadTimeSuggestsTheLongestOneThatIsStillAhead() =
        runTest {
            clock.now = london.startsAt - 90.minutes
            val result = assertIs<ScheduleResult.LeadTimeInPast>(repository.scheduleReminder(london, LeadTime.Day1))
            assertEquals(LeadTime.Hour1, result.nextValid)
            assertEquals(listOf(LeadTime.Minutes15, LeadTime.Hour1), repository.availableLeadTimes(london))
        }

    @Test
    fun classAlreadyStartedHasNoValidLeadTime() =
        runTest {
            clock.now = london.startsAt + 1.hours
            val result = assertIs<ScheduleResult.LeadTimeInPast>(repository.scheduleReminder(london))
            assertNull(result.nextValid)
            assertTrue(repository.availableLeadTimes(london).isEmpty())
        }

    @Test
    fun scheduleThenCancelUpdatesTheFlowAndThePlatform() =
        runTest {
            repository.isReminderSet(capeTown.classId).test {
                assertFalse(awaitItem())
                repository.scheduleReminder(capeTown)
                assertTrue(awaitItem())
                repository.cancelReminder(capeTown.classId)
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(listOf(capeTown.classId), scheduler.cancelled)
            assertTrue(scheduler.pending.isEmpty())
        }

    @Test
    fun observeReminderEmitsTheScheduledReminder() =
        runTest {
            repository.observeReminder(capeTown.classId).test {
                assertNull(awaitItem())
                val reminder = scheduled(repository.scheduleReminder(capeTown, LeadTime.Day1))
                assertEquals(reminder, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun remindersSurviveARestart() =
        runTest {
            repository.scheduleReminder(capeTown, LeadTime.Minutes15)
            val restarted = newRepository()
            val reminder = restarted.observeReminder(capeTown.classId).first()
            assertEquals(LeadTime.Minutes15, reminder?.leadTime)
            // ...and can still be cancelled afterwards (a booking cancelled in a later session).
            restarted.cancelReminder(capeTown.classId)
            assertTrue(scheduler.pending.isEmpty())
            assertFalse(newRepository().isReminderSetNow(capeTown.classId))
        }

    @Test
    fun firedRemindersAreIgnoredOnLoad() =
        runTest {
            val reminder = scheduled(repository.scheduleReminder(capeTown))
            clock.now = reminder.remindAt
            assertFalse(newRepository().isReminderSetNow(capeTown.classId))
        }

    @Test
    fun reschedulingReplacesTheEarlierReminder() =
        runTest {
            repository.scheduleReminder(capeTown, LeadTime.Day1)
            val second = scheduled(repository.scheduleReminder(capeTown, LeadTime.Minutes15))
            assertEquals(1, scheduler.pending.size)
            assertEquals(second.remindAt, scheduler.pending.getValue(capeTown.classId).fireAt)
            repository.observeReminder(capeTown.classId).test {
                assertEquals(second, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun remindersForDifferentClassesAreIndependent() =
        runTest {
            clock.now = Instant.parse("2026-11-23T10:00:00Z")
            repository.scheduleReminder(london)
            assertFalse(repository.isReminderSetNow(capeTown.classId))
            assertTrue(repository.isReminderSetNow(london.classId))
        }

    @Test
    fun deniedPermissionSchedulesNothing() =
        runTest {
            permissions.current = PermissionStatus.Denied
            val result = assertIs<ScheduleResult.PermissionRequired>(repository.scheduleReminder(capeTown))
            assertEquals(PermissionStatus.Denied, result.status)
            assertTrue(scheduler.pending.isEmpty())
            assertFalse(repository.isReminderSetNow(capeTown.classId))
        }

    @Test
    fun rationaleStatusIsReportedToTheCaller() =
        runTest {
            permissions.current = PermissionStatus.NeedsRationale
            val result = assertIs<ScheduleResult.PermissionRequired>(repository.scheduleReminder(capeTown))
            assertEquals(PermissionStatus.NeedsRationale, result.status)
        }

    @Test
    fun platformFailureIsReportedAndNotPersisted() =
        runTest {
            scheduler.failWith = IllegalStateException("boom")
            assertEquals(ScheduleResult.Failed, repository.scheduleReminder(capeTown))
            assertFalse(repository.isReminderSetNow(capeTown.classId))
        }

    @Test
    fun aReminderThatHasFiredIsNoLongerSet() =
        runTest {
            val reminder = scheduled(repository.scheduleReminder(capeTown))
            clock.now = reminder.remindAt
            assertFalse(repository.isReminderSetNow(capeTown.classId))
        }

    @Test
    fun venueTimeZoneIsKeptEndToEnd() =
        runTest {
            val capeTownReminder = scheduled(repository.scheduleReminder(capeTown, LeadTime.Hour1))
            assertEquals("Africa/Johannesburg", capeTownReminder.timeZoneId)
            // 07:00 in Cape Town, even though the instant is 05:00Z.
            assertEquals(
                LocalDateTime(2026, 5, 16, 7, 0),
                venueLocalTime(capeTownReminder.remindAt, capeTownReminder.timeZoneId),
            )

            clock.now = Instant.parse("2026-11-23T10:00:00Z")
            val londonReminder = scheduled(repository.scheduleReminder(london, LeadTime.Hour1))
            assertEquals(
                LocalDateTime(2026, 11, 23, 17, 30),
                venueLocalTime(londonReminder.remindAt, londonReminder.timeZoneId),
            )

            repository.addToCalendar(capeTown)
            val sent: ReminderRequest = calendar.requests.single()
            assertEquals("Africa/Johannesburg", sent.timeZoneId)
            assertEquals(Instant.parse("2026-05-16T06:00:00Z"), sent.startsAt)
            assertEquals("Virgin Active Sea Point", sent.clubName)
        }

    @Test
    fun notificationCarriesTitleTrainerClubAndVenueTime() =
        runTest {
            repository.scheduleReminder(capeTown.copy(startsAtDisplay = "8:00 AM"))
            val notification = scheduler.pending.getValue(capeTown.classId)
            assertEquals("Power Spin", notification.title)
            assertEquals("8:00 AM · Thabo Ndlovu · Virgin Active Sea Point", notification.body)
        }

    @Test
    fun calendarOutcomeIsPassedThrough() =
        runTest {
            CalendarOutcome.entries.forEach {
                calendar.outcome = it
                assertEquals(it, repository.addToCalendar(capeTown))
            }
        }

    private suspend fun ReminderRepository.isReminderSetNow(classId: String): Boolean = isReminderSet(classId).first()
}

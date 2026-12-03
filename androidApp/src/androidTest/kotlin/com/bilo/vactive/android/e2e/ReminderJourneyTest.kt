package com.bilo.vactive.android.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bilo.vactive.android.e2e.robots.ClassDetailsRobot
import com.bilo.vactive.android.e2e.robots.TimetableRobot
import com.bilo.vactive.android.e2e.robots.await
import com.bilo.vactive.android.e2e.robots.launchSignedIn
import com.bilo.vactive.reminder.domain.ReminderRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

/**
 * F4: after booking, "Set Reminder" opens the lead-time picker and schedules a local reminder (WorkManager +
 * notification, so POST_NOTIFICATIONS is granted up front). Cancelling the booking removes the reminder.
 * The calendar path hands off to another app, so it isn't driven here.
 */
@RunWith(AndroidJUnit4::class)
class ReminderJourneyTest {
    @get:Rule
    val e2e = E2eRule(grantNotifications = true)

    private val user = TestUser.Runner
    private val timetable = TimetableRobot(e2e, user)
    private val details = ClassDetailsRobot(e2e)

    @Test
    fun setAReminderOnABookingAndLoseItOnCancel() {
        e2e.launchSignedIn(user).openClassesTab()
        // Far enough ahead that the 15-minute lead time is still in the future when we confirm it.
        val row = timetable.findRow { it.enabled && (it.spotsLeft ?: 0) > 0 && !it.startsWithin(MIN_LEAD) }
        assumeTrue("no class with free spots starts later this week", row != null)
        row!!

        timetable.open(row)
        details.awaitLoaded()
        e2e.track(user, row.classId)
        details.tapBook()
        details.awaitConfirmation()

        details.openReminderPicker().chooseLeadTime(ClassDetailsRobot.LEAD_15_MINUTES)
        val label = details.confirmReminder()
        assertTrue("reminder line \"$label\"", label.startsWith("Reminder set ·"))
        assertTrue("reminder stored", reminderSet(row.classId))

        details.cancelAndConfirm()
        e2e.untrack(row.classId)
        e2e.compose.await("the reminder to be removed with the booking") { !reminderSet(row.classId) }
    }

    private fun reminderSet(classId: String): Boolean =
        runBlocking { e2e.koin<ReminderRepository>().isReminderSet(classId).first() }

    private companion object {
        val MIN_LEAD: Duration = Duration.ofHours(1)
    }
}

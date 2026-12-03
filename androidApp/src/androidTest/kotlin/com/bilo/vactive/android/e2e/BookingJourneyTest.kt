package com.bilo.vactive.android.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bilo.vactive.android.e2e.robots.ClassDetailsRobot
import com.bilo.vactive.android.e2e.robots.TimetableRobot
import com.bilo.vactive.android.e2e.robots.TimetableRow
import com.bilo.vactive.android.e2e.robots.await
import com.bilo.vactive.android.e2e.robots.launchSignedIn
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration

/**
 * F3: book, see the confirmation, see the timetable reflect it, cancel (with the 12-hour warning when it
 * applies), and join then leave a waitlist. Classes are picked from what the live timetable shows; every booking
 * is tracked so [E2eRule] undoes it if the test fails half way.
 */
@RunWith(AndroidJUnit4::class)
class BookingJourneyTest {
    @get:Rule
    val e2e = E2eRule()

    private val user = TestUser.Runner
    private val timetable = TimetableRobot(e2e, user)
    private val details = ClassDetailsRobot(e2e)

    @Test
    fun bookSeeTheConfirmationThenCancel() {
        e2e.launchSignedIn(user).openClassesTab()
        // Two spots or more: booking the last one turns "0 of N spots left" into "Full". Prefer a class outside
        // the warning window, so the plain cancel dialog is the one exercised here.
        val row =
            timetable.findRow { it.isBookable && (it.spotsLeft ?: 0) >= 2 && !it.startsWithin(WARNING_WINDOW + MARGIN) }
                ?: timetable.findRow { it.isBookable && (it.spotsLeft ?: 0) >= 2 }
        assumeTrue("no upcoming class with two or more free spots this week", row != null)
        row!!

        timetable.open(row)
        val spotsBefore = details.awaitLoaded().spotsLeft()
        e2e.track(user, row.classId)
        details.tapBook()

        val bookingId = details.awaitConfirmation()
        assertTrue("booking id \"$bookingId\"", UUID.matches(bookingId))
        details.awaitBooked().awaitSpotsLeft(spotsBefore - 1)

        // F3.4: the timetable shows the new state when we come back to it.
        details.back()
        awaitRow(row.classId, "Booked") { it.texts.contains(BOOKED_DESCRIPTION) }

        timetable.open(row)
        details.awaitLoaded().awaitBooked()
        val warned = details.cancelAndConfirm()
        e2e.untrack(row.classId)
        if (!row.startsWithin(WARNING_WINDOW)) assertFalse("12-hour warning for a class beyond 12 hours", warned)

        details.assertPrimaryAction(ClassDetailsRobot.BOOK).awaitSpotsLeft(spotsBefore)
        details.back()
        awaitRow(row.classId, "$spotsBefore spots") { it.spotsLeft == spotsBefore }
    }

    @Test
    fun cancellingWithin12HoursWarnsAboutTheCost() {
        e2e.launchSignedIn(user).openClassesTab()
        val row = timetable.findRow { it.isBookable && it.startsWithin(WARNING_WINDOW - MARGIN) }
        assumeTrue("no bookable class starts within the next 12 hours", row != null)
        row!!

        timetable.open(row)
        details.awaitLoaded()
        e2e.track(user, row.classId)
        details.tapBook()
        details.awaitConfirmation()

        assertTrue("warning banner on a class inside 12 hours", details.hasWarningBanner())
        assertTrue("the cancel dialog should be the 12-hour warning", details.cancelAndConfirm())
        e2e.untrack(row.classId)
        details.assertPrimaryAction(ClassDetailsRobot.BOOK)
    }

    @Test
    fun joinAndLeaveTheWaitlistOfAFullClass() {
        e2e.launchSignedIn(user).openClassesTab()
        val row = timetable.findRow { it.enabled && it.isFull && it.isComfortablyAhead }
        assumeTrue("no full upcoming class this week", row != null)
        row!!

        timetable.open(row)
        details.awaitLoaded().assertPrimaryAction(ClassDetailsRobot.JOIN_WAITLIST)
        e2e.track(user, row.classId)
        details.tapJoinWaitlist()

        val position = details.awaitWaitlisted()
        assertTrue("waitlist position line \"$position\"", WAITLIST_POSITION.containsMatchIn(position))

        details.leaveWaitlistAndConfirm()
        e2e.untrack(row.classId)
        details.assertPrimaryAction(ClassDetailsRobot.JOIN_WAITLIST)
    }

    private fun awaitRow(
        classId: String,
        state: String,
        predicate: (TimetableRow) -> Boolean,
    ) {
        timetable.awaitLoaded().scrollToRow(classId)
        e2e.compose.await("$classId to show $state") { timetable.row(classId)?.let(predicate) == true }
    }

    private val TimetableRow.isBookable: Boolean get() = enabled && (spotsLeft ?: 0) > 0 && isComfortablyAhead

    private companion object {
        val WARNING_WINDOW: Duration = Duration.ofHours(12)
        val MARGIN: Duration = Duration.ofMinutes(30)
        val UUID = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
        val WAITLIST_POSITION = Regex("""number \d+ on the waitlist|\d+ (person|people)""")
        const val BOOKED_DESCRIPTION = "You are booked on this class"
    }
}

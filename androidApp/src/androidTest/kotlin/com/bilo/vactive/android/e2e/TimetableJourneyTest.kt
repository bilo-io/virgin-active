package com.bilo.vactive.android.e2e

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bilo.vactive.android.e2e.robots.TimetableRobot
import com.bilo.vactive.android.e2e.robots.launchSignedIn
import com.bilo.vactive.android.e2e.robots.nodes
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F5: the week's classes, the day filter, and past classes shown as not bookable. */
@RunWith(AndroidJUnit4::class)
class TimetableJourneyTest {
    @get:Rule
    val e2e = E2eRule()

    private val user = TestUser.Runner
    private val timetable = TimetableRobot(e2e, user)

    @Test
    fun classesTabListsTheHomeClubWeek() {
        e2e.launchSignedIn(user).openClassesTab()

        timetable.awaitLoaded().assertClubHeader()
        val week = timetable.allRows()
        assertTrue("no classes this week", week.isNotEmpty())
        assertTrue("classes outside the current week: $week", week.all { it.date in timetable.week })
    }

    @Test
    fun dayFilterNarrowsTheListToThatDay() {
        e2e.launchSignedIn(user).openClassesTab()
        val days = timetable.week.filter { day -> timetable.selectDay(day).visibleRows().isNotEmpty() }
        assumeTrue("needs classes on two days of the week", days.size >= 2)

        val (first, second) = days
        assertTrue(timetable.selectDay(first).visibleRows().all { it.date == first })
        assertTrue(timetable.selectDay(second).visibleRows().all { it.date == second })

        // "All" brings the other days back: a class from the other day can be scrolled to.
        val other = timetable.selectDay(first).visibleRows().first()
        timetable.selectDay(second).selectAll().scrollToRow(other.classId)
    }

    @Test
    fun pastClassesAreDisabled() {
        e2e.launchSignedIn(user).openClassesTab()
        val past = timetable.findRow(from = timetable.week.first()) { it.isPast }
        assumeTrue("no class has started yet this week", past != null)

        timetable.scrollToRow(past!!.classId)
        val node = e2e.compose.onNodeWithTag("class_${past.classId}")
        node.assertIsNotEnabled()
        node.performClick()

        // Still on the timetable: a past class doesn't open for booking.
        timetable.awaitLoaded()
        assertTrue(e2e.compose.nodes(hasTestTag("class_details_content")).isEmpty())
    }
}

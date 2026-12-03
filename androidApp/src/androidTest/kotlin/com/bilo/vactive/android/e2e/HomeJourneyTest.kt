package com.bilo.vactive.android.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bilo.vactive.android.e2e.robots.TimetableRobot
import com.bilo.vactive.android.e2e.robots.launchSignedIn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F2: the server-driven Home renders each member's own manifest, and "View all" opens the club's timetable. */
@RunWith(AndroidJUnit4::class)
class HomeJourneyTest {
    @get:Rule
    val e2e = E2eRule()

    @Test
    fun runnerSeesTheirGreetingClubAndUpcomingClasses() {
        e2e
            .launchSignedIn(TestUser.Runner)
            .assertGreeting(TestUser.Runner)
            .assertClubCard(TestUser.Runner)
            .assertUpcomingClasses()
    }

    @Test
    fun swimmerSeesTheirGreetingClubAndUpcomingClasses() {
        e2e
            .launchSignedIn(TestUser.Swimmer)
            .assertGreeting(TestUser.Swimmer)
            .assertClubCard(TestUser.Swimmer)
            .assertUpcomingClasses()
    }

    @Test
    fun viewAllOpensTheClubTimetable() {
        e2e.launchSignedIn(TestUser.Runner).tapViewAll()

        TimetableRobot(e2e, TestUser.Runner).awaitLoaded().assertClubHeader()
    }
}

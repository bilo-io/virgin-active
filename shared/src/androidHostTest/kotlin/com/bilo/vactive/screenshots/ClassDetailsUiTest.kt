package com.bilo.vactive.screenshots

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bilo.vactive.app.navigation.AppRoute
import com.bilo.vactive.booking.domain.BookingResult
import com.bilo.vactive.booking.presentation.ClassDetailsRoute
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.testing.ClassDetailsFixtures
import com.bilo.vactive.testing.FakeBookingRepository
import com.bilo.vactive.testing.FakeReminderRepository
import com.bilo.vactive.testing.FakeTimetableRepository
import com.bilo.vactive.timetable.domain.ClassSession
import com.bilo.vactive.timetable.domain.UserBookingStatus
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Behaviour of the class details route against fakes, at the fixed clock (Fri 15 May 07:00 in Cape Town). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ClassDetailsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val timetable = FakeTimetableRepository()
    private val booking = FakeBookingRepository()
    private val reminders = FakeReminderRepository()
    private lateinit var nav: NavHostController

    // `KoinApplication` keeps the first test's context alive in the process; drop it so these fakes are used.
    @Before
    fun resetKoin() = stopKoin()

    @After
    fun stopTestKoin() = stopKoin()

    /** A two-screen nav graph: a stand-in for the timetable, with the class details pushed on top. */
    private fun launch(session: ClassSession) {
        timetable.result = AppResult.Success(ClassDetailsFixtures.week(session))
        composeRule.setContent {
            FakeKoin(timetable = timetable, booking = booking, reminders = reminders) {
                VActiveTheme {
                    nav = rememberNavController()
                    NavHost(nav, startDestination = AppRoute.Main) {
                        composable<AppRoute.Main> { Text("Timetable") }
                        composable<AppRoute.ClassDetails> { entry ->
                            val route = entry.toRoute<AppRoute.ClassDetails>()
                            ClassDetailsRoute(route.clubId, route.classId, onBack = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
        composeRule.runOnIdle { nav.navigate(AppRoute.ClassDetails(session.clubId, session.id)) }
        composeRule.waitForIdle()
    }

    @Test
    fun `book tap books the class and shows the confirmation`() {
        booking.bookResult = AppResult.Success(BookingResult.Booked("c8771da0", ClassDetailsFixtures.laterBooked))
        launch(ClassDetailsFixtures.later)
        composeRule.onNodeWithText("Book Class").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(ClassDetailsFixtures.CLUB_ID to ClassDetailsFixtures.LATER_ID), booking.bookCalls)
        composeRule.onNodeWithText("Booking Confirmed!").assertIsDisplayed()
        composeRule.onNodeWithText("Booking ID: c8771da0").assertIsDisplayed()
        composeRule.onNodeWithText("Set Reminder").assertIsDisplayed()
    }

    @Test
    fun `join waitlist on a full class`() {
        booking.bookResult =
            AppResult.Success(BookingResult.Waitlisted(4, "w-1", ClassDetailsFixtures.laterWaitlisted))
        launch(ClassDetailsFixtures.laterFull)
        composeRule.onNodeWithText("Join Waitlist").performClick()
        composeRule.waitForIdle()
        assertEquals(1, booking.bookCalls.size)
        composeRule.onNodeWithText("You are on the waitlist").assertIsDisplayed()
        composeRule.onNodeWithText("Leave Waitlist").assertIsDisplayed()
    }

    @Test
    fun `cancelling within 12 hours warns, and confirming cancels and drops the reminder`() {
        launch(ClassDetailsFixtures.soonBooked)
        composeRule.onNodeWithTag("warning_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("cancel_button").performClick()
        composeRule.onNodeWithTag("cancel_warning_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel within 12 hours?").assertIsDisplayed()
        assertTrue(booking.cancelCalls.isEmpty())
        val cancelled = ClassDetailsFixtures.soonBooked.copy(userBookingStatus = UserBookingStatus.NONE)
        timetable.result = AppResult.Success(ClassDetailsFixtures.week(cancelled))
        composeRule.onNodeWithTag("cancel_confirm").performClick()
        composeRule.waitForIdle()
        assertEquals(1, booking.cancelCalls.size)
        assertEquals(listOf(ClassDetailsFixtures.SOON_ID), reminders.cancelled)
        composeRule.onNodeWithText("Book Class").assertIsDisplayed()
    }

    @Test
    fun `cancelling outside 12 hours asks without the warning`() {
        launch(ClassDetailsFixtures.laterBooked)
        composeRule.onNodeWithTag("cancel_button").performClick()
        composeRule.onNodeWithTag("cancel_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("cancel_dismiss").performClick()
        composeRule.waitForIdle()
        assertTrue(booking.cancelCalls.isEmpty())
    }

    @Test
    fun `back pops to the previous screen`() {
        launch(ClassDetailsFixtures.later)
        composeRule.onNodeWithTag("back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Timetable").assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(nav.currentDestination?.hasRoute(AppRoute.Main::class) == true) }
    }
}

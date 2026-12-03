package com.bilo.vactive.android.e2e

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.bilo.vactive.android.MainActivity
import com.bilo.vactive.android.startDependencyGraph
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.reminder.domain.ReminderRepository
import kotlinx.coroutines.runBlocking
import org.junit.AssumptionViolatedException
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin

/**
 * The one rule every journey uses. Around each test it:
 * 1. signs out through the app's own [SessionManager] (clears the Keystore-encrypted session), so every test
 *    starts on Login;
 * 2. leaves launching to the test ([launch], [restartApp]), so the Compose rule is already watching when the
 *    activity starts;
 * 3. on failure, saves a device screenshot ([FailureScreenshot]) while the activity is still up;
 * 4. undoes every booking the test [track]ed and didn't [untrack] (the mock is in-memory and shared by every run),
 *    and forgets any local reminder for it.
 *
 * The app runs as shipped: the real Koin graph from `VActiveApplication`, the real Ktor client against
 * `BuildConfig.API_BASE_URL`, and real token storage.
 */
class E2eRule(
    grantNotifications: Boolean = false,
) : TestRule {
    val compose: ComposeTestRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null
    private val bookings = mutableSetOf<Booking>()

    private val permissions: TestRule =
        if (grantNotifications && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            RuleChain.emptyRuleChain()
        }

    override fun apply(
        base: Statement,
        description: Description,
    ): Statement =
        RuleChain
            .outerRule(permissions)
            .around { inner, _ -> journey(inner, description) }
            .around(compose)
            .apply(base, description)

    private fun journey(
        base: Statement,
        description: Description,
    ) = object : Statement() {
        override fun evaluate() {
            // A restart that failed in an earlier test would leave Koin stopped: rebuild it so this test fails (or
            // passes) on its own merits, not with "KoinApplication has not been started".
            if (GlobalContext.getOrNull() ==
                null
            ) {
                startDependencyGraph(InstrumentationRegistry.getInstrumentation().targetContext)
            }
            signOut()
            try {
                base.evaluate()
            } catch (skipped: AssumptionViolatedException) {
                throw skipped
            } catch (
                @Suppress("TooGenericExceptionCaught") failure: Throwable,
            ) {
                FailureScreenshot.capture(description)
                throw failure
            } finally {
                // Cleanup must neither be skipped nor hide the test's own failure.
                runCatching { scenario?.close() }
                scenario = null
                undoBookings()
            }
        }
    }

    /** Starts `MainActivity` the way the launcher does. */
    fun launch() {
        check(scenario == null) { "Already launched; use restartApp()" }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    /**
     * As close to a cold start as an instrumented test gets (it can't kill its own process): destroys the
     * activity, throws away the whole Koin graph and builds a new one the way `VActiveApplication` does, then
     * launches again. Nothing held in memory survives, so the session has to come back from the encrypted store.
     */
    fun restartApp() {
        scenario?.close()
        scenario = null
        stopKoin()
        startDependencyGraph(InstrumentationRegistry.getInstrumentation().targetContext)
        launch()
    }

    /** Remember a booking or waitlist place [user] is about to make, so it is undone even if the test fails. */
    fun track(
        user: TestUser,
        classId: String,
        clubId: String = user.homeClubId,
    ) {
        bookings += Booking(user, clubId, classId)
    }

    /** The test undid [classId] itself through the UI. */
    fun untrack(classId: String) {
        bookings.removeAll { it.classId == classId }
    }

    inline fun <reified T : Any> koin(): T = GlobalContext.get().get()

    private fun signOut() = runBlocking { koin<SessionManager>().logout() }

    private fun undoBookings() {
        bookings.forEach { booking ->
            MockApiCleanup.cancel(booking.user, booking.clubId, booking.classId)
            runCatching { runBlocking { koin<ReminderRepository>().cancelReminder(booking.classId) } }
        }
        bookings.clear()
    }

    private data class Booking(
        val user: TestUser,
        val clubId: String,
        val classId: String,
    )
}

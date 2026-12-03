package com.bilo.vactive.android.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bilo.vactive.android.e2e.robots.HomeRobot
import com.bilo.vactive.android.e2e.robots.LoginRobot
import com.bilo.vactive.android.e2e.robots.launchSignedIn
import com.bilo.vactive.auth.data.SessionStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F1: the login form, session restore from the encrypted store, and sign out. */
@RunWith(AndroidJUnit4::class)
class LoginJourneyTest {
    @get:Rule
    val e2e = E2eRule()

    private val login = LoginRobot(e2e)
    private val home = HomeRobot(e2e)

    @Test
    fun wrongPasswordShowsTheErrorAndStaysOnLogin() {
        e2e.launch()

        login.signIn(TestUser.Runner, password = "not-the-password")

        login.assertError(LoginRobot.INVALID_CREDENTIALS).awaitScreen()
    }

    @Test
    fun validLoginLandsOnHome() {
        e2e.launch()

        login.signIn(TestUser.Swimmer)

        home.awaitLoaded().assertGreeting(TestUser.Swimmer)
        login.assertNotShown()
    }

    @Test
    fun restartRestoresTheStoredSession() {
        e2e.launchSignedIn(TestUser.Runner)
        val stored = runBlocking { e2e.koin<SessionStore>().read() }
        assertEquals(TestUser.Runner.username, stored?.user?.email)

        // A fresh object graph: Home can only come back by decrypting the session from the Keystore-backed store.
        e2e.restartApp()

        home.awaitLoaded().assertGreeting(TestUser.Runner)
        login.assertNotShown()
    }

    @Test
    fun signOutReturnsToLoginAndClearsTheSession() {
        e2e.launchSignedIn(TestUser.Swimmer)
        // SessionStore.read() returns null on a storage error too, so first prove it can read the live session.
        assertNotNull(runBlocking { e2e.koin<SessionStore>().read() })

        home.signOut()

        login.awaitScreen()
        assertNull(runBlocking { e2e.koin<SessionStore>().read() })

        // And it stays signed out across a restart.
        e2e.restartApp()
        login.awaitScreen()
    }
}

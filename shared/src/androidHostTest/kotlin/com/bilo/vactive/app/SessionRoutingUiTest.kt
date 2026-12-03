package com.bilo.vactive.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.presentation.LoginTags
import com.bilo.vactive.auth.presentation.LoginViewModel
import com.bilo.vactive.home.domain.HomeRepository
import com.bilo.vactive.home.presentation.homePresentationModule
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.FakeHomeRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.KoinIsolationRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.time.Clock

/** The app shell reacting to [SessionState], with a fake repository and no network. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xxhdpi")
class SessionRoutingUiTest {
    @get:Rule(order = 0)
    val koin = KoinIsolationRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private fun launch(auth: FakeAuthRepository) {
        val manager = SessionManager(auth)
        composeRule.setContent {
            // Isolated, so one test's Koin (and SessionManager) never leaks into the next.
            KoinIsolatedContext(
                koinApplication {
                    modules(
                        module {
                            single { manager }
                            viewModelOf(::LoginViewModel)
                            single<HomeRepository> { FakeHomeRepository() }
                            single<Clock> { FixedClock() }
                        },
                        homePresentationModule,
                    )
                },
            ) { VActiveApp(sessionManager = manager) }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun restoredLoggedOutShowsLogin() {
        launch(FakeAuthRepository(SessionState.Unknown))
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertExists()
    }

    @Test
    fun restoredLoggedInShowsMain() {
        launch(FakeAuthRepository(SessionState.LoggedIn(AuthFixtures.avidUser)))
        composeRule.onNodeWithText("Classes").assertExists()
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertDoesNotExist()
    }

    @Test
    fun expiredSessionInMainReturnsToLoginWithNotice() {
        val auth = FakeAuthRepository(SessionState.LoggedIn(AuthFixtures.avidUser))
        launch(auth)
        composeRule.onNodeWithText("Classes").assertExists()
        auth.sessionState.value = SessionState.LoggedOut(expired = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertExists()
        composeRule.waitUntil(
            3_000,
        ) { composeRule.onAllNodesWithTag(LoginTags.EXPIRED).fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag(LoginTags.EXPIRED).assertExists()
    }

    @Test
    fun signOutFromTheOverflowMenuGoesToLogin() {
        val auth = FakeAuthRepository(SessionState.LoggedIn(AuthFixtures.avidUser))
        launch(auth)
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Sign out").performClick()
        composeRule.waitForIdle()
        assertEquals(SessionState.LoggedOut(), auth.sessionState.value)
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertExists()
    }
}

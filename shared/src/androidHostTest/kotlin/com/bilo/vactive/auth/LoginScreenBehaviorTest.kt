package com.bilo.vactive.auth

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.presentation.LoginRoute
import com.bilo.vactive.auth.presentation.LoginTags
import com.bilo.vactive.auth.presentation.LoginViewModel
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.KoinIsolationRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xxhdpi")
class LoginScreenBehaviorTest {
    @get:Rule(order = 0)
    val koin = KoinIsolationRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val auth = FakeAuthRepository()

    private fun launch() {
        val viewModel = LoginViewModel(SessionManager(auth))
        composeRule.setContent { VActiveTheme { LoginRoute(viewModel = viewModel) } }
    }

    private fun type(
        user: String = "u@x.mock",
        pass: String = "secret",
    ) {
        composeRule.onNodeWithTag(LoginTags.USERNAME).performTextInput(user)
        composeRule.onNodeWithTag(LoginTags.PASSWORD).performTextInput(pass)
    }

    @Test
    fun submitIsDisabledUntilBothFieldsAreFilled() {
        launch()
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertIsNotEnabled()
        composeRule.onNodeWithTag(LoginTags.USERNAME).performTextInput("u@x.mock")
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertIsNotEnabled()
        composeRule.onNodeWithTag(LoginTags.PASSWORD).performTextInput("secret")
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertIsEnabled()
    }

    @Test
    fun typingThenSubmitCallsLogin() {
        launch()
        type()
        composeRule.onNodeWithTag(LoginTags.SUBMIT).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("u@x.mock" to "secret"), auth.loginCalls)
    }

    @Test
    fun imeDoneSubmits() {
        launch()
        type()
        composeRule.onNodeWithTag(LoginTags.PASSWORD).performImeAction()
        composeRule.waitForIdle()
        assertEquals(1, auth.loginCalls.size)
    }

    @Test
    fun failedLoginAnnouncesTheErrorBanner() {
        auth.loginResult = AppResult.Failure(DomainError.InvalidCredentials)
        launch()
        type()
        composeRule.onNodeWithTag(LoginTags.SUBMIT).performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithTag(LoginTags.ERROR)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
    }

    @Test
    fun fieldsAndButtonAreDisabledWhileLoading() {
        // Never completes: the fake suspends forever so the loading state stays on screen.
        val hanging = HangingAuth()
        val viewModel = LoginViewModel(SessionManager(hanging))
        composeRule.setContent { VActiveTheme { LoginRoute(viewModel = viewModel) } }
        type()
        composeRule.onNodeWithTag(LoginTags.SUBMIT).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LoginTags.SUBMIT).assertIsNotEnabled()
        composeRule.onNodeWithTag(LoginTags.USERNAME).assertIsNotEnabled()
        assertEquals(1, hanging.calls)
    }
}

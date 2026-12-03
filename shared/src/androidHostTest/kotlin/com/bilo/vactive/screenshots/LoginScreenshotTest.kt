package com.bilo.vactive.screenshots

import androidx.compose.runtime.Composable
import com.bilo.vactive.app.SplashScreen
import com.bilo.vactive.auth.presentation.LoginError
import com.bilo.vactive.auth.presentation.LoginScreen
import com.bilo.vactive.auth.presentation.LoginUiState
import org.junit.Test

/** Login and splash states. Record: `./gradlew :shared:recordRoborazziAndroidHostTest`. */
class LoginScreenshotTest : ScreenshotTest() {
    private val filled = LoginUiState(username = "competitive.swimmer@virginactive.mock", password = "password123")

    private fun shoot(content: @Composable () -> Unit) {
        // A frozen clock keeps the indeterminate progress indicators on their first frame.
        composeRule.mainClock.autoAdvance = false
        setContent(content)
        composeRule.mainClock.advanceTimeByFrame()
        capture()
    }

    private fun screen(state: LoginUiState): @Composable () -> Unit =
        {
            LoginScreen(
                state,
                onUsernameChange = {},
                onPasswordChange = {},
                onTogglePasswordVisibility = {},
                onSubmit = {},
            )
        }

    @Test
    fun empty() = shoot(screen(LoginUiState()))

    @Test
    fun filled() = shoot(screen(filled))

    @Test
    fun passwordVisible() = shoot(screen(filled.copy(passwordVisible = true)))

    @Test
    fun loading() = shoot(screen(filled.copy(isLoading = true)))

    @Test
    fun invalidCredentials() = shoot(screen(filled.copy(error = LoginError.InvalidCredentials)))

    @Test
    fun rateLimited() = shoot(screen(filled.copy(error = LoginError.RateLimited(retryAfterSeconds = 30))))

    @Test
    fun networkError() = shoot(screen(filled.copy(error = LoginError.Network)))

    @Test
    fun sessionExpired() = shoot(screen(LoginUiState(sessionExpired = true)))

    @Test
    fun splash() = shoot { SplashScreen() }
}

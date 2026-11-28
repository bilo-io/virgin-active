package com.bilo.vactive.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.bilo.vactive.app.SplashScreen
import com.bilo.vactive.auth.presentation.LoginError
import com.bilo.vactive.auth.presentation.LoginScreen
import com.bilo.vactive.auth.presentation.LoginUiState
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Login and splash states. Record: `./gradlew :shared:recordRoborazziAndroidHostTest`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class LoginScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val filled = LoginUiState(username = "competitive.swimmer@virginactive.mock", password = "password123")

    private fun shoot(content: @Composable () -> Unit) {
        // A frozen clock keeps the indeterminate progress indicators on their first frame.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { VActiveTheme { content() } }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onRoot().captureRoboImage()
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

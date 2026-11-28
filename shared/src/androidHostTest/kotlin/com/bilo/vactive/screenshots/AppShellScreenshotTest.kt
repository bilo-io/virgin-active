package com.bilo.vactive.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.bilo.vactive.app.MainScreen
import com.bilo.vactive.auth.LoginScreen
import com.bilo.vactive.booking.ClassDetailsScreen
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.home.presentation.homePresentationModule
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.fakeDataModule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Clock

/**
 * Headless screenshots of the app shell. Record: `./gradlew :shared:recordRoborazziAndroidHostTest`.
 * Verify: `./gradlew :shared:verifyRoborazziAndroidHostTest`. Baselines: `shared/src/androidHostTest/screenshots`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// One fixed device (412x915 dp, 420 dpi) so baselines only change when the UI does.
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class AppShellScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun login() {
        composeRule.setContent { VActiveTheme { LoginScreen(onSignedIn = {}) } }
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mainHomeTab() {
        composeRule.setContent { VActiveTheme { WithKoin { MainScreen(onOpenClass = { _, _ -> }) } } }
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun mainClassesTab() {
        composeRule.setContent { VActiveTheme { WithKoin { MainScreen(onOpenClass = { _, _ -> }) } } }
        // Drive the clock by hand so the tab indicator and ripple have fully settled: no flaky frames.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Classes").performClick()
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        // The ripple's last frame depends on real elapsed time during the click, which shifts with JVM warm-up
        // when more tests share the fork; tolerate that sub-0.1 % residue rather than flake.
        composeRule.onRoot().captureRoboImage(roborazziOptions = RIPPLE_TOLERANT)
    }

    @Test
    fun classDetails() {
        composeRule.setContent {
            VActiveTheme { ClassDetailsScreen(clubId = "sea-point", classId = "deep-stretch-yoga", onBack = {}) }
        }
        composeRule.onRoot().captureRoboImage()
    }
}

/** The Home tab resolves its ViewModel from Koin, so the shell needs the (fake) repositories bound. */
@Composable
private fun WithKoin(content: @Composable () -> Unit) {
    KoinApplication(application = {
        modules(fakeDataModule(), homePresentationModule, module { single<Clock> { FixedClock() } })
    }) {
        content()
    }
}

private const val SETTLE_MILLIS = 5_000L

private val RIPPLE_TOLERANT =
    RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f))

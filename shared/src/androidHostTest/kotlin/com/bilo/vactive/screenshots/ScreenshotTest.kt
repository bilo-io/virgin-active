package com.bilo.vactive.screenshots

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.testing.KoinIsolationRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Base class for every Roborazzi screenshot test: one device, native graphics, a clean Koin context, no ripples
 * and a synchronous capture. Write tests as `setContent { XScreen(state) }` then `capture()`.
 * Record: `./gradlew :shared:recordRoborazziAndroidHostTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// One fixed device (412x915 dp, 420 dpi) so baselines only change when the UI does. The SDK is pinned in
// robolectric.properties.
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
abstract class ScreenshotTest {
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(KoinIsolationRule()).around(composeRule)

    /** Composes [content] inside [VActiveTheme], with ripples off so a click leaves no time-dependent residue. */
    @OptIn(ExperimentalMaterial3Api::class)
    fun setContent(content: @Composable () -> Unit) =
        composeRule.setContent {
            VActiveTheme {
                CompositionLocalProvider(LocalRippleConfiguration provides null, content = content)
            }
        }

    /** Captures the whole window once the UI is idle. Exact match only: no thresholds (see CLAUDE.md). */
    fun capture() {
        checkSdk()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }

    /** Like [capture], but the whole screen, so dialogs (their own windows) are in the image. */
    @OptIn(ExperimentalRoborazziApi::class)
    fun captureScreen() {
        checkSdk()
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    private fun checkSdk() =
        check(Build.VERSION.SDK_INT < FIRST_ASYNC_CAPTURE_SDK) {
            "Screenshot tests need API < $FIRST_ASYNC_CAPTURE_SDK (pin it in robolectric.properties), " +
                "not ${Build.VERSION.SDK_INT}"
        }
}

/** From this API Robolectric copies the window from HWUI's asynchronous render thread: blank frames under load. */
private const val FIRST_ASYNC_CAPTURE_SDK = 37

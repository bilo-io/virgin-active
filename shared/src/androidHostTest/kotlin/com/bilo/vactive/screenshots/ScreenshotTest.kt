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
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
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
// robolectric.properties (see SCREENSHOT_SDK).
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

    /** Captures the whole window once the UI is idle. */
    fun capture(options: RoborazziOptions = RoborazziOptions()) {
        // On API 37+ Robolectric reads the window through HWUI's asynchronous render thread: blank frames under load.
        check(Build.VERSION.SDK_INT == SCREENSHOT_SDK) {
            "Screenshot tests must run on API $SCREENSHOT_SDK (robolectric.properties), not ${Build.VERSION.SDK_INT}"
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(roborazziOptions = options)
    }
}

/** The Robolectric SDK screenshots run on: the newest one whose PixelCopy draws the window synchronously. */
private const val SCREENSHOT_SDK = 36

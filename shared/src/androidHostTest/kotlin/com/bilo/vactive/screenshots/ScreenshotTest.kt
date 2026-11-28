package com.bilo.vactive.screenshots

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers

/**
 * Base class for every Roborazzi screenshot test: one device, native graphics, a clean Koin context and a capture
 * that waits for the rendered frame. Record: `./gradlew :shared:recordRoborazziAndroidHostTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// One fixed device (412x915 dp, 420 dpi) so baselines only change when the UI does.
@Config(sdk = [36], qualifiers = RobolectricDeviceQualifiers.Pixel7)
abstract class ScreenshotTest {
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(KoinIsolation).around(composeRule)

    /** Composes [content] inside [VActiveTheme]. */
    fun setContent(content: @Composable () -> Unit) = composeRule.setContent { VActiveTheme(content = content) }

    /** Captures the whole window once the frame holding the current UI has been drawn. */
    fun capture(options: RoborazziOptions = RoborazziOptions()) {
        awaitDrawnFrame()
        composeRule.onRoot().captureRoboImage(roborazziOptions = options)
    }

    /**
     * On API 37 Robolectric draws through the real HWUI pipeline: the frame is synced on the main thread, then
     * rasterised on HWUI's render thread, and PixelCopy reads whatever that thread last queued. Under CPU load the
     * render thread can lag, so the copy gets the previous frame (just the window background). Settle the UI, then
     * block until the render thread has finished every queued frame.
     */
    private fun awaitDrawnFrame() {
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            composeRule.activity.window.decorView
                .fenceRenderThread()
        }
    }
}

/** `HardwareRenderer.fence()` (hidden API): waits until the render thread has drawn and queued all pending frames. */
private fun View.fenceRenderThread() {
    val attachInfo = ReflectionHelpers.getField<Any?>(this, "mAttachInfo") ?: return
    val renderer = ReflectionHelpers.getField<Any?>(attachInfo, "mThreadedRenderer") ?: return
    ReflectionHelpers.callInstanceMethod<Unit>(renderer, "fence")
}

/** Stops any Koin context a previous test (or `FakeKoin`) left behind, before and after each test. */
private object KoinIsolation : ExternalResource() {
    override fun before() {
        stopKoin()
    }

    override fun after() {
        stopKoin()
    }
}

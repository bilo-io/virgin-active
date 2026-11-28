package com.bilo.vactive.screenshots

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bilo.vactive.app.MainScreen
import com.bilo.vactive.booking.ClassDetailsScreen
import com.github.takahirom.roborazzi.RoborazziOptions
import org.junit.Test

/**
 * Headless screenshots of the app shell. Record: `./gradlew :shared:recordRoborazziAndroidHostTest`.
 * Verify: `./gradlew :shared:verifyRoborazziAndroidHostTest`. Baselines: `shared/src/androidHostTest/screenshots`.
 */
class AppShellScreenshotTest : ScreenshotTest() {
    @Test
    fun mainHomeTab() {
        setContent { MainScreen(onOpenClass = { _, _ -> }) }
        capture()
    }

    @Test
    fun mainClassesTab() {
        setContent { FakeKoin { MainScreen(onOpenClass = { _, _ -> }) } }
        // Drive the clock by hand so the tab indicator and ripple have fully settled: no flaky frames.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Classes").performClick()
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        // The ripple's last frame depends on real elapsed time during the click, which shifts with JVM warm-up
        // when more tests share the fork; tolerate that sub-0.1 % residue rather than flake.
        capture(RIPPLE_TOLERANT)
    }

    @Test
    fun classDetails() {
        setContent { ClassDetailsScreen(clubId = "sea-point", classId = "deep-stretch-yoga", onBack = {}) }
        capture()
    }
}

private const val SETTLE_MILLIS = 5_000L

private val RIPPLE_TOLERANT =
    RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f))

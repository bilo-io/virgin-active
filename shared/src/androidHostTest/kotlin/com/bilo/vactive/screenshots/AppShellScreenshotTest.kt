package com.bilo.vactive.screenshots

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bilo.vactive.app.MainScreen
import com.bilo.vactive.booking.ClassDetailsScreen
import org.junit.Test

/**
 * Headless screenshots of the app shell. Record: `./gradlew :shared:recordRoborazziAndroidHostTest`.
 * Verify: `./gradlew :shared:verifyRoborazziAndroidHostTest`. Baselines: `shared/src/androidHostTest/screenshots`.
 */
class AppShellScreenshotTest : ScreenshotTest() {
    @Test
    fun mainHomeTab() {
        setContent { FakeKoin { MainScreen(onOpenClass = { _, _ -> }) } }
        capture()
    }

    @Test
    fun mainClassesTab() {
        setContent { FakeKoin { MainScreen(onOpenClass = { _, _ -> }) } }
        // Drive the clock by hand so the tab indicator has fully settled: no in-between frames.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Classes").performClick()
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        capture()
    }

    @Test
    fun classDetails() {
        setContent { ClassDetailsScreen(clubId = "sea-point", classId = "deep-stretch-yoga", onBack = {}) }
        capture()
    }
}

private const val SETTLE_MILLIS = 5_000L

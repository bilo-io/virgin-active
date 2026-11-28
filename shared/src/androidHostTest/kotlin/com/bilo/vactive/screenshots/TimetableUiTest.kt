package com.bilo.vactive.screenshots

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.testing.KoinIsolationRule
import com.bilo.vactive.timetable.presentation.TimetableRoute
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Behaviour of the timetable route against fakes: today is Fri 15 May 07:00 in Cape Town (fixed clock). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class TimetableUiTest {
    @get:Rule(order = 0)
    val koin = KoinIsolationRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val opened = mutableListOf<Pair<String, String>>()

    private fun launch() {
        composeRule.setContent {
            FakeKoin {
                VActiveTheme { TimetableRoute(onOpenClass = { club, id -> opened += club to id }) }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `opens on today's chip`() {
        launch()
        composeRule.onNodeWithTag("chip_2026-05-15").assertIsSelected()
        composeRule.onNodeWithText("RPM Spin").assertIsDisplayed()
    }

    @Test
    fun `tapping a chip filters the list`() {
        launch()
        composeRule.onNodeWithTag("chip_2026-05-11").performClick()
        composeRule.onNodeWithText("Sunrise Yoga").assertIsDisplayed()
        composeRule.onAllNodesWithText("RPM Spin").assertCountEquals(0)
        composeRule.onNodeWithTag("chip_all").performClick()
        composeRule.onNodeWithText("Sunrise Yoga").assertIsDisplayed()
    }

    @Test
    fun `tapping a row opens the class with club and class id`() {
        launch()
        composeRule.onNodeWithTag("class_sp-rpm-spin::2026-05-15").assertHasClickAction().performClick()
        assertEquals(listOf("club_sea_point" to "sp-rpm-spin::2026-05-15"), opened)
    }

    @Test
    fun `a class that has started is not clickable`() {
        launch()
        composeRule.onNodeWithTag("class_sp-deep-stretch::2026-05-15").assertHasNoClickAction().performClick()
        assertEquals(emptyList(), opened)
    }
}

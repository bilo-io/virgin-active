package com.bilo.vactive.home

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.home.domain.HomeManifest
import com.bilo.vactive.home.domain.Tile
import com.bilo.vactive.home.presentation.HomeRoute
import com.bilo.vactive.home.presentation.HomeViewModel
import com.bilo.vactive.testing.FakeHomeRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.KoinIsolationRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

/** Behaviour of the Home route on Robolectric: the right ids reach the callbacks, inert tiles stay inert. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class HomeRouteTest {
    @get:Rule(order = 0)
    val koin = KoinIsolationRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val repository = FakeHomeRepository()
    private val openedClasses = mutableListOf<Pair<String, String>>()
    private val openedTimetables = mutableListOf<String>()
    private val viewModel = HomeViewModel(repository, FixedClock())

    private fun show() {
        composeRule.setContent {
            VActiveTheme {
                HomeRoute(
                    onOpenClass = { club, cls -> openedClasses += club to cls },
                    onOpenTimetable = { openedTimetables += it },
                    viewModel = viewModel,
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun loadsOnFirstDisplay() {
        show()
        composeRule.onNodeWithText("Good morning, Avid").assertExists()
        assertEquals(1, repository.calls)
    }

    @Test
    fun aFailedPullToRefreshKeepsTheContentAndShowsWhy() {
        show()
        repository.result = AppResult.Failure(DomainError.Timeout)
        viewModel.refresh()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("The request timed out. Try again.").assertExists()
        composeRule.onNodeWithText("Good morning, Avid").assertExists()
    }

    @Test
    fun tappingAClassTileOpensThatClass() {
        show()
        composeRule.onNodeWithText("Power Spin").performClick()
        assertEquals(listOf("club_sea_point" to "sp-power-spin::2026-05-11"), openedClasses)
        assertEquals(emptyList(), openedTimetables)
    }

    @Test
    fun viewAllOpensTheClubTimetable() {
        show()
        composeRule.onNodeWithText("View all").performClick()
        assertEquals(listOf("club_sea_point"), openedTimetables)
        assertEquals(emptyList(), openedClasses)
    }

    @Test
    fun tileWithoutAnActionIsInert() {
        repository.result =
            AppResult.Success(
                HomeManifest(
                    listOf(
                        HomeBlock.ClassCarousel(
                            title = "Inert",
                            viewAll = null,
                            items = listOf(Tile(id = "t1", title = "No action tile")),
                        ),
                    ),
                ),
            )
        show()
        composeRule.onNodeWithText("No action tile").performClick()
        composeRule.onNodeWithText("View all").assertDoesNotExist()
        assertEquals(emptyList(), openedClasses)
        assertEquals(emptyList(), openedTimetables)
    }

    @Test
    fun errorShowsRetryWhichReloads() {
        repository.result = AppResult.Failure(DomainError.Network)
        show()
        composeRule.onNodeWithTag("home.error").assertExists()
        repository.result = AppResult.Success(com.bilo.vactive.testing.HomeFixtures.avidRunnerManifest)
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Good morning, Avid").assertExists()
    }
}

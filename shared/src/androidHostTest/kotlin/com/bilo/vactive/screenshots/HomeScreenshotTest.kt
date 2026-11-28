package com.bilo.vactive.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.home.domain.HomeManifest
import com.bilo.vactive.home.domain.Tile
import com.bilo.vactive.home.presentation.HomeScreen
import com.bilo.vactive.home.presentation.HomeUiState
import com.bilo.vactive.testing.Fixtures
import com.bilo.vactive.testing.HomeFixtures
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Home screenshots: both users (top and scrolled to the end), loading, error, and each block on its own. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
class HomeScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(state: HomeUiState) {
        composeRule.setContent {
            VActiveTheme { HomeScreen(state = state, onAction = {}, onRefresh = {}, onRetry = {}) }
        }
    }

    private fun content(vararg blocks: HomeBlock) = HomeUiState.Content(blocks.toList(), Fixtures.NOW)

    private fun full(manifest: HomeManifest) = HomeUiState.Content(manifest.blocks, Fixtures.NOW)

    private fun scrollToEnd(manifest: HomeManifest) {
        composeRule.onNodeWithTag("home.list").performScrollToIndex(manifest.blocks.lastIndex)
    }

    private inline fun <reified T : HomeBlock> avid(): T =
        HomeFixtures.avidRunnerManifest.blocks
            .filterIsInstance<T>()
            .first()

    @Test
    fun avidRunnerTop() {
        show(full(HomeFixtures.avidRunnerManifest))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun avidRunnerEnd() {
        show(full(HomeFixtures.avidRunnerManifest))
        scrollToEnd(HomeFixtures.avidRunnerManifest)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun competitiveSwimmerTop() {
        show(full(HomeFixtures.competitiveSwimmerManifest))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun competitiveSwimmerEnd() {
        show(full(HomeFixtures.competitiveSwimmerManifest))
        scrollToEnd(HomeFixtures.competitiveSwimmerManifest)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun loading() {
        show(HomeUiState.Loading)
        // The spinner animates forever; freeze the clock so the frame is deterministic.
        composeRule.mainClock.autoAdvance = false
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun error() {
        show(HomeUiState.Error(DomainError.Network))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockGreeting() {
        show(content(avid<HomeBlock.Greeting>()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockHero() {
        show(content(avid<HomeBlock.Hero>()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockMyClub() {
        show(content(avid<HomeBlock.MyClub>()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockCarousel() {
        show(content(avid<HomeBlock.ClassCarousel>()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockCarouselSparseTiles() {
        val sparse =
            HomeBlock.ClassCarousel(
                title = "Sparse tiles",
                viewAll = null,
                items =
                    listOf(
                        Tile(id = "bare", title = "Only a title"),
                        Tile(
                            id = "unknown",
                            title = "Unknown image",
                            subtitle = "Placeholder icon",
                            imageRef = "no_such_key",
                        ),
                    ),
            )
        show(content(sparse))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockRewards() {
        show(content(avid<HomeBlock.Rewards>()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockGoals() {
        show(content(avid<HomeBlock.Goals>()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun blockPromotion() {
        show(content(avid<HomeBlock.Promotion>()))
        composeRule.onRoot().captureRoboImage()
    }
}

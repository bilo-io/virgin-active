package com.bilo.vactive.screenshots

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.home.domain.HomeManifest
import com.bilo.vactive.home.domain.Tile
import com.bilo.vactive.home.presentation.HomeScreen
import com.bilo.vactive.home.presentation.HomeUiState
import com.bilo.vactive.testing.Fixtures
import com.bilo.vactive.testing.HomeFixtures
import org.junit.Test

/** Home screenshots: both users (top and scrolled to the end), loading, error, and each block on its own. */
class HomeScreenshotTest : ScreenshotTest() {
    private fun show(state: HomeUiState) {
        setContent { HomeScreen(state = state, onAction = {}, onRefresh = {}, onRetry = {}) }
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
        capture()
    }

    @Test
    fun avidRunnerEnd() {
        show(full(HomeFixtures.avidRunnerManifest))
        scrollToEnd(HomeFixtures.avidRunnerManifest)
        capture()
    }

    @Test
    fun competitiveSwimmerTop() {
        show(full(HomeFixtures.competitiveSwimmerManifest))
        capture()
    }

    @Test
    fun competitiveSwimmerEnd() {
        show(full(HomeFixtures.competitiveSwimmerManifest))
        scrollToEnd(HomeFixtures.competitiveSwimmerManifest)
        capture()
    }

    @Test
    fun loading() {
        // The shimmer animates forever: freeze the clock before composing so it is always on its first frame.
        composeRule.mainClock.autoAdvance = false
        show(HomeUiState.Loading)
        composeRule.mainClock.advanceTimeByFrame()
        capture()
    }

    @Test
    fun error() {
        show(HomeUiState.Error(DomainError.Network))
        capture()
    }

    /** The server ended the session: no "Try again", the app is already routing to the login screen. */
    @Test
    fun errorSessionExpired() {
        show(HomeUiState.Error(DomainError.SessionExpired))
        capture()
    }

    @Test
    fun blockGreeting() {
        show(content(avid<HomeBlock.Greeting>()))
        capture()
    }

    @Test
    fun blockHero() {
        show(content(avid<HomeBlock.Hero>()))
        capture()
    }

    @Test
    fun blockMyClub() {
        show(content(avid<HomeBlock.MyClub>()))
        capture()
    }

    @Test
    fun blockCarousel() {
        show(content(avid<HomeBlock.ClassCarousel>()))
        capture()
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
        capture()
    }

    @Test
    fun blockRewards() {
        show(content(avid<HomeBlock.Rewards>()))
        capture()
    }

    @Test
    fun blockGoals() {
        show(content(avid<HomeBlock.Goals>()))
        capture()
    }

    @Test
    fun blockPromotion() {
        show(content(avid<HomeBlock.Promotion>()))
        capture()
    }
}

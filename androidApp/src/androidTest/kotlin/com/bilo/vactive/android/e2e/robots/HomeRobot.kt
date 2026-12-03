package com.bilo.vactive.android.e2e.robots

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.bilo.vactive.android.e2e.E2eRule
import com.bilo.vactive.android.e2e.TestUser

/** The signed-in shell (bottom tabs, overflow menu) and the server-driven Home tab (F2). */
class HomeRobot(
    private val e2e: E2eRule,
) {
    private val rule get() = e2e.compose

    fun awaitLoaded() = apply { rule.waitFor(hasTestTag(HOME_LIST)) }

    /** Scrolls the block list until [matcher] is composed. Blocks are lazy, so off-screen ones don't exist yet. */
    fun scrollTo(matcher: SemanticsMatcher) =
        apply {
            awaitLoaded()
            rule.onNodeWithTag(HOME_LIST).performScrollToNode(matcher)
            rule.onAllNodes(matcher).onFirst().assertExists()
        }

    /** "Good morning, Avid" for the runner, "Welcome, Competitive" for the swimmer: server text, name inside. */
    fun assertGreeting(user: TestUser) = scrollTo(hasText(user.firstName, substring = true))

    fun assertClubCard(user: TestUser) = scrollTo(hasText(user.clubName, substring = true))

    /** The class carousel with at least one tile in it. */
    fun assertUpcomingClasses() =
        apply {
            scrollTo(hasTestTag(CAROUSEL))
            rule.waitFor(hasTestTagPrefix(TILE_PREFIX), useUnmergedTree = true)
        }

    fun tapViewAll() =
        apply {
            scrollTo(hasText(VIEW_ALL))
            rule.onAllNodes(hasText(VIEW_ALL)).onFirst().performClick()
        }

    fun openClassesTab() = apply { rule.waitFor(hasText(TAB_CLASSES) and isTab).performClick() }

    fun openHomeTab() = apply { rule.waitFor(hasText(TAB_HOME) and isTab).performClick() }

    fun signOut() =
        apply {
            rule.waitFor(hasContentDescription(MORE_OPTIONS)).performClick()
            rule.waitFor(hasText(SIGN_OUT)).performClick()
        }

    private companion object {
        const val HOME_LIST = "home.list"
        const val CAROUSEL = "home.carousel"
        const val TILE_PREFIX = "tile."
        const val VIEW_ALL = "View all"
        const val TAB_HOME = "Home"
        const val TAB_CLASSES = "Classes"
        const val MORE_OPTIONS = "More options"
        const val SIGN_OUT = "Sign out"
        val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    }
}

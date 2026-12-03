package com.bilo.vactive.android.e2e.robots

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst

/** Network calls go to a real server, so waits are generous; with chaos off they finish in well under a second. */
const val NETWORK_TIMEOUT_MS = 20_000L

/** Every node [matcher] finds now, or none while no Compose window is up (between activities). */
fun ComposeTestRule.nodes(
    matcher: SemanticsMatcher,
    useUnmergedTree: Boolean = false,
): List<SemanticsNode> =
    runCatching { onAllNodes(matcher, useUnmergedTree).fetchSemanticsNodes(atLeastOneRootRequired = false) }
        .getOrDefault(emptyList())

/** Polls until [condition] holds; the failure names [what] instead of a bare timeout. */
fun ComposeTestRule.await(
    what: String,
    timeoutMillis: Long = NETWORK_TIMEOUT_MS,
    condition: () -> Boolean,
) {
    try {
        waitUntil(timeoutMillis, condition)
    } catch (e: ComposeTimeoutException) {
        throw AssertionError("Timed out after $timeoutMillis ms waiting for $what", e)
    }
}

/** Waits for the first node matching [matcher] and returns it. */
fun ComposeTestRule.waitFor(
    matcher: SemanticsMatcher,
    timeoutMillis: Long = NETWORK_TIMEOUT_MS,
    useUnmergedTree: Boolean = false,
): SemanticsNodeInteraction {
    await(matcher.description, timeoutMillis) { nodes(matcher, useUnmergedTree).isNotEmpty() }
    return onAllNodes(matcher, useUnmergedTree).onFirst()
}

fun ComposeTestRule.waitForAbsent(
    matcher: SemanticsMatcher,
    timeoutMillis: Long = NETWORK_TIMEOUT_MS,
) = await("no ${matcher.description}", timeoutMillis) { nodes(matcher).isEmpty() }

fun hasTestTagPrefix(prefix: String): SemanticsMatcher =
    SemanticsMatcher("testTag starts with '$prefix'") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

val SemanticsNode.testTag: String? get() = config.getOrNull(SemanticsProperties.TestTag)

/** The node's text and content descriptions (merged from its children when the node merges them). */
val SemanticsNode.texts: List<String>
    get() =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

val SemanticsNode.isEnabled: Boolean get() = !config.contains(SemanticsProperties.Disabled)

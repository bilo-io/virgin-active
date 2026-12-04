package com.bilo.vactive.android.e2e.robots

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction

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

/** A Material 3 snackbar: a polite live region that can be dismissed. */
private val isSnackbar =
    SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss) and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

/**
 * Dismisses any snackbar on screen (what a swipe does) and waits for it to go. A snackbar floats over the bottom of
 * the content and takes a tap meant for whatever is under it, so call this before tapping a control down there.
 */
fun ComposeTestRule.dismissSnackbars() {
    repeat(MAX_QUEUED_SNACKBARS) {
        if (nodes(isSnackbar).isEmpty()) return
        runCatching { onAllNodes(isSnackbar).onFirst().performSemanticsAction(SemanticsActions.Dismiss) }
        // A queued one may follow straight away; the next pass dismisses it.
        runCatching { waitUntil(SNACKBAR_EXIT_MS) { nodes(isSnackbar).isEmpty() } }
    }
    waitForAbsent(isSnackbar)
}

private const val MAX_QUEUED_SNACKBARS = 3
private const val SNACKBAR_EXIT_MS = 2_000L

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

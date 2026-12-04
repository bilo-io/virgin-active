package com.bilo.vactive.core

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.skeleton.Bone
import com.bilo.vactive.core.ui.skeleton.Skeleton
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.testing.KoinIsolationRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A skeleton reads as one "loading" item to a screen reader, never as a pile of unlabeled shapes. */
@RunWith(RobolectricTestRunner::class)
class SkeletonTest {
    @get:Rule(order = 0)
    val koin = KoinIsolationRule()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    @Test
    fun announcesItsDescriptionAndHidesTheBones() {
        composeRule.setContent {
            VActiveTheme {
                Skeleton(description = "Loading classes") {
                    Bone(Modifier.size(40.dp).testTag("bone"))
                }
            }
        }
        composeRule
            .onNodeWithContentDescription("Loading classes")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        composeRule.onNodeWithTag("bone").assertDoesNotExist()
    }
}

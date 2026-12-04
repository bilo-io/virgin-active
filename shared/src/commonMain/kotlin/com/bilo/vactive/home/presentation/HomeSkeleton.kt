package com.bilo.vactive.home.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.skeleton.Bone
import com.bilo.vactive.core.ui.skeleton.Skeleton
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.home_loading
import org.jetbrains.compose.resources.stringResource

private const val CAROUSEL_TILES = 3
private const val GOAL_ROWS = 2

/** Home while the manifest loads: greeting, hero, a class carousel, the club card and goals, in that order. */
@Composable
internal fun HomeSkeleton(modifier: Modifier = Modifier) {
    Skeleton(
        description = stringResource(Res.string.home_loading),
        modifier = modifier.padding(vertical = 16.dp).testTag("home.loading"),
    ) {
        Column(Modifier.padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Bone(Modifier.width(220.dp).height(32.dp))
            Bone(Modifier.fillMaxWidth().height(96.dp), MaterialTheme.shapes.large)
            Bone(Modifier.width(140.dp).height(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        // Fixed-width tiles on an unbounded row, so the last one is cut off like the real carousel.
        Row(
            Modifier.horizontalScroll(rememberScrollState(), enabled = false).padding(horizontal = ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(CAROUSEL_TILES) { Bone(Modifier.size(width = 168.dp, height = 132.dp), MaterialTheme.shapes.medium) }
        }
        Spacer(Modifier.height(20.dp))
        Column(Modifier.padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Bone(Modifier.fillMaxWidth().height(84.dp), MaterialTheme.shapes.medium)
            Spacer(Modifier.height(12.dp))
            Bone(Modifier.width(120.dp).height(20.dp))
            repeat(GOAL_ROWS) { Bone(Modifier.fillMaxWidth().height(64.dp), MaterialTheme.shapes.medium) }
        }
    }
}

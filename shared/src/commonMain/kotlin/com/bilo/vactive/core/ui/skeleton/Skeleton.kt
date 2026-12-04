package com.bilo.vactive.core.ui.skeleton

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import com.bilo.vactive.core.ui.theme.SkeletonBase
import com.bilo.vactive.core.ui.theme.SkeletonHighlight

private const val SWEEP_MILLIS = 1_100

/** The sweep's position, 0 → 1, shared by every [Bone] in one [Skeleton] so they shimmer in step. */
private val LocalShimmer = staticCompositionLocalOf<State<Float>?> { null }

/**
 * A loading placeholder shaped like the screen it stands in for. Screen readers hear [description] once
 * instead of the bones. Lay out [Bone]s in [content] to match the real layout.
 */
@Composable
fun Skeleton(
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sweep =
        rememberInfiniteTransition(label = "shimmer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SWEEP_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "sweep",
        )
    CompositionLocalProvider(LocalShimmer provides sweep) {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .clearAndSetSemantics {
                        contentDescription = description
                        liveRegion = LiveRegionMode.Polite
                    },
            content = content,
        )
    }
}

/** One grey shape with a light band sweeping across it. Size it with [modifier]. */
@Composable
fun Bone(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
) {
    val sweep = LocalShimmer.current
    Box(
        modifier
            .clip(shape)
            // Read in the draw phase only: the sweep redraws each frame without recomposing.
            .drawBehind {
                val band = size.width / 2
                val start = -band + (sweep?.value ?: 0f) * (size.width + band)
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(SkeletonBase, SkeletonHighlight, SkeletonBase),
                        start = Offset(start, 0f),
                        end = Offset(start + band, 0f),
                    ),
                )
            },
    )
}

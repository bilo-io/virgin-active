package com.bilo.vactive.timetable.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.skeleton.Bone
import com.bilo.vactive.core.ui.skeleton.Skeleton
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.timetable_loading
import org.jetbrains.compose.resources.stringResource

private const val DAY_CHIPS = 8
private const val CLASS_ROWS = 6

/** The timetable while classes load: the day chips, then rows shaped like [ClassRow]. */
@Composable
internal fun TimetableSkeleton(modifier: Modifier = Modifier) {
    Skeleton(description = stringResource(Res.string.timetable_loading), modifier = modifier) {
        Row(
            Modifier
                .horizontalScroll(rememberScrollState(), enabled = false)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(DAY_CHIPS) { Bone(Modifier.size(width = 56.dp, height = 32.dp), MaterialTheme.shapes.small) }
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(CLASS_ROWS) { RowSkeleton() }
        }
    }
}

@Composable
private fun RowSkeleton() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Bone(Modifier.width(132.dp).height(14.dp))
                Bone(Modifier.width(176.dp).height(18.dp))
                Bone(Modifier.width(120.dp).height(12.dp))
            }
            Bone(Modifier.size(width = 72.dp, height = 24.dp), CircleShape)
        }
    }
}

package com.bilo.vactive.booking.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.skeleton.Bone
import com.bilo.vactive.core.ui.skeleton.Skeleton
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.class_details_loading
import org.jetbrains.compose.resources.stringResource

private const val DETAIL_ROWS = 3

/** Class details while the class loads: header, the details card and the action button. */
@Composable
internal fun ClassDetailsSkeleton(modifier: Modifier = Modifier) {
    Skeleton(description = stringResource(Res.string.class_details_loading), modifier = modifier.padding(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Bone(Modifier.width(72.dp).height(24.dp), CircleShape)
            Bone(Modifier.fillMaxWidth(0.7f).height(36.dp))
            Bone(Modifier.width(160.dp).height(20.dp))
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(DETAIL_ROWS) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Bone(Modifier.width(80.dp).height(16.dp))
                    Bone(Modifier.width(128.dp).height(16.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Bone(Modifier.fillMaxWidth().height(48.dp), CircleShape)
    }
}

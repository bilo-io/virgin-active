package com.bilo.vactive.timetable.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.timetable_booked
import com.bilo.vactive.resources.timetable_booked_description
import com.bilo.vactive.resources.timetable_cancelled
import com.bilo.vactive.resources.timetable_cancelled_description
import com.bilo.vactive.resources.timetable_full
import com.bilo.vactive.resources.timetable_full_description
import com.bilo.vactive.resources.timetable_full_past
import com.bilo.vactive.resources.timetable_past_description
import com.bilo.vactive.resources.timetable_spots
import com.bilo.vactive.resources.timetable_trainer
import com.bilo.vactive.resources.timetable_type_group_workout
import com.bilo.vactive.resources.timetable_type_hiit
import com.bilo.vactive.resources.timetable_type_pilates
import com.bilo.vactive.resources.timetable_type_spin
import com.bilo.vactive.resources.timetable_type_swimming
import com.bilo.vactive.resources.timetable_type_unknown
import com.bilo.vactive.resources.timetable_type_yoga
import com.bilo.vactive.resources.timetable_waitlisted
import com.bilo.vactive.resources.timetable_waitlisted_description
import com.bilo.vactive.timetable.domain.ClassType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ClassRow(
    row: ClassRowUi,
    onClick: () -> Unit,
) {
    val pastDescription = stringResource(Res.string.timetable_past_description)
    val colors = MaterialTheme.colorScheme
    val contentColor = if (!row.isOpenable) colors.onSurfaceVariant else colors.onSurface
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (!row.isOpenable) colors.surfaceVariant else colors.surfaceContainerLow,
        contentColor = contentColor,
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("class_${row.id}")
                .then(
                    if (!row.isOpenable) {
                        Modifier.semantics(mergeDescendants = true) {
                            disabled()
                            if (row.isPast) contentDescription = pastDescription
                        }
                    } else {
                        Modifier.clickable(onClick = onClick)
                    },
                ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = VActiveTheme.dateFormat.timeRange(row.startsAt, row.endsAt),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!row.isOpenable) contentColor else MaterialTheme.colorScheme.primary,
                )
                Text(text = row.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${stringResource(
                        Res.string.timetable_trainer,
                        row.trainer,
                    )} · ${stringResource(typeLabel(row.type))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AvailabilityLabel(row.availability, row.isPast)
        }
    }
}

internal fun typeLabel(type: ClassType): StringResource =
    when (type) {
        ClassType.GROUP_WORKOUT -> Res.string.timetable_type_group_workout
        ClassType.YOGA -> Res.string.timetable_type_yoga
        ClassType.SPIN -> Res.string.timetable_type_spin
        ClassType.PILATES -> Res.string.timetable_type_pilates
        ClassType.HIIT -> Res.string.timetable_type_hiit
        ClassType.SWIMMING -> Res.string.timetable_type_swimming
        ClassType.UNKNOWN -> Res.string.timetable_type_unknown
    }

@Composable
private fun AvailabilityLabel(
    availability: Availability,
    isPast: Boolean,
) {
    val status = VActiveTheme.statusColors
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    when (availability) {
        Availability.Booked -> {
            Badge(
                text = stringResource(Res.string.timetable_booked),
                description = stringResource(Res.string.timetable_booked_description),
                background = if (isPast) MaterialTheme.colorScheme.outlineVariant else status.successContainer,
                foreground = if (isPast) muted else status.onSuccessContainer,
            )
        }

        Availability.Waitlisted -> {
            Badge(
                text = stringResource(Res.string.timetable_waitlisted),
                description = stringResource(Res.string.timetable_waitlisted_description),
                background = if (isPast) MaterialTheme.colorScheme.outlineVariant else status.warningContainer,
                foreground = if (isPast) muted else status.onWarningContainer,
            )
        }

        Availability.Cancelled -> {
            Badge(
                text = stringResource(Res.string.timetable_cancelled),
                description = stringResource(Res.string.timetable_cancelled_description),
                background = MaterialTheme.colorScheme.outlineVariant,
                foreground = muted,
            )
        }

        Availability.Full -> {
            val fullDescription = stringResource(Res.string.timetable_full_description)
            Text(
                text = stringResource(if (isPast) Res.string.timetable_full_past else Res.string.timetable_full),
                style = MaterialTheme.typography.labelMedium,
                color = if (isPast) muted else MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("status_full").semantics { contentDescription = fullDescription },
            )
        }

        is Availability.Spots -> {
            Text(
                text = pluralStringResource(Res.plurals.timetable_spots, availability.count, availability.count),
                style = MaterialTheme.typography.labelMedium,
                color = muted,
            )
        }
    }
}

@Composable
private fun Badge(
    text: String,
    description: String,
    background: Color,
    foreground: Color,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = foreground,
        modifier =
            Modifier
                .background(background, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .semantics { contentDescription = description },
    )
}

package com.bilo.vactive.timetable.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.timetable_booked
import com.bilo.vactive.resources.timetable_booked_description
import com.bilo.vactive.resources.timetable_cancelled
import com.bilo.vactive.resources.timetable_cancelled_description
import com.bilo.vactive.resources.timetable_empty_day
import com.bilo.vactive.resources.timetable_empty_week
import com.bilo.vactive.resources.timetable_error_club_not_found
import com.bilo.vactive.resources.timetable_error_date_out_of_range
import com.bilo.vactive.resources.timetable_error_network
import com.bilo.vactive.resources.timetable_error_no_home_club
import com.bilo.vactive.resources.timetable_error_rate_limited
import com.bilo.vactive.resources.timetable_error_server
import com.bilo.vactive.resources.timetable_error_session_expired
import com.bilo.vactive.resources.timetable_error_timeout
import com.bilo.vactive.resources.timetable_error_unknown
import com.bilo.vactive.resources.timetable_filter_all
import com.bilo.vactive.resources.timetable_filter_all_description
import com.bilo.vactive.resources.timetable_full
import com.bilo.vactive.resources.timetable_full_description
import com.bilo.vactive.resources.timetable_loading
import com.bilo.vactive.resources.timetable_past_description
import com.bilo.vactive.resources.timetable_retry
import com.bilo.vactive.resources.timetable_spots
import com.bilo.vactive.resources.timetable_title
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
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun ClassRow(
    row: ClassRowUi,
    onClick: () -> Unit,
) {
    val pastDescription = stringResource(Res.string.timetable_past_description)
    val colors = MaterialTheme.colorScheme
    val contentColor = if (row.isPast) colors.onSurfaceVariant else colors.onSurface
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (row.isPast) colors.surfaceVariant else colors.surfaceContainerLow,
        contentColor = contentColor,
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("class_${row.id}")
                .then(
                    if (row.isPast) {
                        Modifier.semantics(mergeDescendants = true) {
                            disabled()
                            contentDescription = pastDescription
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
                    text = row.timeRange,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (row.isPast) contentColor else MaterialTheme.colorScheme.primary,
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

private fun typeLabel(type: ClassType): StringResource =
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
            Text(
                text = stringResource(Res.string.timetable_full),
                style = MaterialTheme.typography.labelMedium,
                color = if (isPast) muted else MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("status_full"),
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

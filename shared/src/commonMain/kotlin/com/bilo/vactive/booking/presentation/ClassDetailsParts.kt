package com.bilo.vactive.booking.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilo.vactive.core.ui.theme.VActiveTheme
import com.bilo.vactive.reminder.domain.ReminderRequest
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.class_details_availability
import com.bilo.vactive.resources.class_details_book
import com.bilo.vactive.resources.class_details_booked_banner
import com.bilo.vactive.resources.class_details_booking_id
import com.bilo.vactive.resources.class_details_cancel_booking
import com.bilo.vactive.resources.class_details_cancelled
import com.bilo.vactive.resources.class_details_confirmed_title
import com.bilo.vactive.resources.class_details_date
import com.bilo.vactive.resources.class_details_full_explainer
import com.bilo.vactive.resources.class_details_full_waitlist
import com.bilo.vactive.resources.class_details_join_waitlist
import com.bilo.vactive.resources.class_details_leave_waitlist
import com.bilo.vactive.resources.class_details_notice_already_booked
import com.bilo.vactive.resources.class_details_notice_already_waitlisted
import com.bilo.vactive.resources.class_details_notice_booked
import com.bilo.vactive.resources.class_details_notice_cancelled
import com.bilo.vactive.resources.class_details_notice_failed
import com.bilo.vactive.resources.class_details_notice_filled_up
import com.bilo.vactive.resources.class_details_notice_filled_up_no_position
import com.bilo.vactive.resources.class_details_notice_in_past
import com.bilo.vactive.resources.class_details_notice_left_waitlist
import com.bilo.vactive.resources.class_details_notice_not_found
import com.bilo.vactive.resources.class_details_notice_nothing_to_cancel
import com.bilo.vactive.resources.class_details_notice_waitlisted
import com.bilo.vactive.resources.class_details_notice_waitlisted_no_position
import com.bilo.vactive.resources.class_details_past
import com.bilo.vactive.resources.class_details_spots_left
import com.bilo.vactive.resources.class_details_time
import com.bilo.vactive.resources.class_details_trainer
import com.bilo.vactive.resources.class_details_waitlist_count
import com.bilo.vactive.resources.class_details_waitlist_position
import com.bilo.vactive.resources.class_details_waitlisted_banner
import com.bilo.vactive.resources.class_details_warning_banner
import com.bilo.vactive.resources.timetable_error_session_expired
import com.bilo.vactive.timetable.presentation.typeLabel
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ClassHeader(details: ClassDetailsUi) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(typeLabel(details.type)).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier =
                Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Text(
            text = details.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp).semantics { heading() },
        )
        Text(
            text = stringResource(Res.string.class_details_trainer, details.trainer),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun DetailsCard(details: ClassDetailsUi) {
    val availability =
        if (details.available > 0) {
            stringResource(Res.string.class_details_spots_left, details.available, details.spots)
        } else {
            stringResource(Res.string.class_details_full_waitlist, details.waitlistCount)
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailRow(stringResource(Res.string.class_details_date), details.date)
        DetailRow(stringResource(Res.string.class_details_time), details.timeRange)
        DetailRow(stringResource(Res.string.class_details_availability), availability)
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    // Merged so a screen reader reads "Date, Friday 15 May" as one item.
    Row(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun StatusSection(
    state: ClassDetailsUiState,
    details: ClassDetailsUi,
    actions: ClassDetailsActions,
    reminderContent: @Composable (ReminderRequest) -> Unit,
) {
    val status = VActiveTheme.statusColors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (details.status) {
            ClassDetailsStatus.Available -> {
                PrimaryButton(stringResource(Res.string.class_details_book), state.isSubmitting, actions.onBook)
            }

            ClassDetailsStatus.Full -> {
                InfoText(stringResource(Res.string.class_details_full_explainer))
                PrimaryButton(stringResource(Res.string.class_details_join_waitlist), state.isSubmitting, actions.onBook)
            }

            ClassDetailsStatus.Booked -> {
                Banner(stringResource(Res.string.class_details_booked_banner), status.successContainer, status.onSuccessContainer)
                if (details.startsSoon) {
                    Banner(
                        stringResource(Res.string.class_details_warning_banner),
                        status.warningContainer,
                        status.onWarningContainer,
                        Modifier.testTag("warning_banner"),
                    )
                }
                ConfirmationCard(state.confirmation?.bookingId)
                details.reminder?.let { reminderContent(it) }
                CancelButton(stringResource(Res.string.class_details_cancel_booking), state.isSubmitting, actions.onCancel)
            }

            ClassDetailsStatus.Waitlisted -> {
                val position = state.confirmation?.waitlistPosition
                val detail =
                    if (position != null) {
                        stringResource(Res.string.class_details_waitlist_position, position)
                    } else {
                        stringResource(Res.string.class_details_waitlist_count, details.waitlistCount)
                    }
                Banner(
                    stringResource(Res.string.class_details_waitlisted_banner),
                    status.warningContainer,
                    status.onWarningContainer,
                    detail = detail,
                )
                CancelButton(stringResource(Res.string.class_details_leave_waitlist), state.isSubmitting, actions.onCancel)
            }

            ClassDetailsStatus.Past -> {
                Banner(
                    stringResource(Res.string.class_details_past),
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ClassDetailsStatus.Cancelled -> {
                Banner(
                    stringResource(Res.string.class_details_cancelled),
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Banner(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(container, MaterialTheme.shapes.medium)
                .padding(16.dp)
                .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = content)
        if (detail != null) Text(text = detail, style = MaterialTheme.typography.bodyMedium, color = content)
    }
}

@Composable
private fun ConfirmationCard(bookingId: String?) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                .padding(16.dp)
                .semantics(mergeDescendants = true) {}
                .testTag("confirmation_card"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(Res.string.class_details_confirmed_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (bookingId != null) {
            Text(
                text = stringResource(Res.string.class_details_booking_id, bookingId),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PrimaryButton(
    label: String,
    submitting: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = !submitting,
        modifier = Modifier.fillMaxWidth().testTag("book_button"),
    ) {
        if (submitting) SubmittingIndicator() else Text(label)
    }
}

@Composable
private fun CancelButton(
    label: String,
    submitting: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = !submitting,
        modifier = Modifier.fillMaxWidth().testTag("cancel_button"),
    ) {
        if (submitting) {
            SubmittingIndicator()
        } else {
            Text(label, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SubmittingIndicator() {
    CircularProgressIndicator(modifier = Modifier.size(20.dp).testTag("submitting"), strokeWidth = 2.dp)
}

@Composable
internal fun noticeText(notice: Notice): String =
    when (notice) {
        Notice.Booked -> stringResource(Res.string.class_details_notice_booked)
        is Notice.Waitlisted -> waitlistedText(notice)
        Notice.Cancelled -> stringResource(Res.string.class_details_notice_cancelled)
        Notice.LeftWaitlist -> stringResource(Res.string.class_details_notice_left_waitlist)
        Notice.AlreadyBooked -> stringResource(Res.string.class_details_notice_already_booked)
        Notice.AlreadyWaitlisted -> stringResource(Res.string.class_details_notice_already_waitlisted)
        Notice.ClassInPast -> stringResource(Res.string.class_details_notice_in_past)
        Notice.ClassNotFound -> stringResource(Res.string.class_details_notice_not_found)
        Notice.NothingToCancel -> stringResource(Res.string.class_details_notice_nothing_to_cancel)
        Notice.SessionExpired -> stringResource(Res.string.timetable_error_session_expired)
        is Notice.Failed -> {
            if (notice.reason == ClassDetailsError.Unknown) {
                stringResource(Res.string.class_details_notice_failed)
            } else {
                stringResource(errorMessage(notice.reason))
            }
        }
    }

@Composable
private fun waitlistedText(notice: Notice.Waitlisted): String {
    val position = notice.position
    return when {
        notice.filledUp && position != null -> stringResource(Res.string.class_details_notice_filled_up, position)
        notice.filledUp -> stringResource(Res.string.class_details_notice_filled_up_no_position)
        position != null -> stringResource(Res.string.class_details_notice_waitlisted, position)
        else -> stringResource(Res.string.class_details_notice_waitlisted_no_position)
    }
}

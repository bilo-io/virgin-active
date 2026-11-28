package com.bilo.vactive.booking.presentation

import androidx.compose.runtime.Composable
import com.bilo.vactive.resources.Res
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
import com.bilo.vactive.resources.timetable_error_session_expired
import org.jetbrains.compose.resources.stringResource

/** The snackbar text for [notice]. */
@Composable
internal fun noticeText(notice: Notice): String =
    when (notice) {
        Notice.Booked -> {
            stringResource(Res.string.class_details_notice_booked)
        }

        is Notice.Waitlisted -> {
            waitlistedText(notice)
        }

        Notice.Cancelled -> {
            stringResource(Res.string.class_details_notice_cancelled)
        }

        Notice.LeftWaitlist -> {
            stringResource(Res.string.class_details_notice_left_waitlist)
        }

        Notice.AlreadyBooked -> {
            stringResource(Res.string.class_details_notice_already_booked)
        }

        Notice.AlreadyWaitlisted -> {
            stringResource(Res.string.class_details_notice_already_waitlisted)
        }

        Notice.ClassInPast -> {
            stringResource(Res.string.class_details_notice_in_past)
        }

        Notice.ClassNotFound -> {
            stringResource(Res.string.class_details_notice_not_found)
        }

        Notice.NothingToCancel -> {
            stringResource(Res.string.class_details_notice_nothing_to_cancel)
        }

        Notice.SessionExpired -> {
            stringResource(Res.string.timetable_error_session_expired)
        }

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

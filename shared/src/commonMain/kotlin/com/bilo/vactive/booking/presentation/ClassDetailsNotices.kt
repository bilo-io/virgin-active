package com.bilo.vactive.booking.presentation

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
import org.jetbrains.compose.resources.getString

/** The snackbar text for [notice]. Suspends: resolved where the notice is collected. */
internal suspend fun noticeText(notice: Notice): String =
    when (notice) {
        Notice.Booked -> getString(Res.string.class_details_notice_booked)
        is Notice.Waitlisted -> waitlistedText(notice)
        Notice.Cancelled -> getString(Res.string.class_details_notice_cancelled)
        Notice.LeftWaitlist -> getString(Res.string.class_details_notice_left_waitlist)
        Notice.AlreadyBooked -> getString(Res.string.class_details_notice_already_booked)
        Notice.AlreadyWaitlisted -> getString(Res.string.class_details_notice_already_waitlisted)
        Notice.ClassInPast -> getString(Res.string.class_details_notice_in_past)
        Notice.ClassNotFound -> getString(Res.string.class_details_notice_not_found)
        Notice.NothingToCancel -> getString(Res.string.class_details_notice_nothing_to_cancel)
        Notice.SessionExpired -> getString(Res.string.timetable_error_session_expired)
        is Notice.Failed -> failedText(notice.reason)
    }

private suspend fun failedText(reason: ClassDetailsError): String =
    if (reason == ClassDetailsError.Unknown) {
        getString(Res.string.class_details_notice_failed)
    } else {
        getString(errorMessage(reason))
    }

private suspend fun waitlistedText(notice: Notice.Waitlisted): String {
    val position = notice.position
    return when {
        notice.filledUp && position != null -> getString(Res.string.class_details_notice_filled_up, position)
        notice.filledUp -> getString(Res.string.class_details_notice_filled_up_no_position)
        position != null -> getString(Res.string.class_details_notice_waitlisted, position)
        else -> getString(Res.string.class_details_notice_waitlisted_no_position)
    }
}

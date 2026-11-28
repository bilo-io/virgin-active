package com.bilo.vactive.reminder

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.bilo.vactive.reminder.domain.CalendarGateway
import com.bilo.vactive.reminder.domain.CalendarOutcome
import com.bilo.vactive.reminder.domain.ReminderRequest

/** Opens the system calendar editor pre-filled. The intent needs no calendar permission. */
internal class CalendarIntentGateway(
    private val context: Context,
) : CalendarGateway {
    override suspend fun addEvent(request: ReminderRequest): CalendarOutcome =
        try {
            context.startActivity(insertIntent(request))
            CalendarOutcome.Opened
        } catch (_: ActivityNotFoundException) {
            CalendarOutcome.Failed
        }

    internal companion object {
        fun insertIntent(request: ReminderRequest): Intent =
            Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, request.startsAt.toEpochMilliseconds())
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, request.endsAt.toEpochMilliseconds())
                .putExtra(CalendarContract.Events.TITLE, request.title)
                .putExtra(CalendarContract.Events.DESCRIPTION, "Trainer: ${request.trainer}")
                .putExtra(CalendarContract.Events.EVENT_LOCATION, request.clubName)
                .putExtra(CalendarContract.Events.EVENT_TIMEZONE, request.timeZoneId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

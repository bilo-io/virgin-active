package com.bilo.vactive.reminder.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Everything the reminder feature needs to know about a booked class. The booking feature maps its own
 * model onto this; the reminder package depends on nothing else.
 *
 * @property timeZoneId venue IANA zone (e.g. `Africa/Johannesburg`). Times are shown in it, never the device zone.
 * @property startsAtDisplay venue-local start as the API formatted it, shown as-is; null falls back to a
 * local rendering in [timeZoneId].
 */
data class ReminderRequest(
    val classId: String,
    val title: String,
    val trainer: String,
    val clubName: String?,
    val startsAt: Instant,
    val endsAt: Instant,
    val timeZoneId: String,
    val startsAtDisplay: String? = null,
)

/** How long before the class starts the reminder fires. */
enum class LeadTime(
    val duration: Duration,
) {
    Minutes15(15.minutes),
    Hour1(1.hours),
    Day1(1.days),
    ;

    companion object {
        val Default: LeadTime = Hour1
    }
}

/** A reminder that has been handed to the platform scheduler and persisted. */
data class ScheduledReminder(
    val classId: String,
    val remindAt: Instant,
    val leadTime: LeadTime,
    val timeZoneId: String,
)

/** Notification permission as the UI needs to react to it. */
enum class PermissionStatus {
    Granted,

    /** Never asked: requesting shows the system dialog. */
    NotDetermined,

    /** Denied once: explain why we need it, then ask again. */
    NeedsRationale,

    /** Denied for good: only the system settings can change it. */
    Denied,
}

/** What happened when we tried to put the class in the calendar. */
enum class CalendarOutcome {
    /** The system calendar editor was opened pre-filled (Android: the user saves it there). */
    Opened,

    /** The event was written straight to the calendar (iOS). */
    Added,
    PermissionDenied,
    Failed,
}

sealed interface ScheduleResult {
    data class Scheduled(
        val reminder: ScheduledReminder,
    ) : ScheduleResult

    /** `startsAt - lead` is not in the future. [nextValid] is the longest lead time that still is, if any. */
    data class LeadTimeInPast(
        val nextValid: LeadTime?,
    ) : ScheduleResult

    data class PermissionRequired(
        val status: PermissionStatus,
    ) : ScheduleResult

    data object Failed : ScheduleResult
}

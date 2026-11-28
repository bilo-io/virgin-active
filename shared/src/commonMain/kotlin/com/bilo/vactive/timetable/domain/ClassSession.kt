package com.bilo.vactive.timetable.domain

import com.bilo.vactive.core.domain.VenueDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * A class at a club on a given day. [id] is `{definitionId}::{date}` (contains `::`).
 * Times are venue-local ([VenueDateTime]); [timezone] is the club's IANA zone, for reference only.
 */
data class ClassSession(
    val id: String,
    val clubId: String,
    val title: String,
    val trainer: String,
    val type: ClassType,
    val startsAt: VenueDateTime,
    val endsAt: VenueDateTime?,
    val timezone: String?,
    val spots: Int,
    val available: Int,
    val waitlistCount: Int,
    val status: ClassStatus,
    val userBookingStatus: UserBookingStatus,
) {
    /** `true` once the class has started: the API rejects booking it (`ClassInPast`). */
    fun isPast(now: Instant): Boolean = now >= startsAt.instant

    /** `true` if the class is still ahead but starts within [window] of [now] (the 12-hour cancellation rule). */
    fun startsWithin(
        window: Duration,
        now: Instant,
    ): Boolean = !isPast(now) && startsAt.instant - now <= window

    /** Convenience for [startsWithin] in whole hours. */
    fun startsWithin(
        hours: Int,
        now: Instant,
    ): Boolean = startsWithin(hours.hours, now)

    val isFull: Boolean get() = status == ClassStatus.FULL || available <= 0

    companion object {
        /** Cancelling inside this window before the start shows a warning (readme rule; the API doesn't enforce it). */
        val CANCELLATION_WARNING_WINDOW: Duration = 12.hours
    }
}

enum class ClassType(
    val apiValue: String,
) {
    GROUP_WORKOUT("groupWorkout"),
    YOGA("yoga"),
    SPIN("spin"),
    PILATES("pilates"),
    HIIT("hiit"),
    SWIMMING("swimming"),
    UNKNOWN("unknown"),
    ;

    companion object {
        fun fromApi(value: String?): ClassType = entries.firstOrNull { it.apiValue == value } ?: UNKNOWN
    }
}

enum class ClassStatus(
    val apiValue: String,
) {
    AVAILABLE("available"),
    FULL("full"),
    CANCELLED("cancelled"),
    UNKNOWN("unknown"),
    ;

    companion object {
        fun fromApi(value: String?): ClassStatus = entries.firstOrNull { it.apiValue == value } ?: UNKNOWN
    }
}

/** The caller's relationship to a class. */
enum class UserBookingStatus(
    val apiValue: String,
) {
    NONE("none"),
    BOOKED("booked"),
    WAITLISTED("waitlisted"),
    UNKNOWN("unknown"),
    ;

    companion object {
        fun fromApi(value: String?): UserBookingStatus = entries.firstOrNull { it.apiValue == value } ?: UNKNOWN
    }
}

package com.bilo.vactive.booking.domain

import com.bilo.vactive.timetable.domain.ClassSession

/**
 * The outcome of booking a class. [session] is the class as updated by the server.
 *
 * Both fields are `null` when the result was inferred from a `409 AlreadyBooked` / `AlreadyWaitlisted` that
 * followed a retry (the first attempt succeeded but its response was lost): refetch the class to show it.
 */
sealed interface BookingResult {
    val bookingId: String?
    val session: ClassSession?

    data class Booked(
        override val bookingId: String?,
        override val session: ClassSession?,
    ) : BookingResult

    data class Waitlisted(
        val position: Int?,
        override val bookingId: String?,
        override val session: ClassSession?,
    ) : BookingResult
}

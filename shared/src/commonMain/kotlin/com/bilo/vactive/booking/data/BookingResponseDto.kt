package com.bilo.vactive.booking.data

import com.bilo.vactive.timetable.data.ClassInstanceDto
import kotlinx.serialization.Serializable

/** `201` (booked) or `202` (waitlisted) from `POST …/bookings`. */
@Serializable
data class BookingResponseDto(
    val bookingId: String? = null,
    val status: String? = null,
    val waitlistPosition: Int? = null,
    val classInstance: ClassInstanceDto? = null,
)

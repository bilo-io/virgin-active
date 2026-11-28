package com.bilo.vactive.booking.domain

import com.bilo.vactive.core.domain.AppResult

interface BookingRepository {
    /**
     * Books [classId] (`{definitionId}::{date}`) at [clubId]: [BookingResult.Booked] (`201`) or
     * [BookingResult.Waitlisted] (`202`, class full). Fails with `AlreadyBooked`, `AlreadyWaitlisted`,
     * `ClassInPast`, `NotFound.Class`/`NotFound.Club`, … — except that a `409` on a *retried* attempt is
     * success (the first attempt landed but its response was lost).
     */
    suspend fun book(
        clubId: String,
        classId: String,
    ): AppResult<BookingResult>

    /** Cancels a booking or leaves the waitlist (`204`). `NotFound.Booking` if there was nothing to cancel. */
    suspend fun cancel(
        clubId: String,
        classId: String,
    ): AppResult<Unit>
}

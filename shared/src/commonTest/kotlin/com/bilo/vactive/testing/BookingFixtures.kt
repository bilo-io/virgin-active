package com.bilo.vactive.testing

/** Booking responses shaped like the mock's (docs/2-API.md §5), in the week of [Fixtures.NOW]. */
object BookingFixtures {
    const val CLUB_ID = "club_sea_point"
    const val CLASS_ID = "sp-pilates-core::2026-05-12"

    fun classInstanceJson(
        status: String = "available",
        userBookingStatus: String = "booked",
        available: Int = 2,
        waitlistCount: Int = 0,
    ): String =
        """
        {"classId":"$CLASS_ID","clubId":"$CLUB_ID","title":"Pilates Core","trainer":"Naledi Botha",
         "type":"pilates","startsAt":"2026-05-12T08:00:00+02:00","endsAt":"2026-05-12T08:50:00+02:00",
         "timezone":"Africa/Johannesburg","spots":15,"available":$available,"waitlistCount":$waitlistCount,
         "status":"$status","userBookingStatus":"$userBookingStatus"}
        """.trimIndent()

    val bookedJson: String =
        """{"bookingId":"c8771da0-booked","status":"booked","classInstance":${classInstanceJson()}}"""

    fun waitlistedJson(position: Int = 1): String =
        """
        {"bookingId":"0472bb43-waitlisted","status":"waitlisted","waitlistPosition":$position,
         "classInstance":${classInstanceJson("full", "waitlisted", available = 0, waitlistCount = position)}}
        """.trimIndent()
}

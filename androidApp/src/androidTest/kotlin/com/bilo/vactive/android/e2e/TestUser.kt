package com.bilo.vactive.android.e2e

import java.time.ZoneId

/** The mock API's two seeded members (docs/2-API.md §3). Both share [PASSWORD]. */
enum class TestUser(
    val username: String,
    val firstName: String,
    val homeClubId: String,
    /** Part of the home club's name, as the club card and the timetable header show it. */
    val clubName: String,
    /** The club's IANA zone: the timetable week and class times are wall-clock times there. */
    val clubZone: ZoneId,
) {
    Runner(
        username = "avid.runner@virginactive.mock",
        firstName = "Avid",
        homeClubId = "club_sea_point",
        clubName = "Sea Point",
        clubZone = ZoneId.of("Africa/Johannesburg"),
    ),
    Swimmer(
        username = "competitive.swimmer@virginactive.mock",
        firstName = "Competitive",
        homeClubId = "club_aldersgate",
        clubName = "Aldersgate",
        clubZone = ZoneId.of("Europe/London"),
    ),
    ;

    companion object {
        const val PASSWORD = "password123"
    }
}

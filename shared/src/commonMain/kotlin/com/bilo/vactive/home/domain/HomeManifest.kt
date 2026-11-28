package com.bilo.vactive.home.domain

import com.bilo.vactive.core.domain.VenueDateTime

/** The home screen, in the order the server sent it. Unknown and experimental blocks are already dropped. */
data class HomeManifest(
    val blocks: List<HomeBlock>,
)

sealed interface HomeBlock {
    data class Greeting(
        val title: String,
    ) : HomeBlock

    data class Hero(
        val title: String,
        val subtitle: String?,
    ) : HomeBlock

    data class MyClub(
        val name: String,
        val addressLine: String?,
        val openingHoursToday: String?,
        val phoneNumber: String?,
    ) : HomeBlock

    data class ClassCarousel(
        val title: String?,
        val viewAll: HomeAction?,
        val items: List<Tile>,
    ) : HomeBlock

    data class Rewards(
        val title: String?,
        val items: List<Tile>,
    ) : HomeBlock

    data class Goals(
        val title: String?,
        val items: List<Tile>,
    ) : HomeBlock

    data class Promotion(
        val title: String,
        val subtitle: String?,
        val imageRef: String?,
    ) : HomeBlock
}

/**
 * A tile in a carousel, rewards or goals block. [imageRef] is an asset key (`spin`, `yoga`, …), not a URL.
 * [startsAt] is venue-local (see [VenueDateTime]); carousel tiles can be in the past.
 */
data class Tile(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val imageRef: String? = null,
    val badge: String? = null,
    val startsAt: VenueDateTime? = null,
    val actionLabel: String? = null,
    val action: HomeAction? = null,
)

/** A navigation target from the manifest. Unknown action types are dropped (the tile just isn't tappable). */
sealed interface HomeAction {
    data class OpenClass(
        val clubId: String,
        val classId: String,
    ) : HomeAction

    data class OpenTimetable(
        val clubId: String,
    ) : HomeAction
}

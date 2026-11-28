package com.bilo.vactive.app.navigation

import kotlinx.serialization.Serializable

/** Top-level destinations of the app's [androidx.navigation.NavHost]. Type-safe: arguments are fields. */
sealed interface AppRoute {
    /** Shown while the stored session is read; the session state routes away from it. */
    @Serializable
    data object Splash : AppRoute

    @Serializable
    data object Login : AppRoute

    /** The tabbed shell (Home, Classes). Its tabs live in [MainTabRoute]. */
    @Serializable
    data object Main : AppRoute

    /** The API has no class-by-ID endpoint; the screen resolves the class from the timetable/booking data. */
    @Serializable
    data class ClassDetails(
        val clubId: String,
        val classId: String,
    ) : AppRoute
}

/** Destinations of the nested NavHost inside [AppRoute.Main], one per bottom tab. */
sealed interface MainTabRoute {
    @Serializable
    data object Home : MainTabRoute

    /** [clubId] `null` = the member's home club; Home's "view all" passes a club id. */
    @Serializable
    data class Classes(
        val clubId: String? = null,
    ) : MainTabRoute
}

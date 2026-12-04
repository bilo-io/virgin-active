package com.bilo.vactive.home.presentation

/** One-off navigation requests the route turns into callbacks. */
sealed interface HomeEffect {
    data class OpenClass(
        val clubId: String,
        val classId: String,
    ) : HomeEffect

    data class OpenTimetable(
        val clubId: String,
    ) : HomeEffect
}

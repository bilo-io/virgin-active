package com.bilo.vactive.home.presentation

import com.bilo.vactive.core.domain.DomainError

/** One-off events: navigation requests the route turns into callbacks, and a failed pull-to-refresh to report. */
sealed interface HomeEffect {
    data class OpenClass(
        val clubId: String,
        val classId: String,
    ) : HomeEffect

    data class OpenTimetable(
        val clubId: String,
    ) : HomeEffect

    /** A pull-to-refresh failed; the old content stays on screen and a snackbar says why (the same wording as the error screen). */
    data class RefreshFailed(
        val error: DomainError,
    ) : HomeEffect
}

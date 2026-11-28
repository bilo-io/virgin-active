package com.bilo.vactive.auth.domain

sealed interface SessionState {
    /** Before the stored session has been read (show a splash, not the login screen). */
    data object Unknown : SessionState

    /** Nobody is logged in. [expired] is `true` when the session ended because refresh was rejected. */
    data class LoggedOut(
        val expired: Boolean = false,
    ) : SessionState

    data class LoggedIn(
        val user: User,
    ) : SessionState
}

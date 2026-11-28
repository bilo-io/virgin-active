package com.bilo.vactive.auth.presentation

import androidx.compose.runtime.Immutable

/** Why the last sign-in attempt failed, in terms the screen can word. Carries no server text. */
sealed interface LoginError {
    data object InvalidCredentials : LoginError

    /** [retryAfterSeconds] is `null` when the server sent no `Retry-After`. */
    data class RateLimited(
        val retryAfterSeconds: Long?,
    ) : LoginError

    data object Network : LoginError

    data object Timeout : LoginError

    data object Server : LoginError

    data object Validation : LoginError

    data object Unknown : LoginError

    /** Worth offering a "Try again" action: the same input may well succeed next time. */
    val isRetryable: Boolean get() = this is Network || this is Timeout || this is Server
}

@Immutable
data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: LoginError? = null,
    /** The previous session was ended by the server (refresh rejected); show a notice above the form. */
    val sessionExpired: Boolean = false,
) {
    /** Both fields filled; the username is trimmed first, the password is taken as typed. */
    val isValid: Boolean get() = username.isNotBlank() && password.isNotEmpty()

    val canSubmit: Boolean get() = isValid && !isLoading

    /** Never prints the password, so a state dump or log line can't leak it. */
    override fun toString(): String =
        "LoginUiState(username=$username, password=<redacted>, passwordVisible=$passwordVisible, " +
            "isLoading=$isLoading, error=$error, sessionExpired=$sessionExpired)"
}

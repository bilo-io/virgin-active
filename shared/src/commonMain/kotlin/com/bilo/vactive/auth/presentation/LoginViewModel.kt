package com.bilo.vactive.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.domain.errorOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives the login form. It does not navigate: a successful login flips [SessionManager.state] to
 * `LoggedIn` and the app shell routes on that.
 */
class LoginViewModel(
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val form = MutableStateFlow(LoginUiState())

    /** Set by the first sign-in attempt: from then on the "expired" notice is old news, even after an error clears. */
    private val expiredNoticeSeen = MutableStateFlow(false)

    val uiState: StateFlow<LoginUiState> =
        combine(
            form,
            sessionManager.state,
            expiredNoticeSeen,
        ) { form, session, seen -> form.withSession(session, seen) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                // Seeded from the live session so the "expired" notice is there on the first frame.
                form.value.withSession(sessionManager.state.value, expiredNoticeSeen.value),
            )

    fun onUsernameChange(value: String) = form.update { it.copy(username = value, error = null) }

    fun onPasswordChange(value: String) = form.update { it.copy(password = value, error = null) }

    fun onTogglePasswordVisibility() = form.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun onSubmit() {
        var snapshot: LoginUiState? = null
        // Check-and-set in one step so a double tap can't start two requests.
        form.update { current ->
            if (current.canSubmit) {
                snapshot = current
                current.copy(isLoading = true, error = null)
            } else {
                snapshot = null
                current
            }
        }
        val attempt = snapshot ?: return
        expiredNoticeSeen.value = true
        viewModelScope.launch {
            // SessionManager trims the username; the password is sent exactly as typed.
            val result = sessionManager.login(attempt.username, attempt.password)
            // On success stay in `isLoading` until the shell routes away, so the form can't be re-submitted
            // during the exit transition.
            result.errorOrNull()?.let { error ->
                form.update { it.copy(isLoading = false, error = error.toLoginError()) }
            }
        }
    }

    private fun LoginUiState.withSession(
        session: SessionState,
        expiredNoticeSeen: Boolean,
    ) = copy(sessionExpired = !expiredNoticeSeen && session is SessionState.LoggedOut && session.expired)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

internal fun DomainError.toLoginError(): LoginError =
    when (this) {
        DomainError.InvalidCredentials -> LoginError.InvalidCredentials
        is DomainError.RateLimited -> LoginError.RateLimited(retryAfter?.inWholeSeconds?.takeIf { it > 0 })
        DomainError.Network -> LoginError.Network
        DomainError.Timeout -> LoginError.Timeout
        is DomainError.Server -> LoginError.Server
        is DomainError.Validation -> LoginError.Validation
        else -> LoginError.Unknown
    }

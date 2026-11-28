package com.bilo.vactive.auth.domain

import com.bilo.vactive.core.domain.AppResult
import kotlinx.coroutines.flow.StateFlow

/**
 * What the app shell and the login screen talk to. [state] drives navigation: `Unknown` → splash,
 * `LoggedOut` → login (with an "expired" message when `expired`), `LoggedIn` → main.
 */
class SessionManager(
    private val authRepository: AuthRepository,
) {
    val state: StateFlow<SessionState> get() = authRepository.sessionState

    suspend fun restore(): SessionState = authRepository.restoreSession()

    suspend fun login(
        username: String,
        password: String,
    ): AppResult<User> = authRepository.login(username.trim(), password)

    suspend fun logout() = authRepository.logout()
}

package com.bilo.vactive.auth

import com.bilo.vactive.auth.domain.AuthRepository
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.core.domain.AppResult
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A repository whose login never returns, to hold the UI in its loading state. */
class HangingAuth : AuthRepository {
    override val sessionState: StateFlow<SessionState> = MutableStateFlow(SessionState.LoggedOut())
    var calls = 0

    override suspend fun restoreSession() = sessionState.value

    override suspend fun login(
        username: String,
        password: String,
    ): AppResult<User> {
        calls++
        awaitCancellation()
    }

    override suspend fun refresh(): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun logout() = Unit
}

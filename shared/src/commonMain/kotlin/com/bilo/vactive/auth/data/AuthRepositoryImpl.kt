package com.bilo.vactive.auth.data

import com.bilo.vactive.auth.domain.AuthRepository
import com.bilo.vactive.auth.domain.ProfileRepository
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.domain.map
import com.bilo.vactive.core.network.RefreshOutcome
import com.bilo.vactive.core.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.coroutines.flow.StateFlow

class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val session: AuthSession,
) : AuthRepository {
    override val sessionState: StateFlow<SessionState> get() = session.state

    override suspend fun restoreSession(): SessionState = session.restore()

    override suspend fun login(
        username: String,
        password: String,
    ): AppResult<User> =
        when (val result = authApi.login(username, password)) {
            is AppResult.Success -> AppResult.Success(session.start(result.value))
            is AppResult.Failure -> result
        }

    override suspend fun refresh(): AppResult<Unit> =
        when (val outcome = session.forceRefresh()) {
            is RefreshOutcome.Refreshed -> AppResult.Success(Unit)
            RefreshOutcome.SessionEnded -> AppResult.Failure(DomainError.SessionExpired)
            is RefreshOutcome.Failed -> AppResult.Failure(outcome.error)
        }

    override suspend fun logout() = session.end(expired = false)
}

class ProfileRepositoryImpl(
    private val client: HttpClient,
) : ProfileRepository {
    override suspend fun me(): AppResult<User> =
        apiCall<UserProfileDto> { client.get("me") }.map { it.toDomain() }
}

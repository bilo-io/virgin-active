package com.bilo.vactive.auth.domain

import com.bilo.vactive.core.domain.AppResult
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val sessionState: StateFlow<SessionState>

    /** Reads the stored session; call once at launch. */
    suspend fun restoreSession(): SessionState

    /**
     * Logs in and stores the new token pair. Note: this revokes the user's refresh token on every other
     * device or app instance (one session per user).
     */
    suspend fun login(
        username: String,
        password: String,
    ): AppResult<User>

    /** Rotates the token pair now. Usually not needed: the HTTP client refreshes on its own. */
    suspend fun refresh(): AppResult<Unit>

    /** Forgets the session locally (the API has no logout endpoint; the access token lapses within 300 s). */
    suspend fun logout()
}

interface ProfileRepository {
    /** `GET /me`. */
    suspend fun me(): AppResult<User>
}

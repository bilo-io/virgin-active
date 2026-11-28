package com.bilo.vactive.auth.data

import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.network.RefreshOutcome
import com.bilo.vactive.core.network.TokenProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The single owner of the token pair and the [SessionState].
 *
 * - **Proactive refresh:** [accessToken] refreshes when the token is within [refreshMargin] of expiry
 *   (the server can't tell "expired" from "invalid", so expiry is tracked locally from `expiresIn`).
 * - **Reactive refresh:** after a `401`, [refreshAfterUnauthorized] refreshes once. One [Mutex] serialises
 *   every refresh; a caller whose token was already replaced gets the new token without another call, so
 *   concurrent `401`s cause exactly one `/auth/refresh`.
 * - **Rotation:** each refresh returns a new pair, persisted in one write before it is used.
 * - **Expiry:** a rejected refresh token (rotated, revoked by a login elsewhere, expired) clears the store
 *   and moves to `LoggedOut(expired = true)`. Transient refresh failures keep the session.
 */
class AuthSession(
    private val store: SessionStore,
    private val authApi: AuthApi,
    private val clock: Clock,
    private val refreshMargin: Duration = DEFAULT_REFRESH_MARGIN,
) : TokenProvider {
    private val mutex = Mutex()
    private val _state = MutableStateFlow<SessionState>(SessionState.Unknown)
    private var current: StoredSession? = null
    private var loaded = false

    val state: StateFlow<SessionState> = _state.asStateFlow()

    /** Loads the stored session (once) and publishes `LoggedIn` or `LoggedOut`. */
    suspend fun restore(): SessionState = mutex.withLock { ensureLoaded() }.let { _state.value }

    suspend fun start(login: LoginResponseDto): User =
        mutex.withLock {
            val session =
                StoredSession(
                    accessToken = login.accessToken,
                    refreshToken = login.refreshToken,
                    accessTokenExpiresAtEpochMs = expiresAtEpochMs(clock, login.expiresIn),
                    user = login.user,
                )
            store.write(session)
            current = session
            loaded = true
            val user = login.user.toDomain()
            _state.value = SessionState.LoggedIn(user)
            user
        }

    suspend fun end(expired: Boolean = false) = mutex.withLock { endLocked(expired) }

    /** Refreshes now, regardless of expiry. */
    suspend fun forceRefresh(): RefreshOutcome =
        mutex.withLock {
            val session = ensureLoaded() ?: return@withLock RefreshOutcome.SessionEnded
            refreshLocked(session)
        }

    override suspend fun accessToken(): String? {
        val session = mutex.withLock { ensureLoaded() }
        return if (session == null || !session.isNearExpiry(clock.now(), refreshMargin)) {
            session?.accessToken
        } else {
            mutex.withLock { proactiveRefreshLocked() }
        }
    }

    override suspend fun refreshAfterUnauthorized(failedAccessToken: String): RefreshOutcome =
        mutex.withLock {
            val latest = ensureLoaded() ?: return@withLock RefreshOutcome.SessionEnded
            if (latest.accessToken != failedAccessToken) {
                // Another caller refreshed (or logged in) while this request was in flight.
                return@withLock RefreshOutcome.Refreshed(latest.accessToken)
            }
            refreshLocked(latest)
        }

    private suspend fun refreshLocked(session: StoredSession): RefreshOutcome =
        when (val result = authApi.refresh(session.refreshToken)) {
            is AppResult.Success -> {
                val refreshed =
                    session.copy(
                        accessToken = result.value.accessToken,
                        refreshToken = result.value.refreshToken,
                        accessTokenExpiresAtEpochMs = expiresAtEpochMs(clock, result.value.expiresIn),
                    )
                store.write(refreshed)
                current = refreshed
                RefreshOutcome.Refreshed(refreshed.accessToken)
            }

            is AppResult.Failure -> {
                if (result.error.endsSession()) {
                    endLocked(expired = true)
                    RefreshOutcome.SessionEnded
                } else {
                    RefreshOutcome.Failed(result.error)
                }
            }
        }

    /** Must hold [mutex]. Re-checks expiry: another caller may have refreshed while we waited. */
    private suspend fun proactiveRefreshLocked(): String? {
        val latest = current
        return when {
            latest == null -> {
                null
            }

            !latest.isNearExpiry(clock.now(), refreshMargin) -> {
                latest.accessToken
            }

            else -> {
                when (val outcome = refreshLocked(latest)) {
                    is RefreshOutcome.Refreshed -> outcome.accessToken

                    RefreshOutcome.SessionEnded -> null

                    // Keep going with the old token; if the server rejects it, the reactive path tries again.
                    is RefreshOutcome.Failed -> latest.accessToken
                }
            }
        }
    }

    private suspend fun endLocked(expired: Boolean) {
        store.clear()
        current = null
        loaded = true
        _state.value = SessionState.LoggedOut(expired)
    }

    /** Must hold [mutex]. */
    private suspend fun ensureLoaded(): StoredSession? {
        if (!loaded) {
            current = store.read()
            loaded = true
            _state.value = current?.let { SessionState.LoggedIn(it.user.toDomain()) } ?: SessionState.LoggedOut()
        }
        return current
    }

    companion object {
        val DEFAULT_REFRESH_MARGIN: Duration = 15.seconds
    }
}

private fun StoredSession.isNearExpiry(
    now: Instant,
    margin: Duration,
): Boolean = now >= accessTokenExpiresAt - margin

private fun expiresAtEpochMs(
    clock: Clock,
    expiresInSeconds: Long,
): Long = (clock.now() + expiresInSeconds.seconds).toEpochMilliseconds()

/** 400/401 from `/auth/refresh` mean the refresh token is unusable; anything else may be transient. */
private fun DomainError.endsSession(): Boolean = this is DomainError.SessionExpired || this is DomainError.Validation

package com.bilo.vactive.auth.data

import co.touchlab.kermit.Logger
import com.bilo.vactive.core.network.NetworkJson
import com.bilo.vactive.core.storage.SecureStorage
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * What survives an app restart: the token pair, when the access token expires, and the user (so the app can
 * show who is logged in before any network call). Stored as one encrypted value, so the rotated pair is always
 * written together.
 */
@Serializable
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAtEpochMs: Long,
    val user: UserProfileDto,
) {
    val accessTokenExpiresAt: Instant get() = Instant.fromEpochMilliseconds(accessTokenExpiresAtEpochMs)

    override fun toString(): String = "StoredSession(user=${user.id}, expiresAt=$accessTokenExpiresAt)"
}

/** Reads and writes the [StoredSession] in [SecureStorage]. Storage failures are logged, never thrown. */
class SessionStore(
    private val storage: SecureStorage,
    private val logger: Logger = Logger.withTag("SessionStore"),
) {
    suspend fun read(): StoredSession? =
        guarded("read") {
            storage.read(KEY)?.let { NetworkJson.decodeFromString(StoredSession.serializer(), it) }
        }

    suspend fun write(session: StoredSession) {
        guarded("write") { storage.write(KEY, NetworkJson.encodeToString(StoredSession.serializer(), session)) }
    }

    suspend fun clear() {
        guarded("clear") { storage.delete(KEY) }
    }

    private suspend fun <T> guarded(
        action: String,
        block: suspend () -> T,
    ): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.w { "Session $action failed: ${e::class.simpleName}" }
            null
        }

    private companion object {
        const val KEY = "session"
    }
}

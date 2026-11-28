package com.bilo.vactive.core.domain

import kotlin.time.Duration

/**
 * Every failure the data layer reports, mapped from the API's `ApiError.error` field (never from `message`),
 * from the HTTP status when the body is empty, or from a transport problem.
 */
sealed interface DomainError {
    /** Wrong username or password on login (`InvalidCredentials`). */
    data object InvalidCredentials : DomainError

    /** The server rejected the input (`ValidationFailed`, `BadRequest`, or an empty-bodied 400/415). */
    data class Validation(
        val message: String? = null,
    ) : DomainError

    /**
     * The session can't be used any more: the access token was rejected and could not be refreshed
     * (`Unauthorized`, `InvalidRefreshToken`). The user has to log in again.
     */
    data object SessionExpired : DomainError

    /** The `date` query isn't `YYYY-MM-DD` (`InvalidDate`). */
    data object InvalidDate : DomainError

    /** The `date` is outside the club's current week (`DateOutOfRange`). */
    data object DateOutOfRange : DomainError

    /** Something the request named does not exist. */
    sealed interface NotFound : DomainError {
        data object Club : NotFound

        data object Class : NotFound

        data object Booking : NotFound

        data object User : NotFound

        /** A 404 without an `ApiError` body (e.g. an unknown route). */
        data object Resource : NotFound
    }

    /** The user already holds a booking for this class (`AlreadyBooked`). */
    data object AlreadyBooked : DomainError

    /** The user is already on this class's waitlist (`AlreadyWaitlisted`). */
    data object AlreadyWaitlisted : DomainError

    /** The class has started or finished (`ClassInPast`). */
    data object ClassInPast : DomainError

    /** Still rate limited after the retries ran out (`RateLimited`); [retryAfter] from the header. */
    data class RateLimited(
        val retryAfter: Duration? = null,
    ) : DomainError

    /** A 5xx that survived the retries (`InternalServerError`, chaos). */
    data class Server(
        val requestId: String? = null,
    ) : DomainError

    /** No connection, DNS failure, connection reset. */
    data object Network : DomainError

    /** The request or socket timed out. */
    data object Timeout : DomainError

    /** Anything else: an unrecognised `error`, an unexpected status, or a response we could not parse. */
    data class Unknown(
        val status: Int? = null,
        val error: String? = null,
    ) : DomainError
}

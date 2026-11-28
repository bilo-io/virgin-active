package com.bilo.vactive.core.network

import com.bilo.vactive.core.domain.DomainError
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Maps an error response to a [DomainError]: by `ApiError.error` first, by HTTP status when the body is
 * empty or the `error` is one we don't know (an unknown route answers `404` with no body; a missing
 * `Content-Type` gets an empty `415`).
 */
fun mapApiError(
    status: Int,
    body: ApiErrorDto?,
    retryAfter: Duration? = null,
): DomainError =
    when (val error = body?.error) {
        "ValidationFailed", "BadRequest" -> DomainError.Validation(body.message)
        "RateLimited" -> DomainError.RateLimited(retryAfter)
        "InternalServerError" -> DomainError.Server(body.requestId)
        else -> errorsWithoutDetails[error] ?: mapStatus(status, body, retryAfter)
    }

/** `ApiError.error` values that map to a fixed [DomainError]. */
private val errorsWithoutDetails: Map<String, DomainError> =
    mapOf(
        "InvalidCredentials" to DomainError.InvalidCredentials,
        "Unauthorized" to DomainError.SessionExpired,
        "InvalidRefreshToken" to DomainError.SessionExpired,
        "InvalidDate" to DomainError.InvalidDate,
        "DateOutOfRange" to DomainError.DateOutOfRange,
        "ClubNotFound" to DomainError.NotFound.Club,
        "ClassNotFound" to DomainError.NotFound.Class,
        "BookingNotFound" to DomainError.NotFound.Booking,
        "UserNotFound" to DomainError.NotFound.User,
        "AlreadyBooked" to DomainError.AlreadyBooked,
        "AlreadyWaitlisted" to DomainError.AlreadyWaitlisted,
        "ClassInPast" to DomainError.ClassInPast,
    )

@Suppress("MagicNumber") // HTTP status codes
private fun mapStatus(
    status: Int,
    body: ApiErrorDto?,
    retryAfter: Duration?,
): DomainError =
    when (status) {
        400, 415 -> DomainError.Validation(body?.message)
        401 -> DomainError.SessionExpired
        404 -> DomainError.NotFound.Resource
        429 -> DomainError.RateLimited(retryAfter)
        in 500..599 -> DomainError.Server(body?.requestId)
        else -> DomainError.Unknown(status, body?.error)
    }

/** Reads the error body leniently (empty or non-JSON bodies are fine) and maps it. */
suspend fun HttpResponse.toDomainError(): DomainError {
    val text =
        try {
            bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") _: Exception,
        ) {
            ""
        }
    val body = parseApiError(text)
    val retryAfter = headers[HttpHeaders.RetryAfter]?.trim()?.toLongOrNull()?.seconds
    return mapApiError(status.value, body?.copy(requestId = body.requestId ?: requestId), retryAfter)
}

/** `null` for an empty or unparseable body. */
fun parseApiError(text: String?): ApiErrorDto? {
    if (text.isNullOrBlank()) return null
    return try {
        NetworkJson.decodeFromString(ApiErrorDto.serializer(), text)
    } catch (_: IllegalArgumentException) {
        null
    }
}

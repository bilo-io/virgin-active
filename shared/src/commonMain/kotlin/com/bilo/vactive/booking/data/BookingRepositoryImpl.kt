package com.bilo.vactive.booking.data

import com.bilo.vactive.booking.domain.BookingRepository
import com.bilo.vactive.booking.domain.BookingResult
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.network.apiCall
import com.bilo.vactive.core.network.retryAttempt
import com.bilo.vactive.core.network.toDomainError
import com.bilo.vactive.core.network.unitOrError
import com.bilo.vactive.timetable.data.toDomain
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.appendPathSegments
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

/**
 * Booking is a non-idempotent POST that the client still retries (chaos `500`s, timeouts). If an attempt
 * reached the server but its response was lost, the retry answers `409 AlreadyBooked`/`AlreadyWaitlisted`;
 * on a retried attempt that means *our* booking landed, so it is mapped to success.
 */
class BookingRepositoryImpl(
    private val client: HttpClient,
) : BookingRepository {
    override suspend fun book(
        clubId: String,
        classId: String,
    ): AppResult<BookingResult> =
        apiCall(
            execute = { client.post { bookingsUrl(clubId, classId) } },
            handle = { response -> response.toBookingResult() },
        )

    override suspend fun cancel(
        clubId: String,
        classId: String,
    ): AppResult<Unit> =
        apiCall(
            execute = { client.delete { bookingsUrl(clubId, classId) } },
            handle = { response -> response.unitOrError() },
        )

    private suspend fun HttpResponse.toBookingResult(): AppResult<BookingResult> {
        if (status.isSuccess()) return AppResult.Success(bookingBodyOrEmpty().toDomain(status))
        val error = toDomainError()
        val retried = retryAttempt > 0
        return when {
            retried && error == DomainError.AlreadyBooked -> {
                AppResult.Success(BookingResult.Booked(bookingId = null, session = null))
            }

            retried && error == DomainError.AlreadyWaitlisted -> {
                AppResult.Success(BookingResult.Waitlisted(position = null, bookingId = null, session = null))
            }

            else -> {
                AppResult.Failure(error)
            }
        }
    }
}

/**
 * The booking already happened once we have a 2xx, so an unreadable body must not turn it into a failure:
 * fall back to an empty response (the result is then decided by the status code alone).
 */
private suspend fun HttpResponse.bookingBodyOrEmpty(): BookingResponseDto =
    try {
        body<BookingResponseDto>()
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") _: Exception,
    ) {
        BookingResponseDto()
    }

/** `202` or `status: "waitlisted"` → waitlisted; otherwise booked. */
fun BookingResponseDto.toDomain(status: HttpStatusCode): BookingResult {
    val session = classInstance?.toDomain()
    return if (status == HttpStatusCode.Accepted || this.status == "waitlisted") {
        BookingResult.Waitlisted(position = waitlistPosition, bookingId = bookingId, session = session)
    } else {
        BookingResult.Booked(bookingId = bookingId, session = session)
    }
}

/** `classId` contains `::`; `appendPathSegments` percent-encodes it, which the server accepts. */
private fun HttpRequestBuilder.bookingsUrl(
    clubId: String,
    classId: String,
) {
    url { appendPathSegments("clubs", clubId, "classes", classId, "bookings") }
}

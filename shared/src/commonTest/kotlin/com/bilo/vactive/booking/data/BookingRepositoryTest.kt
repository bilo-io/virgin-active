package com.bilo.vactive.booking.data

import com.bilo.vactive.booking.domain.BookingResult
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.BookingFixtures
import com.bilo.vactive.testing.BookingFixtures.CLASS_ID
import com.bilo.vactive.testing.BookingFixtures.CLUB_ID
import com.bilo.vactive.testing.TestApi
import com.bilo.vactive.testing.respondEmpty
import com.bilo.vactive.testing.respondError
import com.bilo.vactive.testing.respondJson
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.decodeURLPart
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration

class BookingRepositoryTest {
    private val bookingsPath = "/clubs/$CLUB_ID/classes/$CLASS_ID/bookings"

    private fun api(bookings: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        TestApi { request ->
            when (request.url.encodedPath) {
                "/auth/login" -> respondJson(AuthFixtures.loginJson())
                else -> bookings(request)
            }
        }

    private suspend fun TestApi.bookingRequests() =
        requests().filter { it.url.encodedPath.decodeURLPart() == bookingsPath }

    @Test
    fun `201 is Booked with the updated class, and the classId path survives encoding`() =
        runTest {
            val api = api { respondJson(BookingFixtures.bookedJson, HttpStatusCode.Created) }
            api.loginAvid()
            val result = api.bookingRepository.book(CLUB_ID, CLASS_ID)

            val booked = assertIs<BookingResult.Booked>((result as AppResult.Success).value)
            assertEquals("c8771da0-booked", booked.bookingId)
            assertEquals(CLASS_ID, booked.session?.id)
            val request = api.bookingRequests().single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("Bearer access-1", request.headers["Authorization"])
        }

    @Test
    fun `202 is Waitlisted with the position`() =
        runTest {
            val api = api { respondJson(BookingFixtures.waitlistedJson(position = 3), HttpStatusCode.Accepted) }
            api.loginAvid()
            val result = (api.bookingRepository.book(CLUB_ID, CLASS_ID) as AppResult.Success).value
            val waitlisted = assertIs<BookingResult.Waitlisted>(result)
            assertEquals(3, waitlisted.position)
            assertEquals(3, waitlisted.session?.waitlistCount)
        }

    @Test
    fun `a 2xx with an unreadable body is still a booking, decided by status`() =
        runTest {
            val api = api { respondJson("<html>", HttpStatusCode.Accepted) }
            api.loginAvid()
            val result = (api.bookingRepository.book(CLUB_ID, CLASS_ID) as AppResult.Success).value
            assertEquals(BookingResult.Waitlisted(position = null, bookingId = null, session = null), result)
        }

    @Test
    fun `409 AlreadyBooked after a retried 500 is success`() =
        runTest {
            var calls = 0
            val api =
                api {
                    calls++
                    if (calls == 1) {
                        respondError(HttpStatusCode.InternalServerError, "InternalServerError")
                    } else {
                        respondError(HttpStatusCode.Conflict, "AlreadyBooked")
                    }
                }
            api.loginAvid()
            val result = api.bookingRepository.book(CLUB_ID, CLASS_ID)
            assertEquals(AppResult.Success(BookingResult.Booked(null, null)), result)
            assertEquals(2, api.bookingRequests().size)
        }

    @Test
    fun `409 AlreadyWaitlisted after a retry is a waitlist success`() =
        runTest {
            var calls = 0
            val api =
                api {
                    calls++
                    if (calls == 1) {
                        respondError(HttpStatusCode.InternalServerError, "InternalServerError")
                    } else {
                        respondError(HttpStatusCode.Conflict, "AlreadyWaitlisted")
                    }
                }
            api.loginAvid()
            val result = (api.bookingRepository.book(CLUB_ID, CLASS_ID) as AppResult.Success).value
            assertNull(assertIs<BookingResult.Waitlisted>(result).position)
        }

    @Test
    fun `409 on the first attempt is a real AlreadyBooked error`() =
        runTest {
            val api = api { respondError(HttpStatusCode.Conflict, "AlreadyBooked") }
            api.loginAvid()
            assertEquals(AppResult.Failure(DomainError.AlreadyBooked), api.bookingRepository.book(CLUB_ID, CLASS_ID))
        }

    @Test
    fun `422 ClassInPast and 404s map to domain errors`() =
        runTest {
            var answer: Pair<HttpStatusCode, String> = HttpStatusCode.UnprocessableEntity to "ClassInPast"
            val api = api { respondError(answer.first, answer.second) }
            api.loginAvid()
            assertEquals(AppResult.Failure(DomainError.ClassInPast), api.bookingRepository.book(CLUB_ID, CLASS_ID))
            answer = HttpStatusCode.NotFound to "ClassNotFound"
            assertEquals(AppResult.Failure(DomainError.NotFound.Class), api.bookingRepository.book(CLUB_ID, CLASS_ID))
            answer = HttpStatusCode.NotFound to "ClubNotFound"
            assertEquals(AppResult.Failure(DomainError.NotFound.Club), api.bookingRepository.book(CLUB_ID, CLASS_ID))
        }

    @Test
    fun `cancel is 204, or BookingNotFound`() =
        runTest {
            var empty = true
            val api =
                api { request ->
                    assertEquals(HttpMethod.Delete, request.method)
                    if (empty) {
                        respondEmpty(
                            HttpStatusCode.NoContent,
                        )
                    } else {
                        respondError(HttpStatusCode.NotFound, "BookingNotFound")
                    }
                }
            api.loginAvid()
            assertEquals(AppResult.Success(Unit), api.bookingRepository.cancel(CLUB_ID, CLASS_ID))
            empty = false
            assertEquals(
                AppResult.Failure(DomainError.NotFound.Booking),
                api.bookingRepository.cancel(CLUB_ID, CLASS_ID),
            )
        }

    @Test
    fun `timeouts become Timeout after retries`() =
        runTest {
            val api =
                TestApi(
                    retryPolicy =
                        com.bilo.vactive.core.network
                            .RetryPolicy(maxRetries = 1, jitter = Duration.ZERO),
                ) { request ->
                    if (request.url.encodedPath == "/auth/login") {
                        respondJson(AuthFixtures.loginJson())
                    } else {
                        throw io.ktor.client.plugins
                            .HttpRequestTimeoutException(request.url.toString(), 15_000)
                    }
                }
            api.loginAvid()
            assertEquals(AppResult.Failure(DomainError.Timeout), api.bookingRepository.book(CLUB_ID, CLASS_ID))
            assertEquals(2, api.bookingRequests().size)
        }
}

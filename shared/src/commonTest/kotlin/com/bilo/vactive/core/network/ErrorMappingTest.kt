package com.bilo.vactive.core.network

import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.TestApi
import com.bilo.vactive.testing.respondEmpty
import com.bilo.vactive.testing.respondError
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class ErrorMappingTest {
    private fun body(error: String) = parseApiError(AuthFixtures.errorJson(error))

    @Test
    fun `maps every observed error value`() {
        val expected =
            mapOf(
                "BadRequest" to (400 to DomainError.Validation("message for BadRequest")),
                "ValidationFailed" to (400 to DomainError.Validation("message for ValidationFailed")),
                "InvalidCredentials" to (401 to DomainError.InvalidCredentials),
                "InvalidRefreshToken" to (401 to DomainError.SessionExpired),
                "Unauthorized" to (401 to DomainError.SessionExpired),
                "InvalidDate" to (400 to DomainError.InvalidDate),
                "DateOutOfRange" to (400 to DomainError.DateOutOfRange),
                "ClubNotFound" to (404 to DomainError.NotFound.Club),
                "ClassNotFound" to (404 to DomainError.NotFound.Class),
                "BookingNotFound" to (404 to DomainError.NotFound.Booking),
                "UserNotFound" to (404 to DomainError.NotFound.User),
                "AlreadyBooked" to (409 to DomainError.AlreadyBooked),
                "AlreadyWaitlisted" to (409 to DomainError.AlreadyWaitlisted),
                "ClassInPast" to (422 to DomainError.ClassInPast),
                "RateLimited" to (429 to DomainError.RateLimited(1.seconds)),
                "InternalServerError" to (500 to DomainError.Server("req-123")),
            )
        expected.forEach { (error, statusAndDomain) ->
            val (status, domain) = statusAndDomain
            assertEquals(domain, mapApiError(status, body(error), retryAfter = 1.seconds), error)
        }
    }

    @Test
    fun `falls back to the status for empty bodies and unknown error values`() {
        assertEquals(DomainError.NotFound.Resource, mapApiError(404, null))
        assertEquals(DomainError.Validation(null), mapApiError(415, null))
        assertEquals(DomainError.SessionExpired, mapApiError(401, null))
        assertEquals(DomainError.RateLimited(null), mapApiError(429, null))
        assertEquals(DomainError.Server(null), mapApiError(503, null))
        assertEquals(DomainError.Unknown(418, "Teapot"), mapApiError(418, body("Teapot")))
        assertEquals(DomainError.Unknown(409, null), mapApiError(409, null))
    }

    @Test
    fun `parseApiError tolerates empty and non-JSON bodies`() {
        assertEquals(null, parseApiError(""))
        assertEquals(null, parseApiError("<html>oops</html>"))
        assertEquals("VALIDATION", parseApiError(AuthFixtures.errorJson("ValidationFailed", code = "VALIDATION"))?.code)
    }

    @Test
    fun `an empty 404 from an unknown route maps to NotFound`() =
        runTest {
            val api = TestApi(retryPolicy = RetryPolicy.None) { respondEmpty(HttpStatusCode.NotFound) }
            assertEquals(AppResult.Failure(DomainError.NotFound.Resource), api.homeRepository.manifest())
        }

    @Test
    fun `an empty 415 maps to Validation`() =
        runTest {
            val api = TestApi(retryPolicy = RetryPolicy.None) { respondEmpty(HttpStatusCode.UnsupportedMediaType) }
            assertEquals(AppResult.Failure(DomainError.Validation(null)), api.authRepository.login("a", "b"))
        }

    @Test
    fun `429 carries Retry-After once retries are exhausted`() =
        runTest {
            val api =
                TestApi(retryPolicy = RetryPolicy.None) {
                    respondError(HttpStatusCode.TooManyRequests, "RateLimited", HttpHeaders.RetryAfter to "1")
                }
            assertEquals(AppResult.Failure(DomainError.RateLimited(1.seconds)), api.homeRepository.manifest())
        }

    @Test
    fun `a 200 with an undecodable body is Unknown, not a crash`() =
        runTest {
            val api = TestApi { respond("not json", HttpStatusCode.OK) }
            val result = api.homeRepository.manifest()
            assertEquals(true, (result as AppResult.Failure).error is DomainError.Unknown)
        }
}

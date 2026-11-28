package com.bilo.vactive.core.network

import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.testing.HomeFixtures
import com.bilo.vactive.testing.TestApi
import com.bilo.vactive.testing.respondError
import com.bilo.vactive.testing.respondJson
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class RetryTest {
    private val policy = RetryPolicy(maxRetries = 3, baseDelay = 500.milliseconds, jitter = Duration.ZERO)

    @Test
    fun `500, 500, 200 succeeds with exponential backoff`() =
        runTest {
            var calls = 0
            val api =
                TestApi(retryPolicy = policy) {
                    calls++
                    if (calls <= 2) {
                        respondError(HttpStatusCode.InternalServerError, "InternalServerError")
                    } else {
                        respondJson(HomeFixtures.AVID_RUNNER_MANIFEST_JSON)
                    }
                }
            assertIs<AppResult.Success<*>>(api.homeRepository.manifest())
            assertEquals(3, calls)
            assertEquals(listOf(500L, 1000L), api.delays)
        }

    @Test
    fun `429 waits at least Retry-After`() =
        runTest {
            var calls = 0
            val api =
                TestApi(retryPolicy = policy.copy(baseDelay = 100.milliseconds)) {
                    calls++
                    if (calls == 1) {
                        respondError(HttpStatusCode.TooManyRequests, "RateLimited", HttpHeaders.RetryAfter to "2")
                    } else {
                        respondJson(HomeFixtures.AVID_RUNNER_MANIFEST_JSON)
                    }
                }
            assertIs<AppResult.Success<*>>(api.homeRepository.manifest())
            assertEquals(listOf(2000L), api.delays)
        }

    @Test
    fun `gives up after max retries with the last error`() =
        runTest {
            var calls = 0
            val api =
                TestApi(retryPolicy = policy) {
                    calls++
                    respondError(HttpStatusCode.InternalServerError, "InternalServerError")
                }
            assertEquals(AppResult.Failure(DomainError.Server("req-123")), api.homeRepository.manifest())
            assertEquals(1 + policy.maxRetries, calls)
        }

    @Test
    fun `retries IO errors and maps a persistent one to Network`() =
        runTest {
            var calls = 0
            val api =
                TestApi(retryPolicy = policy) {
                    calls++
                    throw IOException("connection reset")
                }
            assertEquals(AppResult.Failure(DomainError.Network), api.homeRepository.manifest())
            assertEquals(4, calls)
        }

    @Test
    fun `does not retry client errors`() =
        runTest {
            var calls = 0
            val api =
                TestApi(retryPolicy = policy) {
                    calls++
                    respondError(HttpStatusCode.NotFound, "ClubNotFound")
                }
            assertEquals(AppResult.Failure(DomainError.NotFound.Club), api.timetableRepository.timetable("nope"))
            assertEquals(1, calls)
        }

    @Test
    fun `backoff is capped and jittered within bounds`() {
        val jittered =
            RetryPolicy(baseDelay = 1.seconds, maxDelay = 3.seconds, jitter = 200.milliseconds, random = Random(7))
        assertTrue(jittered.backoff(1) in 1.seconds..1.2.seconds)
        assertTrue(jittered.backoff(2) in 2.seconds..2.2.seconds)
        assertTrue(jittered.backoff(5) in 3.seconds..3.2.seconds)
    }
}

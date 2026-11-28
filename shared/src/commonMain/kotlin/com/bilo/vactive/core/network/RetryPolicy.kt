package com.bilo.vactive.core.network

import io.ktor.http.HttpStatusCode
import kotlin.math.pow
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * How the client retries chaos `500`s, `429`s and transport failures (IO errors, timeouts).
 *
 * Delay for retry *n* (1-based) = `min(baseDelay * 2^(n-1), maxDelay) + random(0..jitter)`, and never less
 * than the server's `Retry-After`.
 *
 * POSTs are retried too: a booking whose response was lost comes back as `409 AlreadyBooked` /
 * `AlreadyWaitlisted` on the retry, which the booking repository treats as success.
 */
data class RetryPolicy(
    val maxRetries: Int = 3,
    val baseDelay: Duration = 500.milliseconds,
    val maxDelay: Duration = 8.seconds,
    val jitter: Duration = 250.milliseconds,
    val retryStatuses: Set<Int> = DEFAULT_RETRY_STATUSES,
    val random: Random = Random.Default,
) {
    init {
        require(maxRetries >= 0) { "maxRetries must be >= 0" }
    }

    /** Backoff before retry [retry] (1-based), before `Retry-After` is applied. */
    fun backoff(retry: Int): Duration {
        val exponential = baseDelay * 2.0.pow(retry - 1)
        val capped = if (exponential > maxDelay) maxDelay else exponential
        val jitterMs = jitter.inWholeMilliseconds
        return capped + (if (jitterMs > 0) random.nextLong(jitterMs + 1) else 0L).milliseconds
    }

    companion object {
        /** No retries, for tests that want to see a single failure. */
        val None: RetryPolicy = RetryPolicy(maxRetries = 0)

        /** 429 Too Many Requests and the transient 5xx family (the mock's chaos sends 500). */
        val DEFAULT_RETRY_STATUSES: Set<Int> =
            setOf(
                HttpStatusCode.TooManyRequests.value,
                HttpStatusCode.InternalServerError.value,
                HttpStatusCode.BadGateway.value,
                HttpStatusCode.ServiceUnavailable.value,
                HttpStatusCode.GatewayTimeout.value,
            )
    }
}

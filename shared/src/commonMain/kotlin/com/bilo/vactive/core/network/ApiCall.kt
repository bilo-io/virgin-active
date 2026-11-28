package com.bilo.vactive.core.network

import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import io.ktor.util.AttributeKey
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/** Set by the retry plugin on every re-sent request: 1 for the first retry, 2 for the second… */
val RetryAttemptKey: AttributeKey<Int> = AttributeKey("VActiveRetryAttempt")

/** How many times this response's request had been retried (0 = first attempt). */
val HttpResponse.retryAttempt: Int get() = call.request.attributes.getOrNull(RetryAttemptKey) ?: 0

/**
 * Runs [execute] and turns its response into an [AppResult] with [handle]. Never throws (except
 * cancellation): transport errors, timeouts and undecodable bodies all become [DomainError]s.
 */
suspend fun <T> apiCall(
    execute: suspend () -> HttpResponse,
    handle: suspend (HttpResponse) -> AppResult<T>,
): AppResult<T> =
    try {
        handle(execute())
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") e: Exception,
    ) {
        AppResult.Failure(e.toDomainError())
    }

/** The usual [apiCall]: decode a 2xx body as [T], map anything else with [toDomainError]. */
suspend inline fun <reified T> apiCall(noinline execute: suspend () -> HttpResponse): AppResult<T> =
    apiCall(execute) { response -> response.bodyOrError<T>() }

suspend inline fun <reified T> HttpResponse.bodyOrError(): AppResult<T> =
    if (status.isSuccess()) AppResult.Success(body<T>()) else AppResult.Failure(toDomainError())

/** For responses without a body (`204`). */
suspend fun HttpResponse.unitOrError(): AppResult<Unit> =
    if (status.isSuccess()) AppResult.Success(Unit) else AppResult.Failure(toDomainError())

fun Throwable.toDomainError(): DomainError =
    when (this) {
        is TokenRefreshException -> error
        is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException -> DomainError.Timeout
        is IOException -> DomainError.Network
        else -> DomainError.Unknown(error = this::class.simpleName)
    }

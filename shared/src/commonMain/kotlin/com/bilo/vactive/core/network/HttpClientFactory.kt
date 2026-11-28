package com.bilo.vactive.core.network

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.HttpHeaders
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import io.ktor.client.plugins.logging.Logger as KtorLogger

/** Tunables for [createHttpClient]. Defaults suit the mock's chaos (0.5-3.5 s latency, 15 % `500`s). */
data class HttpClientSettings(
    val baseUrl: String,
    val retryPolicy: RetryPolicy = RetryPolicy(),
    /** Per attempt. Above the 3.5 s chaos latency with plenty of room. */
    val requestTimeout: Duration = 15.seconds,
    val connectTimeout: Duration = 10.seconds,
    val json: Json = NetworkJson,
    val logger: Logger = Logger.withTag("VActiveHttp"),
    /** How retries wait. Tests swap it to record delays without sleeping. */
    val delay: suspend (millis: Long) -> Unit = { kotlinx.coroutines.delay(it) },
)

/**
 * Builds the app's Ktor client: JSON, timeouts, `X-Request-ID`, retry with backoff, logging without secrets,
 * and (when [tokenProvider] is given) bearer auth with proactive and reactive refresh.
 *
 * The app uses two: a public one for `/auth/...` (no [tokenProvider], so refresh can't recurse into itself)
 * and an authorised one for everything else.
 */
fun createHttpClient(
    engine: HttpClientEngine,
    settings: HttpClientSettings,
    tokenProvider: TokenProvider? = null,
): HttpClient =
    HttpClient(engine) {
        expectSuccess = false

        install(ContentNegotiation) { json(settings.json) }

        install(HttpTimeout) {
            requestTimeoutMillis = settings.requestTimeout.inWholeMilliseconds
            socketTimeoutMillis = settings.requestTimeout.inWholeMilliseconds
            connectTimeoutMillis = settings.connectTimeout.inWholeMilliseconds
        }

        install(RequestId)

        val policy = settings.retryPolicy
        install(HttpRequestRetry) {
            retryIf(policy.maxRetries) { _, response -> response.status.value in policy.retryStatuses }
            // IO errors and timeouts (all IOExceptions in Ktor 3). Not TokenRefreshException or cancellation.
            retryOnExceptionIf(policy.maxRetries) { _, cause -> cause is IOException }
            delayMillis(respectRetryAfterHeader = true) { retry -> policy.backoff(retry).inWholeMilliseconds }
            delay { settings.delay(it) }
            modifyRequest { request -> request.attributes.put(RetryAttemptKey, retryCount) }
        }

        if (tokenProvider != null) {
            install(BearerAuth) { this.tokenProvider = tokenProvider }
        }

        install(ErrorLogging) { logger = settings.logger }

        install(Logging) {
            // INFO: method, URL and status only. Never HEADERS/BODY: they carry tokens and passwords.
            level = LogLevel.INFO
            logger = KermitKtorLogger(settings.logger)
            sanitizeHeader { it == HttpHeaders.Authorization }
        }

        defaultRequest {
            url(settings.baseUrl.trimEnd('/') + "/")
        }
    }

private class KermitKtorLogger(
    private val logger: Logger,
) : KtorLogger {
    override fun log(message: String) = logger.d { message }
}

class ErrorLoggingConfig {
    var logger: Logger = Logger.withTag("VActiveHttp")
}

/** Logs every failed attempt (non-2xx or exception) with its `X-Request-ID`, so failures can be traced. */
private val ErrorLogging =
    createClientPlugin("VActiveErrorLogging", ::ErrorLoggingConfig) {
        val logger = pluginConfig.logger
        on(Send) { request ->
            val requestId = request.requestId
            val target = "${request.method.value} ${request.url.encodedPath}"
            try {
                proceed(request).also { call ->
                    val status = call.response.status
                    if (!status.isSuccess()) logger.w { "$target -> ${status.value} (X-Request-ID $requestId)" }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Throwable,
            ) {
                logger.w { "$target failed: ${e::class.simpleName} (X-Request-ID $requestId)" }
                throw e
            }
        }
    }

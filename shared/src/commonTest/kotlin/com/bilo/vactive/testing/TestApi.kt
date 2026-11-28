package com.bilo.vactive.testing

import com.bilo.vactive.auth.data.AuthApi
import com.bilo.vactive.auth.data.AuthRepositoryImpl
import com.bilo.vactive.auth.data.AuthSession
import com.bilo.vactive.auth.data.ProfileRepositoryImpl
import com.bilo.vactive.auth.data.SessionStore
import com.bilo.vactive.booking.data.BookingRepositoryImpl
import com.bilo.vactive.core.network.HttpClientSettings
import com.bilo.vactive.core.network.RetryPolicy
import com.bilo.vactive.core.network.createHttpClient
import com.bilo.vactive.core.storage.InMemorySecureStorage
import com.bilo.vactive.home.data.HomeRepositoryImpl
import com.bilo.vactive.timetable.data.TimetableRepositoryImpl
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration

/**
 * The real data stack (clients, session, repositories) over a Ktor [MockEngine] answering with [handler].
 * Retries don't sleep: their delays are recorded in [delays].
 */
class TestApi(
    val clock: FixedClock = FixedClock(),
    retryPolicy: RetryPolicy = RetryPolicy(jitter = Duration.ZERO),
    val storage: InMemorySecureStorage = InMemorySecureStorage(),
    handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
) {
    private val lock = Mutex()
    private val recorded = mutableListOf<HttpRequestData>()

    val delays = mutableListOf<Long>()

    val engine =
        MockEngine { request ->
            lock.withLock { recorded += request }
            handler(request)
        }

    private val settings =
        HttpClientSettings(baseUrl = BASE_URL, retryPolicy = retryPolicy, delay = { delays += it })

    val publicClient = createHttpClient(engine, settings)
    val sessionStore = SessionStore(storage)
    val authApi = AuthApi(publicClient)
    val session = AuthSession(sessionStore, authApi, clock)
    val client = createHttpClient(engine, settings, tokenProvider = session)

    val authRepository = AuthRepositoryImpl(authApi, session)
    val profileRepository = ProfileRepositoryImpl(client)
    val homeRepository = HomeRepositoryImpl(client)
    val timetableRepository = TimetableRepositoryImpl(client)
    val bookingRepository = BookingRepositoryImpl(client)

    /** Every request the engine received, in order. */
    suspend fun requests(): List<HttpRequestData> = lock.withLock { recorded.toList() }

    suspend fun requestsTo(path: String): List<HttpRequestData> = requests().filter { it.url.encodedPath == path }

    /** Logs in through the real repository (the handler must answer `/auth/login`). */
    suspend fun loginAvid() = authRepository.login(AuthFixtures.AVID_USERNAME, AuthFixtures.PASSWORD)

    companion object {
        const val BASE_URL = "http://localhost:8080"
    }
}

fun MockRequestHandleScope.respondJson(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
    vararg extraHeaders: Pair<String, String>,
): HttpResponseData =
    respond(
        content = body,
        status = status,
        headers =
            headersOf(
                HttpHeaders.ContentType to listOf("application/json"),
                *extraHeaders
                    .map {
                        it.first to
                            listOf(it.second)
                    }.toTypedArray(),
            ),
    )

fun MockRequestHandleScope.respondError(
    status: HttpStatusCode,
    error: String,
    vararg extraHeaders: Pair<String, String>,
): HttpResponseData = respondJson(AuthFixtures.errorJson(error), status, *extraHeaders)

fun MockRequestHandleScope.respondEmpty(status: HttpStatusCode): HttpResponseData = respond("", status)

val HttpRequestData.bearer: String? get() = headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")

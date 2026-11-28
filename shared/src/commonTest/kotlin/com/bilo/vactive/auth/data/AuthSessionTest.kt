package com.bilo.vactive.auth.data

import app.cash.turbine.test
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.network.RefreshOutcome
import com.bilo.vactive.core.network.RetryPolicy
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.HomeFixtures
import com.bilo.vactive.testing.TestApi
import com.bilo.vactive.testing.bearer
import com.bilo.vactive.testing.respondError
import com.bilo.vactive.testing.respondJson
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class AuthSessionTest {
    /**
     * A tiny auth server: login issues `access-1`/`refresh-1`; each refresh rotates to `access-N`/`refresh-N`;
     * protected routes accept only the newest access token.
     */
    private class FakeAuthServer(
        var refreshFails: HttpStatusCode? = null,
    ) {
        private val lock = Mutex()
        private var issued = 1
        private var accepted: String? = "access-1"
        var refreshCalls = 0
        var gate: CompletableDeferred<Unit>? = null

        suspend fun handle(
            scope: MockRequestHandleScope,
            request: HttpRequestData,
        ): HttpResponseData =
            with(scope) {
                when (request.url.encodedPath) {
                    "/auth/login" -> {
                        lock.withLock { accepted = "access-1" }
                        respondJson(AuthFixtures.loginJson())
                    }

                    "/auth/refresh" -> {
                        refresh()
                    }

                    else -> {
                        gate?.await()
                        if (request.bearer == lock.withLock { accepted }) {
                            respondJson(HomeFixtures.AVID_RUNNER_MANIFEST_JSON)
                        } else {
                            respondError(HttpStatusCode.Unauthorized, "Unauthorized")
                        }
                    }
                }
            }

        private suspend fun MockRequestHandleScope.refresh(): HttpResponseData {
            val failure = refreshFails
            val next =
                lock.withLock {
                    refreshCalls++
                    if (failure == null) {
                        issued++
                        accepted = "access-$issued"
                    }
                    issued
                }
            return when (failure) {
                null -> respondJson(AuthFixtures.refreshJson("access-$next", "refresh-$next"))
                HttpStatusCode.Unauthorized -> respondError(failure, "InvalidRefreshToken")
                else -> respondError(failure, "InternalServerError")
            }
        }

        /** The server stops accepting the current access token (as if it expired); a refresh fixes it. */
        suspend fun expireAccessToken() = lock.withLock { accepted = null }
    }

    private fun newApi(
        server: FakeAuthServer,
        retry: RetryPolicy = RetryPolicy.None,
    ) = TestApi(retryPolicy = retry) { server.handle(this, it) }

    @Test
    fun `login attaches the token up front`() =
        runTest {
            val server = FakeAuthServer()
            val api = newApi(server)
            api.loginAvid()
            assertIs<AppResult.Success<*>>(api.homeRepository.manifest())
            assertEquals("access-1", api.requestsTo("/home/manifest").single().bearer)
            assertEquals(0, server.refreshCalls)
        }

    @Test
    fun `401 refreshes once and replays the request`() =
        runTest {
            val server = FakeAuthServer()
            val api = newApi(server)
            api.loginAvid()
            server.expireAccessToken()
            assertIs<AppResult.Success<*>>(api.homeRepository.manifest())
            assertEquals(listOf("access-1", "access-2"), api.requestsTo("/home/manifest").map { it.bearer })
            assertEquals(1, server.refreshCalls)
            val stored = api.sessionStore.read()!!
            assertEquals("access-2", stored.accessToken)
            assertEquals("refresh-2", stored.refreshToken)
        }

    @Test
    fun `concurrent 401s trigger exactly one refresh`() =
        runTest {
            val server = FakeAuthServer()
            val api = newApi(server)
            api.loginAvid()
            val gate = CompletableDeferred<Unit>()
            server.gate = gate
            server.expireAccessToken() // everyone sends access-1 and gets 401

            val calls = List(5) { async { api.homeRepository.manifest() } }
            // Let all five reach the server before any answer arrives.
            while (api.requestsTo("/home/manifest").size < 5) kotlinx.coroutines.yield()
            gate.complete(Unit)
            val results = calls.awaitAll()

            assertTrue(results.all { it is AppResult.Success })
            assertEquals(1, server.refreshCalls)
            val retried = api.requestsTo("/home/manifest").drop(5)
            assertEquals(5, retried.size)
            assertTrue(retried.all { it.bearer == "access-2" })
        }

    @Test
    fun `a second caller with the already-replaced token gets the new one without a refresh`() =
        runTest {
            val server = FakeAuthServer()
            val api = newApi(server)
            api.loginAvid()
            assertEquals(RefreshOutcome.Refreshed("access-2"), api.session.refreshAfterUnauthorized("access-1"))
            assertEquals(RefreshOutcome.Refreshed("access-2"), api.session.refreshAfterUnauthorized("access-1"))
            assertEquals(1, server.refreshCalls)
        }

    @Test
    fun `rejected refresh ends the session, clears the store and reports SessionExpired`() =
        runTest {
            val server = FakeAuthServer(refreshFails = HttpStatusCode.Unauthorized)
            val api = newApi(server)
            api.session.state.test {
                assertEquals(SessionState.Unknown, awaitItem())
                api.loginAvid()
                assertIs<SessionState.LoggedIn>(awaitItem())
                server.expireAccessToken()

                assertEquals(AppResult.Failure(DomainError.SessionExpired), api.homeRepository.manifest())
                assertEquals(SessionState.LoggedOut(expired = true), awaitItem())
            }
            assertNull(api.sessionStore.read())
            assertTrue(api.storage.snapshot.isEmpty())
        }

    @Test
    fun `transient refresh failure keeps the session and surfaces the error`() =
        runTest {
            val server = FakeAuthServer(refreshFails = HttpStatusCode.InternalServerError)
            val api = newApi(server)
            api.loginAvid()
            server.expireAccessToken()
            assertEquals(AppResult.Failure(DomainError.Server("req-123")), api.homeRepository.manifest())
            assertIs<SessionState.LoggedIn>(api.session.state.value)
            assertEquals("refresh-1", api.sessionStore.read()?.refreshToken)
        }

    @Test
    fun `proactive refresh within 15 s of expiry, before sending`() =
        runTest {
            val server = FakeAuthServer()
            val api = newApi(server)
            api.loginAvid() // expires at NOW + 300 s

            api.clock.now += 284.seconds // 16 s left: no refresh yet
            api.homeRepository.manifest()
            assertEquals(0, server.refreshCalls)

            api.clock.now += 2.seconds // 14 s left
            assertIs<AppResult.Success<*>>(api.homeRepository.manifest())
            assertEquals(1, server.refreshCalls)
            // Sent once, already with the new token: no 401 round trip.
            assertEquals(listOf("access-1", "access-2"), api.requestsTo("/home/manifest").map { it.bearer })
        }

    @Test
    fun `restore reads the stored session, logout clears it`() =
        runTest {
            val server = FakeAuthServer()
            val first = newApi(server)
            first.loginAvid()

            val relaunched = TestApi(storage = first.storage) { server.handle(this, it) }
            val restored = relaunched.authRepository.restoreSession()
            assertEquals(SessionState.LoggedIn(AuthFixtures.avidUser), restored)
            assertIs<AppResult.Success<*>>(relaunched.homeRepository.manifest())

            relaunched.authRepository.logout()
            assertEquals(SessionState.LoggedOut(expired = false), relaunched.session.state.value)
            assertTrue(relaunched.storage.snapshot.isEmpty())
        }

    @Test
    fun `restore with nothing stored is LoggedOut`() =
        runTest {
            val api = newApi(FakeAuthServer())
            assertEquals(SessionState.LoggedOut(), api.authRepository.restoreSession())
        }
}

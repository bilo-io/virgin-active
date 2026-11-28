package com.bilo.vactive.auth.data

import com.bilo.vactive.auth.domain.MembershipTier
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.network.NetworkJson
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.TestApi
import com.bilo.vactive.testing.respondError
import com.bilo.vactive.testing.respondJson
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthRepositoryTest {
    private fun HttpRequestData.jsonBody() = NetworkJson.parseToJsonElement((body as TextContent).text).jsonObject

    @Test
    fun `login posts credentials, stores the pair and publishes LoggedIn`() =
        runTest {
            val api =
                TestApi { request ->
                    when (request.url.encodedPath) {
                        "/auth/login" -> respondJson(AuthFixtures.loginJson(userJson = AuthFixtures.swimmerUserJson))
                        else -> respondJson(AuthFixtures.swimmerUserJson)
                    }
                }
            val manager = SessionManager(api.authRepository)
            val result = manager.login("  ${AuthFixtures.SWIMMER_USERNAME} ", AuthFixtures.PASSWORD)

            assertEquals(AppResult.Success(AuthFixtures.swimmerUser), result)
            assertEquals(MembershipTier.ESSENTIAL, AuthFixtures.swimmerUser.membershipTier)
            assertEquals(SessionState.LoggedIn(AuthFixtures.swimmerUser), manager.state.value)
            val body = api.requestsTo("/auth/login").single().jsonBody()
            assertEquals(AuthFixtures.SWIMMER_USERNAME, body["username"]?.jsonPrimitive?.content)
            assertEquals("refresh-1", api.sessionStore.read()?.refreshToken)
            assertEquals(AppResult.Success(AuthFixtures.swimmerUser), api.profileRepository.me())
        }

    @Test
    fun `invalid credentials and validation errors leave the user logged out`() =
        runTest {
            var answer = "InvalidCredentials"
            val api =
                TestApi {
                    respondError(
                        if (answer ==
                            "InvalidCredentials"
                        ) {
                            HttpStatusCode.Unauthorized
                        } else {
                            HttpStatusCode.BadRequest
                        },
                        answer,
                    )
                }
            assertEquals(AppResult.Failure(DomainError.InvalidCredentials), api.authRepository.login("x", "y"))
            answer = "ValidationFailed"
            assertEquals(
                AppResult.Failure(DomainError.Validation("message for ValidationFailed")),
                api.authRepository.login("", ""),
            )
            assertTrue(api.storage.snapshot.isEmpty())
            assertFalse(api.session.state.value is SessionState.LoggedIn)
        }

    @Test
    fun `explicit refresh rotates the stored pair`() =
        runTest {
            val api =
                TestApi { request ->
                    when (request.url.encodedPath) {
                        "/auth/login" -> respondJson(AuthFixtures.loginJson())
                        else -> respondJson(AuthFixtures.refreshJson("access-9", "refresh-9"))
                    }
                }
            api.loginAvid()
            assertEquals(AppResult.Success(Unit), api.authRepository.refresh())
            val sent = api.requestsTo("/auth/refresh").single().jsonBody()
            assertEquals("refresh-1", sent["refreshToken"]?.jsonPrimitive?.content)
            assertEquals("refresh-9", api.sessionStore.read()?.refreshToken)
        }

    @Test
    fun `refresh without a session is SessionExpired`() =
        runTest {
            val api = TestApi { respondJson("{}") }
            assertEquals(AppResult.Failure(DomainError.SessionExpired), api.authRepository.refresh())
        }

    @Test
    fun `stored session never contains the password and toString hides tokens`() =
        runTest {
            val api = TestApi { respondJson(AuthFixtures.loginJson()) }
            api.loginAvid()
            assertFalse(
                api.storage.snapshot.values
                    .any { AuthFixtures.PASSWORD in it },
            )
            assertFalse("access-1" in api.sessionStore.read().toString())
        }
}

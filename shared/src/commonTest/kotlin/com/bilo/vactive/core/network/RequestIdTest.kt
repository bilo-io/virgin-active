package com.bilo.vactive.core.network

import com.bilo.vactive.testing.HomeFixtures
import com.bilo.vactive.testing.TestApi
import com.bilo.vactive.testing.respondError
import com.bilo.vactive.testing.respondJson
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RequestIdTest {
    private val uuid = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

    @Test
    fun `every request carries a fresh UUID`() =
        runTest {
            val api = TestApi { respondJson(HomeFixtures.AVID_RUNNER_MANIFEST_JSON) }
            api.homeRepository.manifest()
            api.homeRepository.manifest()
            val ids = api.requests().map { it.headers[REQUEST_ID_HEADER] }
            assertEquals(2, ids.size)
            ids.forEach { assertTrue(uuid.matches(assertNotNull(it)), "not a UUID: $it") }
            assertNotEquals(ids[0], ids[1])
        }

    @Test
    fun `retries of one call keep its id`() =
        runTest {
            var calls = 0
            val api =
                TestApi {
                    calls++
                    if (calls ==
                        1
                    ) {
                        respondError(HttpStatusCode.InternalServerError, "InternalServerError")
                    } else {
                        respondJson(HomeFixtures.AVID_RUNNER_MANIFEST_JSON)
                    }
                }
            api.homeRepository.manifest()
            val ids = api.requests().map { it.headers[REQUEST_ID_HEADER] }.distinct()
            assertEquals(1, ids.size)
        }

    @Test
    fun `auth endpoints get an id but never a bearer token`() =
        runTest {
            val api = TestApi { respondError(HttpStatusCode.Unauthorized, "InvalidCredentials") }
            api.authRepository.login("a", "b")
            val request = api.requests().single()
            assertNotNull(request.headers[REQUEST_ID_HEADER])
            assertNull(request.headers["Authorization"])
        }
}

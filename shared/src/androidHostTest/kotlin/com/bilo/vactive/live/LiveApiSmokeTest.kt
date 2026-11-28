package com.bilo.vactive.live

import com.bilo.vactive.auth.data.AuthApi
import com.bilo.vactive.auth.data.AuthRepositoryImpl
import com.bilo.vactive.auth.data.AuthSession
import com.bilo.vactive.auth.data.ProfileRepositoryImpl
import com.bilo.vactive.auth.data.SessionStore
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.network.HttpClientSettings
import com.bilo.vactive.core.network.createHttpClient
import com.bilo.vactive.core.storage.InMemorySecureStorage
import com.bilo.vactive.home.data.HomeRepositoryImpl
import com.bilo.vactive.home.domain.HomeBlock
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.timetable.data.TimetableRepositoryImpl
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock

/**
 * Read-only smoke test against a running mock. Skipped unless Gradle runs with `-Pvactive.liveTests=true`
 * (base URL `-Pvactive.liveBaseUrl`, default `http://127.0.0.1:8080`). Logs in as the second test user,
 * which revokes that user's refresh token anywhere else.
 */
class LiveApiSmokeTest {
    private val baseUrl = System.getProperty("vactive.liveBaseUrl")

    @Test
    fun `login, profile, manifest, timetable and refresh against the live mock`() {
        runBlocking {
            assumeTrue("live tests disabled", !baseUrl.isNullOrBlank())
            val engine = OkHttp.create()
            val settings = HttpClientSettings(baseUrl = baseUrl!!)
            val authApi = AuthApi(createHttpClient(engine, settings))
            val session = AuthSession(SessionStore(InMemorySecureStorage()), authApi, Clock.System)
            val client = createHttpClient(engine, settings, session)
            val auth = AuthRepositoryImpl(authApi, session)

            assertEquals(
                AppResult.Failure(DomainError.InvalidCredentials),
                auth.login(AuthFixtures.SWIMMER_USERNAME, "wrong"),
            )
            val user = (auth.login(AuthFixtures.SWIMMER_USERNAME, AuthFixtures.PASSWORD) as AppResult.Success).value
            assertEquals("user_002", user.id)
            assertEquals(user, (ProfileRepositoryImpl(client).me() as AppResult.Success).value)

            val manifest = (HomeRepositoryImpl(client).manifest() as AppResult.Success).value
            assertTrue(manifest.blocks.any { it is HomeBlock.ClassCarousel })

            val clubId = user.homeClub!!.id
            val week = (TimetableRepositoryImpl(client).timetable(clubId) as AppResult.Success).value
            assertEquals(7, week.days.size)
            week.days.forEach { day -> assertEquals(day.classes.sortedBy { it.startsAt.instant }, day.classes) }

            assertIs<AppResult.Success<Unit>>(auth.refresh())
            assertIs<AppResult.Success<*>>(ProfileRepositoryImpl(client).me())
        }
    }
}

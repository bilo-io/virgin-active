package com.bilo.vactive.core.di

import com.bilo.vactive.auth.domain.AuthRepository
import com.bilo.vactive.auth.domain.ProfileRepository
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.auth.domain.SessionState
import com.bilo.vactive.booking.domain.BookingRepository
import com.bilo.vactive.core.config.AppConfig
import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.network.RetryPolicy
import com.bilo.vactive.core.storage.InMemorySecureStorage
import com.bilo.vactive.core.storage.SecureStorage
import com.bilo.vactive.home.domain.HomeRepository
import com.bilo.vactive.testing.AuthFixtures
import com.bilo.vactive.testing.FakeAuthRepository
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.HomeFixtures
import com.bilo.vactive.testing.fakeDataModule
import com.bilo.vactive.testing.respondJson
import com.bilo.vactive.timetable.domain.TimetableRepository
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock

class DataModulesTest {
    private val config = AppConfig.of("http://localhost:8080")

    @Test
    fun `app modules wire the real data layer end to end over a mock engine`() =
        runTest {
            val engine =
                MockEngine { request ->
                    when (request.url.encodedPath) {
                        "/auth/login" -> respondJson(AuthFixtures.loginJson())
                        else -> respondJson(HomeFixtures.AVID_RUNNER_MANIFEST_JSON)
                    }
                }
            val koin =
                koinApplication {
                    allowOverride(true)
                    modules(
                        appModules(config) +
                            module {
                                single<HttpClientEngine> { engine }
                                single<SecureStorage> { InMemorySecureStorage() }
                                single { RetryPolicy.None }
                                single<Clock> { FixedClock() }
                            },
                    )
                }.koin

            koin.get<ProfileRepository>()
            koin.get<TimetableRepository>()
            koin.get<BookingRepository>()
            val session = koin.get<SessionManager>()
            assertEquals(SessionState.LoggedOut(), session.restore())
            assertIs<AppResult.Success<*>>(session.login(AuthFixtures.AVID_USERNAME, AuthFixtures.PASSWORD))
            assertEquals(
                HomeFixtures.avidRunnerManifest,
                (koin.get<HomeRepository>().manifest() as AppResult.Success).value,
            )
            assertEquals("Bearer access-1", engine.requestHistory.last().headers["Authorization"])
        }

    @Test
    fun `fake data module swaps every repository`() {
        val auth = FakeAuthRepository()
        val koin = koinApplication { modules(fakeDataModule(auth = auth)) }.koin
        assertEquals(auth, koin.get<AuthRepository>())
        koin.get<HomeRepository>()
        koin.get<SessionManager>()
    }
}

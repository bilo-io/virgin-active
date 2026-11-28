package com.bilo.vactive.core.di

import app.cash.turbine.test
import com.bilo.vactive.core.config.AppConfig
import com.bilo.vactive.testing.FixedClock
import com.bilo.vactive.testing.Fixtures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

class CoreModuleTest {
    private val config = AppConfig.of(AppConfig.ANDROID_EMULATOR_BASE_URL)

    @Test
    fun `core module provides the config`() {
        val koin = koinApplication { modules(appModules(config)) }.koin
        assertSame(config, koin.get<AppConfig>())
    }

    @Test
    fun `a test module can override the clock with a fixed one`() {
        val fixed = FixedClock()
        val koin =
            koinApplication {
                allowOverride(true)
                modules(appModules(config) + module { single<Clock> { fixed } })
            }.koin
        assertEquals(Fixtures.NOW, koin.get<Clock>().now())
    }

    @Test
    fun `turbine and coroutines-test are wired up`() =
        runTest {
            val clock = FixedClock()
            val ticks = MutableStateFlow(clock.now())
            ticks.test {
                assertEquals(Fixtures.NOW, awaitItem())
                clock.now += 5.minutes
                ticks.value = clock.now()
                assertEquals(Fixtures.NOW + 5.minutes, awaitItem())
            }
        }
}

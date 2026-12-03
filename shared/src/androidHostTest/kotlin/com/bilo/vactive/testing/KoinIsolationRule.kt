package com.bilo.vactive.testing

import org.junit.rules.ExternalResource
import org.koin.core.context.stopKoin

/**
 * Stops any global Koin context before and after each test, so no test inherits another's modules or singletons.
 * Put it outside the compose rule: `@get:Rule(order = 0) val koin = KoinIsolationRule()`.
 */
class KoinIsolationRule : ExternalResource() {
    override fun before() {
        stopKoin()
    }

    override fun after() {
        stopKoin()
    }
}

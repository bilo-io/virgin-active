package com.bilo.vactive.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppResultTest {
    private val success: AppResult<Int> = AppResult.Success(2)
    private val failure: AppResult<Int> = AppResult.Failure(DomainError.Network)

    @Test
    fun `map and flatMap transform only successes`() {
        assertEquals(AppResult.Success(4), success.map { it * 2 })
        assertEquals(failure, failure.map { it * 2 })
        assertEquals(AppResult.Failure(DomainError.Timeout), success.flatMap { AppResult.Failure(DomainError.Timeout) })
    }

    @Test
    fun `accessors and fold`() {
        assertEquals(2, success.getOrNull())
        assertNull(failure.getOrNull())
        assertEquals(DomainError.Network, failure.errorOrNull())
        assertEquals("ok 2", success.fold({ "ok $it" }, { "err" }))
        assertEquals("err", failure.fold({ "ok $it" }, { "err" }))
    }
}

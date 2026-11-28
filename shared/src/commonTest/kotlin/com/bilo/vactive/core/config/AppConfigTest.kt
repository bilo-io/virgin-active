package com.bilo.vactive.core.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppConfigTest {
    @Test
    fun `of trims whitespace and trailing slashes`() {
        assertEquals("http://10.0.2.2:8080", AppConfig.of(" http://10.0.2.2:8080// ").apiBaseUrl)
    }

    @Test
    fun `rejects a base url without an http scheme`() {
        assertFailsWith<IllegalArgumentException> { AppConfig.of("10.0.2.2:8080") }
    }

    @Test
    fun `rejects a trailing slash when built directly`() {
        assertFailsWith<IllegalArgumentException> { AppConfig("http://localhost:8080/") }
    }
}

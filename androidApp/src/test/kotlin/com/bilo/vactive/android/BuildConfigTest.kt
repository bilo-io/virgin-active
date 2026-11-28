package com.bilo.vactive.android

import com.bilo.vactive.core.config.AppConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class BuildConfigTest {
    @Test
    fun `base url is a valid app config`() {
        // Fails the build early if -Pvactive.apiBaseUrl is malformed.
        assertEquals(BuildConfig.API_BASE_URL.trimEnd('/'), AppConfig.of(BuildConfig.API_BASE_URL).apiBaseUrl)
    }
}

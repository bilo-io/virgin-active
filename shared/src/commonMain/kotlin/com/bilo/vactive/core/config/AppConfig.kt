package com.bilo.vactive.core.config

/**
 * Build-time configuration handed to [com.bilo.vactive.core.di.initKoin] by each platform.
 *
 * @property apiBaseUrl base URL of the Virgin Active mock API, without a trailing slash.
 */
data class AppConfig(
    val apiBaseUrl: String,
) {
    init {
        require(apiBaseUrl.startsWith("http://") || apiBaseUrl.startsWith("https://")) {
            "apiBaseUrl must be an http(s) URL, was '$apiBaseUrl'"
        }
        require(!apiBaseUrl.endsWith("/")) { "apiBaseUrl must not end with '/', use AppConfig.of()" }
    }

    companion object {
        /** The Android emulator reaches the host machine through 10.0.2.2. */
        const val ANDROID_EMULATOR_BASE_URL = "http://10.0.2.2:8080"

        /** The iOS simulator shares the host's network, so localhost works. */
        const val IOS_SIMULATOR_BASE_URL = "http://localhost:8080"

        /** Builds a config from raw input, trimming whitespace and trailing slashes. */
        fun of(apiBaseUrl: String): AppConfig = AppConfig(apiBaseUrl.trim().trimEnd('/'))
    }
}

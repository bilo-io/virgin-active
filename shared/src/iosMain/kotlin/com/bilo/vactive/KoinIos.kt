package com.bilo.vactive

import com.bilo.vactive.core.config.AppConfig
import com.bilo.vactive.core.di.initKoin

/**
 * Called once from `iOSApp.init`. Swift sees it as `KoinIosKt.doInitKoinIos(apiBaseUrl:)`.
 * The base URL comes from the `API_BASE_URL` Info.plist key, defaulting to [AppConfig.IOS_SIMULATOR_BASE_URL].
 */
fun initKoinIos(apiBaseUrl: String?) {
    initKoin(AppConfig.of(apiBaseUrl?.takeIf { it.isNotBlank() } ?: AppConfig.IOS_SIMULATOR_BASE_URL))
}

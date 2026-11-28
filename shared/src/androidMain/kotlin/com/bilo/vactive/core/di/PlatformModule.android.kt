package com.bilo.vactive.core.di

import com.bilo.vactive.core.storage.AndroidSecureStorage
import com.bilo.vactive.core.storage.SecureStorage
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module =
    module {
        single<HttpClientEngine> { OkHttp.create() }
        single<SecureStorage> { AndroidSecureStorage(androidContext()) }
    }

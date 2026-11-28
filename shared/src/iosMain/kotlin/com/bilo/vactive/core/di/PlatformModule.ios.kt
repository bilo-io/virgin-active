package com.bilo.vactive.core.di

import com.bilo.vactive.core.storage.KeychainSecureStorage
import com.bilo.vactive.core.storage.SecureStorage
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module =
    module {
        single<HttpClientEngine> { Darwin.create() }
        single<SecureStorage> { KeychainSecureStorage() }
    }

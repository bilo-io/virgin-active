package com.bilo.vactive.core.network

import com.bilo.vactive.core.config.AppConfig
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** For `/auth/...` only: no bearer plugin. */
val PublicHttpClient = named("publicHttpClient")

/** Everything else: bearer auth with proactive and reactive refresh. Inject this one in feature APIs. */
val AuthorizedHttpClient = named("authorizedHttpClient")

/**
 * Ktor clients and their settings. Needs an `HttpClientEngine` (from `platformModule`) and a [TokenProvider]
 * (from `authDataModule`). Tests override the engine with `MockEngine` and the [RetryPolicy].
 */
val networkModule =
    module {
        single { RetryPolicy() }
        single { HttpClientSettings(baseUrl = get<AppConfig>().apiBaseUrl, retryPolicy = get()) }
        single(PublicHttpClient) { createHttpClient(engine = get(), settings = get()) }
        single(AuthorizedHttpClient) { createHttpClient(engine = get(), settings = get(), tokenProvider = get()) }
    }

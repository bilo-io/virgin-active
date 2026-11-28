package com.bilo.vactive.core.di

import org.koin.core.module.Module

/**
 * Platform bindings: the Ktor engine (`HttpClientEngine`: OkHttp / Darwin) and
 * [com.bilo.vactive.core.storage.SecureStorage] (Tink + Keystore / Keychain).
 */
expect fun platformModule(): Module

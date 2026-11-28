package com.bilo.vactive.auth.data

import com.bilo.vactive.auth.domain.AuthRepository
import com.bilo.vactive.auth.domain.ProfileRepository
import com.bilo.vactive.auth.domain.SessionManager
import com.bilo.vactive.core.network.AuthorizedHttpClient
import com.bilo.vactive.core.network.PublicHttpClient
import com.bilo.vactive.core.network.TokenProvider
import org.koin.dsl.bind
import org.koin.dsl.module

val authDataModule =
    module {
        single { AuthApi(get(PublicHttpClient)) }
        single { SessionStore(get()) }
        single { AuthSession(store = get(), authApi = get(), clock = get()) } bind TokenProvider::class
        single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
        single<ProfileRepository> { ProfileRepositoryImpl(get(AuthorizedHttpClient)) }
        single { SessionManager(get()) }
    }

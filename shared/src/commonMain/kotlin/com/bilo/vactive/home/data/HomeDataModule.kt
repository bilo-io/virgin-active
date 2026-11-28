package com.bilo.vactive.home.data

import com.bilo.vactive.core.network.AuthorizedHttpClient
import com.bilo.vactive.home.domain.HomeRepository
import org.koin.dsl.module

val homeDataModule =
    module {
        single<HomeRepository> { HomeRepositoryImpl(get(AuthorizedHttpClient)) }
    }

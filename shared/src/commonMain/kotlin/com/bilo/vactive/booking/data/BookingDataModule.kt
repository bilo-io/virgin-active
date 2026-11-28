package com.bilo.vactive.booking.data

import com.bilo.vactive.booking.domain.BookingRepository
import com.bilo.vactive.core.network.AuthorizedHttpClient
import org.koin.dsl.module

val bookingDataModule =
    module {
        single<BookingRepository> { BookingRepositoryImpl(get(AuthorizedHttpClient)) }
    }

package com.bilo.vactive.timetable.data

import com.bilo.vactive.core.network.AuthorizedHttpClient
import com.bilo.vactive.timetable.domain.TimetableRepository
import org.koin.dsl.module

val timetableDataModule =
    module {
        single<TimetableRepository> { TimetableRepositoryImpl(get(AuthorizedHttpClient)) }
    }

package com.bilo.vactive.timetable.presentation

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** `clubId` is passed with `parametersOf(clubId)`; `null` means the member's home club. */
val timetablePresentationModule =
    module {
        viewModel { params ->
            TimetableViewModel(
                clubId = params.getOrNull<String>(),
                repository = get(),
                session = get(),
                clock = get(),
            )
        }
    }

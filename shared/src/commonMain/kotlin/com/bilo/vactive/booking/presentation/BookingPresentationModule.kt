package com.bilo.vactive.booking.presentation

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** `ClassDetailsViewModel` takes `parametersOf(clubId, classId)`. */
val bookingPresentationModule =
    module {
        viewModel { (clubId: String, classId: String) ->
            ClassDetailsViewModel(
                clubId = clubId,
                classId = classId,
                timetable = get(),
                bookings = get(),
                reminders = get(),
                session = get(),
                clock = get(),
            )
        }
    }

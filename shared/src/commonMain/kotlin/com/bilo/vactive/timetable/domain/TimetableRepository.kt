package com.bilo.vactive.timetable.domain

import com.bilo.vactive.core.domain.AppResult
import kotlinx.datetime.LocalDate

interface TimetableRepository {
    /**
     * The club's **current** Mon-Sun week (the API ignores [date] for the week; it only sets `selectedDate`).
     * [date] `null` = today in the club's zone. A date outside the week fails with `DateOutOfRange`.
     */
    suspend fun timetable(
        clubId: String,
        date: LocalDate? = null,
    ): AppResult<Timetable>
}

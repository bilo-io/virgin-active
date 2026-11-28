package com.bilo.vactive.timetable.domain

import kotlinx.datetime.LocalDate

/** A club's current week. [days] are in date order and each day's classes are sorted by start time. */
data class Timetable(
    val clubId: String,
    val weekStart: LocalDate?,
    val weekEnd: LocalDate?,
    val selectedDate: LocalDate?,
    val days: List<TimetableDay>,
) {
    fun day(date: LocalDate): TimetableDay? = days.firstOrNull { it.date == date }
}

data class TimetableDay(
    val date: LocalDate,
    val classes: List<ClassSession>,
)

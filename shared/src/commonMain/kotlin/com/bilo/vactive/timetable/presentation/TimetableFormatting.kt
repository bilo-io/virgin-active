package com.bilo.vactive.timetable.presentation

import com.bilo.vactive.core.domain.VenueDateTime
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month

private val shortDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val longDays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
private val shortMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val longMonths =
    listOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December",
    )

private const val HOURS_ON_CLOCK = 12

private fun DayOfWeek.index() = ordinal

private fun Month.index() = ordinal

/** "Mon". */
internal fun LocalDate.shortWeekday(): String = shortDays[dayOfWeek.index()]

/** "Thu, May 14". */
internal fun LocalDate.sectionHeader(): String = "${shortWeekday()}, ${shortMonths[month.index()]} $day"

/** "Thursday 14 May", for screen readers. */
internal fun LocalDate.spokenDate(): String = "${longDays[dayOfWeek.index()]} $day ${longMonths[month.index()]}"

/** 12-hour clock, no zero padding: "6:00 AM", "12:30 PM". The wall-clock time as given, never zone-converted. */
internal fun LocalTime.clock12(): String {
    val hour12 = if (hour % HOURS_ON_CLOCK == 0) HOURS_ON_CLOCK else hour % HOURS_ON_CLOCK
    val suffix = if (hour < HOURS_ON_CLOCK) "AM" else "PM"
    return "$hour12:${minute.toString().padStart(2, '0')} $suffix"
}

/** "6:00 AM – 6:45 AM", or just the start when the API sent no end. */
internal fun timeRange(
    start: VenueDateTime,
    end: VenueDateTime?,
): String = if (end == null) start.time.clock12() else "${start.time.clock12()} – ${end.time.clock12()}"

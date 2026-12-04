package com.bilo.vactive.core.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.months_long
import com.bilo.vactive.resources.months_short
import com.bilo.vactive.resources.time_am
import com.bilo.vactive.resources.time_pm
import com.bilo.vactive.resources.weekdays_long
import com.bilo.vactive.resources.weekdays_short
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Weekday (Monday first) and month (January first) names, and the 12-hour clock suffixes. */
@Immutable
data class DateNames(
    val shortWeekdays: List<String>,
    val longWeekdays: List<String>,
    val shortMonths: List<String>,
    val longMonths: List<String>,
    val am: String,
    val pm: String,
) {
    init {
        require(shortWeekdays.size == DAYS && longWeekdays.size == DAYS) { "Need $DAYS weekday names" }
        require(shortMonths.size == MONTHS && longMonths.size == MONTHS) { "Need $MONTHS month names" }
    }

    private companion object {
        const val DAYS = 7
        const val MONTHS = 12
    }
}

/**
 * Every date and time the app shows, in one place. Values are the venue's own wall-clock time exactly as the API
 * sent it; nothing here converts zones. The names come from string resources (see [rememberDateNames]), so the
 * screens hold dates, not text.
 */
@Immutable
class VenueDateFormat(
    private val names: DateNames,
) {
    /** "Mon": a day chip. */
    fun shortWeekday(date: LocalDate): String = names.shortWeekdays[date.dayOfWeek.ordinal]

    /** "Thu, May 14": a timetable section header. */
    fun sectionHeader(date: LocalDate): String =
        "${shortWeekday(date)}, ${names.shortMonths[date.month.ordinal]} ${date.day}"

    /** "Thursday 14 May": class details, and what a screen reader says for a day chip. */
    fun spokenDate(date: LocalDate): String =
        "${names.longWeekdays[date.dayOfWeek.ordinal]} ${date.day} ${names.longMonths[date.month.ordinal]}"

    /** "6:00 AM", "12:30 PM": 12-hour clock, no zero padding. */
    fun clock12(time: LocalTime): String {
        val hour12 = if (time.hour % HOURS_ON_CLOCK == 0) HOURS_ON_CLOCK else time.hour % HOURS_ON_CLOCK
        val suffix = if (time.hour < HOURS_ON_CLOCK) names.am else names.pm
        return "$hour12:${time.minute.twoDigits()} $suffix"
    }

    /** "6:00 AM – 6:45 AM", or just the start when the API sent no end. */
    fun timeRange(
        start: LocalTime,
        end: LocalTime?,
    ): String = if (end == null) clock12(start) else "${clock12(start)} – ${clock12(end)}"

    /** "Mon 11 May · 06:00" (Home tiles), or with [separator] ", " for a reminder time. 24-hour clock. */
    fun shortDateTime(
        dateTime: LocalDateTime,
        separator: String = " · ",
    ): String {
        val date = dateTime.date
        val time = "${dateTime.hour.twoDigits()}:${dateTime.minute.twoDigits()}"
        return "${shortWeekday(date)} ${date.day} ${names.shortMonths[date.month.ordinal]}$separator$time"
    }

    private fun Int.twoDigits() = toString().padStart(2, '0')

    private companion object {
        const val HOURS_ON_CLOCK = 12
    }
}

/** The [DateNames] from the app's string resources, for the current locale. */
@Composable
fun rememberDateNames(): DateNames {
    val shortWeekdays = stringArrayResource(Res.array.weekdays_short)
    val longWeekdays = stringArrayResource(Res.array.weekdays_long)
    val shortMonths = stringArrayResource(Res.array.months_short)
    val longMonths = stringArrayResource(Res.array.months_long)
    val am = stringResource(Res.string.time_am)
    val pm = stringResource(Res.string.time_pm)
    return remember(shortWeekdays, longWeekdays, shortMonths, longMonths, am, pm) {
        DateNames(shortWeekdays, longWeekdays, shortMonths, longMonths, am, pm)
    }
}

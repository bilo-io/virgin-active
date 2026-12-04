package com.bilo.vactive.core.ui.format

import com.bilo.vactive.testing.DateFixtures
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class VenueDateFormatTest {
    private val format = DateFixtures.format
    private val thursday = LocalDate(2026, 5, 14)

    @Test
    fun datesUseTheGivenNames() {
        assertEquals("Thu", format.shortWeekday(thursday))
        assertEquals("Thu, May 14", format.sectionHeader(thursday))
        assertEquals("Thursday 14 May", format.spokenDate(thursday))
        assertEquals("Sun", format.shortWeekday(LocalDate(2026, 5, 17)))
        assertEquals("Thursday 31 December", format.spokenDate(LocalDate(2026, 12, 31)))
    }

    @Test
    fun twelveHourClockHandlesMidnightNoonAndPadding() {
        assertEquals("12:05 AM", format.clock12(LocalTime(0, 5)))
        assertEquals("12:00 PM", format.clock12(LocalTime(12, 0)))
        assertEquals("1:30 PM", format.clock12(LocalTime(13, 30)))
        assertEquals("11:59 PM", format.clock12(LocalTime(23, 59)))
    }

    @Test
    fun timeRangeOmitsAMissingEnd() {
        assertEquals("6:00 AM – 6:45 AM", format.timeRange(LocalTime(6, 0), LocalTime(6, 45)))
        assertEquals("6:00 AM", format.timeRange(LocalTime(6, 0), null))
    }

    @Test
    fun shortDateTimeIsTwentyFourHourWithTheGivenSeparator() {
        val time = LocalDateTime(2026, 5, 11, 6, 0)
        assertEquals("Mon 11 May · 06:00", format.shortDateTime(time))
        assertEquals("Mon 11 May, 06:00", format.shortDateTime(time, separator = ", "))
    }

    @Test
    fun otherNamesChangeTheText() {
        val names =
            DateFixtures.english.copy(
                shortWeekdays = listOf("Ma", "Di", "Wo", "Do", "Vr", "Za", "Zo"),
                am = "vm.",
                pm = "nm.",
            )
        val dutch = VenueDateFormat(names)
        assertEquals("Do", dutch.shortWeekday(thursday))
        assertEquals("6:00 vm.", dutch.clock12(LocalTime(6, 0)))
    }

    @Test
    fun incompleteNamesAreRejected() {
        assertFailsWith<IllegalArgumentException> {
            DateFixtures.english.copy(shortWeekdays = listOf("Mon"))
        }
    }
}

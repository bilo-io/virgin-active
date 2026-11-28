package com.bilo.vactive.timetable.domain

import com.bilo.vactive.testing.Fixtures
import com.bilo.vactive.testing.TimetableFixtures
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ClassSessionTest {
    private val friday = TimetableFixtures.seaPointWeek.day(LocalDate(2026, 5, 15))!!

    /** Fri 15 May 2026, 07:00 Cape Town: sp-deep-stretch. */
    private val deepStretch = friday.classes.first { it.id.startsWith("sp-deep-stretch") }

    @Test
    fun `isPast once the class has started`() {
        val start = deepStretch.startsAt.instant
        assertFalse(deepStretch.isPast(start - 1.minutes))
        assertTrue(deepStretch.isPast(start))
        assertTrue(deepStretch.isPast(start + 1.hours))
    }

    @Test
    fun `12-hour rule at the boundary`() {
        val start = deepStretch.startsAt.instant
        assertTrue(deepStretch.startsWithin(12, start - 12.hours))
        assertFalse(deepStretch.startsWithin(12, start - 12.hours - 1.minutes))
        assertTrue(deepStretch.startsWithin(ClassSession.CANCELLATION_WARNING_WINDOW, start - 30.minutes))
        assertFalse(deepStretch.startsWithin(12, start), "a started class is past, not 'within'")
    }

    @Test
    fun `fixed clock - Friday 07-00 class is starting now in Cape Town`() {
        // Fixtures.NOW is 05:00Z = 07:00+02:00.
        assertTrue(deepStretch.isPast(Fixtures.NOW))
        val evening = friday.classes.first { it.id.startsWith("sp-rpm-spin") } // 17:30+02:00
        assertTrue(evening.startsWithin(12, Fixtures.NOW))
        assertFalse(evening.startsWithin(10, Fixtures.NOW))
        assertFalse(evening.isPast(Instant.parse("2026-05-15T15:29:59Z")))
    }
}

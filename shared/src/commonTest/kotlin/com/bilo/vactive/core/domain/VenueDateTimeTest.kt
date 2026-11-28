package com.bilo.vactive.core.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class VenueDateTimeTest {
    @Test
    fun `keeps the venue wall-clock time and offset`() {
        val time = VenueDateTime.parse("2026-11-23T06:00:00+02:00")
        assertEquals(LocalDate(2026, 11, 23), time.date)
        assertEquals(LocalTime(6, 0), time.time)
        assertEquals(UtcOffset(hours = 2), time.offset)
        assertEquals(Instant.parse("2026-11-23T04:00:00Z"), time.instant)
    }

    @Test
    fun `parses Z as UTC without shifting the wall clock`() {
        val time = VenueDateTime.parse("2026-11-29T09:00:00Z")
        assertEquals(LocalTime(9, 0), time.time)
        assertEquals(UtcOffset.ZERO, time.offset)
    }

    @Test
    fun `orders by instant across offsets`() {
        val capeTown = VenueDateTime.parse("2026-11-23T10:00:00+02:00") // 08:00Z
        val london = VenueDateTime.parse("2026-11-23T09:00:00Z")
        assertTrue(capeTown < london)
    }

    @Test
    fun `parseOrNull tolerates missing and malformed input`() {
        assertNull(VenueDateTime.parseOrNull(null))
        assertNull(VenueDateTime.parseOrNull("23-11-2026 06:00"))
        assertNull(VenueDateTime.parseOrNull("2026-11-23T06:00:00")) // no offset
    }
}

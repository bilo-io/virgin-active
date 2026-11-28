package com.bilo.vactive.timetable.data

import com.bilo.vactive.core.network.NetworkJson
import com.bilo.vactive.testing.TimetableFixtures
import com.bilo.vactive.timetable.domain.ClassStatus
import com.bilo.vactive.timetable.domain.ClassType
import com.bilo.vactive.timetable.domain.UserBookingStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class TimetableMappingTest {
    @Test
    fun `classes within each day are sorted by start time`() {
        val week = TimetableFixtures.seaPointWeek
        assertEquals(7, week.days.size)
        week.days.forEach { day ->
            assertEquals(day.classes.sortedBy { it.startsAt.instant }, day.classes, "unsorted on ${day.date}")
        }
        // The API sends Monday as 06:00, 17:30, 07:00.
        val monday = assertNotNull(week.day(LocalDate(2026, 5, 11)))
        assertEquals(
            listOf(LocalTime(6, 0), LocalTime(7, 0), LocalTime(17, 30)),
            monday.classes.map { it.startsAt.time },
        )
    }

    @Test
    fun `week metadata and enums map`() {
        val week = TimetableFixtures.seaPointWeek
        assertEquals("club_sea_point", week.clubId)
        assertEquals(LocalDate(2026, 5, 11), week.weekStart)
        assertEquals(LocalDate(2026, 5, 17), week.weekEnd)
        assertEquals(LocalDate(2026, 5, 15), week.selectedDate)
        val hiit =
            week.days
                .first()
                .classes
                .last()
        assertEquals("sp-hiit-lab::2026-05-11", hiit.id)
        assertEquals(ClassType.HIIT, hiit.type)
        assertEquals(ClassStatus.FULL, hiit.status)
        assertEquals(UserBookingStatus.WAITLISTED, hiit.userBookingStatus)
        assertEquals(true, hiit.isFull)
    }

    @Test
    fun `aldersgate keeps its own offset`() {
        val first =
            TimetableFixtures.aldersgateWeek.days
                .first()
                .classes
                .first()
        assertEquals("+01:00", first.startsAt.offset.toString())
        assertEquals("Europe/London", first.timezone)
    }

    @Test
    fun `days are sorted and unknown enums or broken classes are tolerated`() {
        val json =
            """
            {"clubId":"c","days":[
              {"date":"2026-05-12","classes":[
                {"classId":"x::2026-05-12","clubId":"c","title":"Aerial","type":"aerialYoga","startsAt":"2026-05-12T09:00:00+02:00",
                 "status":"paused","userBookingStatus":"invited"},
                {"classId":"y::2026-05-12","clubId":"c","startsAt":"not a date"},
                {"clubId":"c","startsAt":"2026-05-12T10:00:00+02:00"}
              ]},
              {"date":"2026-05-11","classes":[]},
              {"date":"garbage","classes":[]}
            ]}
            """.trimIndent()
        val week = NetworkJson.decodeFromString<TimetableResponseDto>(json).toDomain()
        assertEquals(listOf(LocalDate(2026, 5, 11), LocalDate(2026, 5, 12)), week.days.map { it.date })
        val only = week.days[1].classes.single()
        assertEquals(ClassType.UNKNOWN, only.type)
        assertEquals(ClassStatus.UNKNOWN, only.status)
        assertEquals(UserBookingStatus.UNKNOWN, only.userBookingStatus)
    }
}

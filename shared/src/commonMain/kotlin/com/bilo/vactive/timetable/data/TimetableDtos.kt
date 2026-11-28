package com.bilo.vactive.timetable.data

import com.bilo.vactive.core.network.LenientListSerializer
import kotlinx.serialization.Serializable

/** `GET /clubs/{clubId}/classes/timetable?date=`: always the club's current Mon-Sun week. */
@Serializable
data class TimetableResponseDto(
    val clubId: String,
    val weekStart: String? = null,
    val weekEnd: String? = null,
    val selectedDate: String? = null,
    @Serializable(with = LenientListSerializer::class)
    val days: List<TimetableDayDto> = emptyList(),
)

@Serializable
data class TimetableDayDto(
    val date: String,
    @Serializable(with = LenientListSerializer::class)
    val classes: List<ClassInstanceDto> = emptyList(),
)

/** One scheduled class. Also embedded in `BookingResponse`. Enum fields stay strings; mapping adds fallbacks. */
@Serializable
data class ClassInstanceDto(
    val classId: String,
    val clubId: String,
    val title: String = "",
    val trainer: String = "",
    val type: String? = null,
    val startsAt: String,
    val endsAt: String? = null,
    val timezone: String? = null,
    val spots: Int = 0,
    val available: Int = 0,
    val waitlistCount: Int = 0,
    val status: String? = null,
    val userBookingStatus: String? = null,
)

package com.bilo.vactive.reminder.presentation

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** "Mon 23 Nov, 05:00" in the venue zone [timeZoneId]; an unknown zone falls back to UTC. */
internal fun formatVenueTime(
    instant: Instant,
    timeZoneId: String,
): String {
    val zone = runCatching { TimeZone.of(timeZoneId) }.getOrDefault(TimeZone.UTC)
    val local = instant.toLocalDateTime(zone)
    val day = local.dayOfWeek.shortName()
    val month = MONTHS[local.month.ordinal]
    val time = "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
    return "$day ${local.day} $month, $time"
}

private fun DayOfWeek.shortName() = name.take(SHORT_NAME_LENGTH).lowercase().replaceFirstChar { it.uppercase() }

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private const val SHORT_NAME_LENGTH = 3

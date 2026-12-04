package com.bilo.vactive.reminder.presentation

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** [instant] as a wall-clock time at the venue, zone [timeZoneId]; an unknown zone falls back to UTC. */
internal fun venueLocalTime(
    instant: Instant,
    timeZoneId: String,
): LocalDateTime = instant.toLocalDateTime(runCatching { TimeZone.of(timeZoneId) }.getOrDefault(TimeZone.UTC))

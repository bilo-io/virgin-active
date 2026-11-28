package com.bilo.vactive.core.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.toInstant
import kotlin.time.Instant

/**
 * A moment at a venue, kept exactly as the API sent it: the club's local wall-clock time plus its UTC offset.
 *
 * Display [local] (and [date]/[time]) as-is, never converted to the device's zone, so a Cape Town class at
 * `06:00+02:00` reads 06:00 everywhere. Use [instant] only for comparisons with "now".
 */
data class VenueDateTime(
    val local: LocalDateTime,
    val offset: UtcOffset,
) : Comparable<VenueDateTime> {
    /** The absolute moment, for ordering and comparing with a clock. */
    val instant: Instant get() = local.toInstant(offset)

    val date: LocalDate get() = local.date

    val time: LocalTime get() = local.time

    override fun compareTo(other: VenueDateTime): Int = instant.compareTo(other.instant)

    /** ISO-8601 with offset, e.g. `2026-11-23T06:00+02:00`. */
    override fun toString(): String = "$local$offset"

    companion object {
        /** Parses ISO-8601 with an offset (`2026-11-23T06:00:00+02:00`, `2026-11-29T09:00:00Z`). Throws on bad input. */
        fun parse(iso: String): VenueDateTime {
            val components = DateTimeComponents.Formats.ISO_DATE_TIME_OFFSET.parse(iso)
            return VenueDateTime(components.toLocalDateTime(), components.toUtcOffset())
        }

        /** Like [parse], but `null` for missing or malformed input. */
        fun parseOrNull(iso: String?): VenueDateTime? = iso?.let { runCatching { parse(it) }.getOrNull() }
    }
}

package com.bilo.vactive.home.presentation

import com.bilo.vactive.core.domain.DomainError
import com.bilo.vactive.core.domain.VenueDateTime
import com.bilo.vactive.home.domain.Tile
import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.home_error_network
import com.bilo.vactive.resources.home_error_rate_limited
import com.bilo.vactive.resources.home_error_server
import com.bilo.vactive.resources.home_error_session
import com.bilo.vactive.resources.home_error_timeout
import com.bilo.vactive.resources.home_error_unknown
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

private val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** `Mon 11 May · 06:00`: the venue's own wall-clock time exactly as the API sent it, never device-zone converted. */
internal fun VenueDateTime.displayLabel(): String {
    val date = local.date
    val hh = time.hour.toString().padStart(2, '0')
    val mm = time.minute.toString().padStart(2, '0')
    return "${DAYS[date.dayOfWeek.ordinal]} ${date.day} ${MONTHS[date.month.ordinal]} · $hh:$mm"
}

/** A tile whose class has already started is greyed out. Tiles without a time are never past. */
internal fun Tile.isPast(now: Instant): Boolean = startsAt?.let { it.instant < now } == true

internal fun DomainError.messageRes(): StringResource =
    when (this) {
        DomainError.Network -> Res.string.home_error_network
        DomainError.Timeout -> Res.string.home_error_timeout
        is DomainError.Server -> Res.string.home_error_server
        is DomainError.RateLimited -> Res.string.home_error_rate_limited
        DomainError.SessionExpired -> Res.string.home_error_session
        else -> Res.string.home_error_unknown
    }

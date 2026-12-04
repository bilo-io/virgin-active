package com.bilo.vactive.home.presentation

import com.bilo.vactive.core.domain.DomainError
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

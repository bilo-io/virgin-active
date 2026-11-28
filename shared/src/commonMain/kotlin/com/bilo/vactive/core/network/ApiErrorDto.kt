package com.bilo.vactive.core.network

import kotlinx.serialization.Serializable

/** The body of every handled API error. Map on [error]; [message] is for humans only. */
@Serializable
data class ApiErrorDto(
    val error: String? = null,
    val message: String? = null,
    val code: String? = null,
    val requestId: String? = null,
)

package com.bilo.vactive.auth.data

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String,
)

@Serializable
data class LoginResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long = DEFAULT_EXPIRES_IN_SECONDS,
    val user: UserProfileDto,
)

@Serializable
data class RefreshRequestDto(
    val refreshToken: String,
)

@Serializable
data class RefreshResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long = DEFAULT_EXPIRES_IN_SECONDS,
)

/** `GET /me`, also embedded in the login response. */
@Serializable
data class UserProfileDto(
    val id: String,
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val membershipTier: String? = null,
    val homeClub: ClubSummaryDto? = null,
)

@Serializable
data class ClubSummaryDto(
    val id: String,
    val name: String = "",
)

/** The mock issues 300 s access tokens; used only if a response omits `expiresIn`. */
const val DEFAULT_EXPIRES_IN_SECONDS: Long = 300

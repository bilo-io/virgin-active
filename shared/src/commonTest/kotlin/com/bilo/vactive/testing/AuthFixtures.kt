package com.bilo.vactive.testing

import com.bilo.vactive.auth.data.UserProfileDto
import com.bilo.vactive.auth.data.toDomain
import com.bilo.vactive.auth.domain.User
import com.bilo.vactive.core.network.NetworkJson

/** Auth responses shaped like the mock's (docs/2-API.md §3). Tokens are opaque placeholders, not JWTs. */
object AuthFixtures {
    const val AVID_USERNAME = "avid.runner@virginactive.mock"
    const val SWIMMER_USERNAME = "competitive.swimmer@virginactive.mock"
    const val PASSWORD = "password123"

    val avidUserJson: String =
        """
        {"id":"user_001","firstName":"Avid","lastName":"Runner","email":"avid.runner@virginactive.mock",
         "membershipTier":"premium","homeClub":{"id":"club_sea_point","name":"Virgin Active Sea Point"}}
        """.trimIndent()

    val swimmerUserJson: String =
        """
        {"id":"user_002","firstName":"Competitive","lastName":"Swimmer","email":"competitive.swimmer@virginactive.mock",
         "membershipTier":"essential","homeClub":{"id":"club_aldersgate","name":"Virgin Active Aldersgate"}}
        """.trimIndent()

    val avidUser: User by lazy { NetworkJson.decodeFromString<UserProfileDto>(avidUserJson).toDomain() }

    val swimmerUser: User by lazy { NetworkJson.decodeFromString<UserProfileDto>(swimmerUserJson).toDomain() }

    fun loginJson(
        accessToken: String = "access-1",
        refreshToken: String = "refresh-1",
        expiresIn: Long = 300,
        userJson: String = avidUserJson,
    ): String =
        """
        {"accessToken":"$accessToken","refreshToken":"$refreshToken","tokenType":"Bearer",
         "expiresIn":$expiresIn,"user":$userJson}
        """.trimIndent()

    fun refreshJson(
        accessToken: String,
        refreshToken: String,
        expiresIn: Long = 300,
    ): String =
        """
        {"accessToken":"$accessToken","refreshToken":"$refreshToken","tokenType":"Bearer","expiresIn":$expiresIn}
        """.trimIndent()

    /** An `ApiError` body. */
    fun errorJson(
        error: String,
        message: String = "message for $error",
        code: String? = null,
        requestId: String = "req-123",
    ): String {
        val codeField = if (code != null) ""","code":"$code"""" else ""
        return """{"error":"$error","message":"$message","requestId":"$requestId"$codeField}"""
    }
}

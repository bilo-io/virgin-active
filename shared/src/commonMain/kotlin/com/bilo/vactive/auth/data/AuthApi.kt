package com.bilo.vactive.auth.data

import com.bilo.vactive.core.domain.AppResult
import com.bilo.vactive.core.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

/** `/auth/...`. Must use the public client (no bearer plugin), so a refresh can't recurse into itself. */
class AuthApi(
    private val client: HttpClient,
) {
    suspend fun login(
        username: String,
        password: String,
    ): AppResult<LoginResponseDto> =
        apiCall {
            client.post("auth/login") {
                contentType(ContentType.Application.Json)
                setBody(LoginRequestDto(username, password))
            }
        }

    suspend fun refresh(refreshToken: String): AppResult<RefreshResponseDto> =
        apiCall {
            client.post("auth/refresh") {
                contentType(ContentType.Application.Json)
                setBody(RefreshRequestDto(refreshToken))
            }
        }
}

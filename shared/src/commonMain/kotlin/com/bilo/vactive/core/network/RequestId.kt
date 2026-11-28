package com.bilo.vactive.core.network

import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.HttpResponse
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

const val REQUEST_ID_HEADER = "X-Request-ID"

/**
 * Sends a fresh UUID as `X-Request-ID` on every request (unless the caller set one). The server echoes it in
 * the header and in `ApiError.requestId`, so a logged failure can be matched to the server log. Retries of the
 * same call keep the same id, so they group together.
 */
@OptIn(ExperimentalUuidApi::class)
val RequestId =
    createClientPlugin("VActiveRequestId") {
        onRequest { request, _ ->
            if (request.headers[REQUEST_ID_HEADER] == null) {
                request.headers[REQUEST_ID_HEADER] = Uuid.random().toString()
            }
        }
    }

/** The id this request was sent with. */
val HttpRequestBuilder.requestId: String? get() = headers[REQUEST_ID_HEADER]

/** The id the server answered with (it echoes ours), falling back to the one we sent. */
val HttpResponse.requestId: String?
    get() = headers[REQUEST_ID_HEADER] ?: call.request.headers[REQUEST_ID_HEADER]

package com.bilo.vactive.android.e2e

import android.util.Log
import com.bilo.vactive.android.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Talks to the mock API directly, outside the app, for one job only: undoing bookings a test made when the test
 * failed before it could undo them through the UI. Logging in here revokes the app's refresh token for that
 * user, which is fine after a test (the next one starts signed out).
 */
object MockApiCleanup {
    private const val TAG = "E2eCleanup"
    private const val ATTEMPTS = 3
    private const val TIMEOUT_MS = 10_000
    private const val BACKOFF_MS = 1_100L

    /** Cancels the booking or waitlist place; a missing booking (`404`) counts as done. Never throws. */
    fun cancel(
        user: TestUser,
        clubId: String,
        classId: String,
    ) {
        runCatching {
            val token = login(user)
            val path = "clubs/$clubId/classes/${URLEncoder.encode(classId, "UTF-8")}/bookings"
            val status = request("DELETE", path, token = token).first
            Log.i(TAG, "DELETE $classId for ${user.name} -> $status")
        }.onFailure { Log.w(TAG, "Cleanup of $classId for ${user.name} failed", it) }
    }

    private fun login(user: TestUser): String {
        val body = JSONObject().put("username", user.username).put("password", TestUser.PASSWORD).toString()
        val (status, response) = request("POST", "auth/login", body = body)
        check(status == HttpURLConnection.HTTP_OK) { "login ${user.name} -> $status" }
        return JSONObject(response).getString("accessToken")
    }

    /** Retries `429` and `5xx` (the mock's rate limit and chaos), like the app does. */
    private fun request(
        method: String,
        path: String,
        body: String? = null,
        token: String? = null,
    ): Pair<Int, String> {
        var last = 0 to ""
        repeat(ATTEMPTS) { attempt ->
            last = send(method, path, body, token)
            val retryable = last.first == 429 || last.first >= 500
            if (!retryable || attempt == ATTEMPTS - 1) return last
            // The rate limiter refills every second (`Retry-After: 1`): back off past it before the next try.
            // A plain sleep is fine here: this runs after the test, with no UI to wait on.
            Thread.sleep(BACKOFF_MS * (attempt + 1))
        }
        return last
    }

    private fun send(
        method: String,
        path: String,
        body: String?,
        token: String?,
    ): Pair<Int, String> {
        val connection = URL("${BuildConfig.API_BASE_URL.trimEnd('/')}/$path").openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = connection.responseCode
            val stream = if (status < 400) connection.inputStream else connection.errorStream
            status to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            connection.disconnect()
        }
    }
}

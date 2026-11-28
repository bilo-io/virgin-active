package com.bilo.vactive.core.storage

/**
 * Small encrypted key-value storage for secrets (the session's token pair). Each [write] replaces the whole
 * value for a key in one step, so a token pair is never half-written.
 *
 * Android: [Tink](https://developers.google.com/tink) AES-256-GCM with a key wrapped by the Android Keystore,
 * ciphertext in private SharedPreferences. iOS: the Keychain (generic password, this device only,
 * after first unlock). Tests and previews: [InMemorySecureStorage].
 */
interface SecureStorage {
    suspend fun read(key: String): String?

    suspend fun write(
        key: String,
        value: String,
    )

    suspend fun delete(key: String)
}

/** A [SecureStorage] that keeps values in memory only. For tests, previews and fakes. */
class InMemorySecureStorage(
    initial: Map<String, String> = emptyMap(),
) : SecureStorage {
    private val values = initial.toMutableMap()

    /** A snapshot of what is stored, for test assertions. */
    val snapshot: Map<String, String> get() = values.toMap()

    override suspend fun read(key: String): String? = values[key]

    override suspend fun write(
        key: String,
        value: String,
    ) {
        values[key] = value
    }

    override suspend fun delete(key: String) {
        values.remove(key)
    }
}

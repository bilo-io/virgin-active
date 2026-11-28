package com.bilo.vactive.core.storage

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import co.touchlab.kermit.Logger
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException

/**
 * [SecureStorage] on Android: values are encrypted with a Tink AES-256-GCM keyset that is itself wrapped by a
 * non-exportable Android Keystore key, and the ciphertext goes into private SharedPreferences (one key per
 * value, written with `commit()`, so each write is atomic). The key name is the AEAD associated data, so a
 * ciphertext can't be moved to another key.
 *
 * Chosen over `EncryptedSharedPreferences` (deprecated) and DataStore + Tink (same crypto, one more dependency
 * for no gain at one small value). If decryption fails (e.g. the Keystore key was lost after a backup
 * restore), the value is dropped and the user simply logs in again.
 */
class AndroidSecureStorage(
    context: Context,
    private val logger: Logger = Logger.withTag("SecureStorage"),
) : SecureStorage {
    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(VALUES_PREFS, Context.MODE_PRIVATE)
    }

    private val aead: Aead by lazy {
        AeadConfig.register()
        AndroidKeysetManager
            .Builder()
            .withSharedPref(appContext, KEYSET_NAME, KEYSET_PREFS)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    override suspend fun read(key: String): String? =
        withContext(Dispatchers.IO) {
            val stored = prefs.getString(key, null) ?: return@withContext null
            try {
                aead.decrypt(Base64.decode(stored, Base64.NO_WRAP), key.encodeToByteArray()).decodeToString()
            } catch (e: GeneralSecurityException) {
                logger.w(e) { "Dropping undecryptable value for '$key'" }
                prefs.edit().remove(key).commit()
                null
            } catch (e: IllegalArgumentException) {
                logger.w(e) { "Dropping malformed value for '$key'" }
                prefs.edit().remove(key).commit()
                null
            }
        }

    override suspend fun write(
        key: String,
        value: String,
    ) {
        withContext(Dispatchers.IO) {
            val cipher = aead.encrypt(value.encodeToByteArray(), key.encodeToByteArray())
            check(prefs.edit().putString(key, Base64.encodeToString(cipher, Base64.NO_WRAP)).commit()) {
                "Could not persist '$key'"
            }
        }
    }

    override suspend fun delete(key: String) {
        withContext(Dispatchers.IO) { prefs.edit().remove(key).commit() }
    }

    private companion object {
        const val VALUES_PREFS = "vactive_secure_values"
        const val KEYSET_PREFS = "vactive_secure_keyset"
        const val KEYSET_NAME = "vactive_keyset"
        const val MASTER_KEY_URI = "android-keystore://vactive_master_key"
    }
}

package com.gymfiik.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Owns the random SQLCipher passphrase used by the local Room database.
 *
 * The passphrase is never stored in clear: it is wrapped with a
 * non-exportable AES-256-GCM key that lives in the Android Keystore, and
 * only the version + random IV + ciphertext are persisted in the app's
 * private SharedPreferences. Removing the app data removes both the
 * wrapped passphrase and the database; a device backup never carries
 * either of them (`allowBackup=false`).
 */
class DatabaseKeyStore(
    private val context: Context,
    private val preferencesName: String = PREFERENCES_NAME,
    private val keyAlias: String = KEY_ALIAS,
) {

    /**
     * Returns the database passphrase, creating and wrapping a fresh
     * random one on first use. The caller owns the returned array and may
     * clear it after handing it to SQLCipher.
     */
    fun passphrase(): ByteArray = synchronized(LOCK) {
        val preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
        val stored = preferences.getString(KEY_WRAPPED_PASSPHRASE, null)
        if (stored != null) {
            return unwrap(Base64.decode(stored, Base64.NO_WRAP))
        }

        val generated = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val envelope = Base64.encodeToString(wrap(generated), Base64.NO_WRAP)
        // commit() is intentional: the database must not be created before
        // the wrapped passphrase is durably persisted.
        check(preferences.edit().putString(KEY_WRAPPED_PASSPHRASE, envelope).commit()) {
            "Não foi possível salvar a chave do banco"
        }
        generated
    }

    private fun wrap(passphrase: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        return byteArrayOf(ENVELOPE_VERSION) + cipher.iv + cipher.doFinal(passphrase)
    }

    private fun unwrap(envelope: ByteArray): ByteArray {
        require(envelope.size > 1 + IV_BYTES) { "Chave do banco inválida" }
        require(envelope[0] == ENVELOPE_VERSION) { "Versão da chave do banco não suportada" }
        val iv = envelope.copyOfRange(1, 1 + IV_BYTES)
        val ciphertext = envelope.copyOfRange(1 + IV_BYTES, envelope.size)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (e: Exception) {
            // The Keystore key or the wrapped passphrase is gone/rotated:
            // the existing encrypted database cannot be opened safely.
            throw IllegalStateException("Não foi possível abrir a chave do banco", e)
        }
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES_NAME = "gymfiik_security"
        const val KEY_ALIAS = "gymfiik_db_wrap_v1"
        const val KEY_WRAPPED_PASSPHRASE = "wrapped_db_passphrase_v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val ENVELOPE_VERSION: Byte = 1
        const val IV_BYTES = 12
        const val TAG_BITS = 128
        const val KEY_SIZE_BITS = 256
        const val PASSPHRASE_BYTES = 32
        val LOCK = Any()
    }
}

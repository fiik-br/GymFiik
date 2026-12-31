package com.gymfiik.app.data.local

import android.annotation.SuppressLint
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
 * The Keystore key or the wrapped database passphrase cannot be used.
 *
 * This is deliberately distinct from a corrupted database: the encrypted
 * file is still intact and is never deleted by this class. The UI offers a
 * retry and, as a last resort, a backup restore that archives the old file
 * before rotating the key.
 */
class DatabaseKeyException(
    message: String = "Não foi possível desbloquear a chave do banco.",
    cause: Throwable? = null,
) : Exception(message, cause)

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
     *
     * When the stored envelope cannot be unwrapped (the Keystore entry was
     * invalidated, the app data was partially restored, the device lock
     * changed, ...), a [DatabaseKeyException] is thrown. Nothing is
     * deleted here: the encrypted database stays exactly where it is and
     * the user can still restore a `.gfk` backup.
     */
    @SuppressLint("UseKtx") // commit() síncrono: a chave precisa estar durável antes do banco.
    fun passphrase(): ByteArray = synchronized(LOCK) {
        val preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
        val stored = preferences.getString(KEY_WRAPPED_PASSPHRASE, null)
        if (stored != null) {
            val envelope = try {
                Base64.decode(stored, Base64.NO_WRAP)
            } catch (e: IllegalArgumentException) {
                throw DatabaseKeyException(cause = e)
            }
            return unwrap(envelope)
        }

        val generated = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val envelope = Base64.encodeToString(wrap(generated), Base64.NO_WRAP)
        // commit() is intentional: the database must not be created before
        // the wrapped passphrase is durably persisted.
        if (!preferences.edit().putString(KEY_WRAPPED_PASSPHRASE, envelope).commit()) {
            throw DatabaseKeyException("Não foi possível salvar a chave do banco.")
        }
        generated
    }

    /**
     * Drops the wrapped passphrase and the Keystore entry so a brand-new
     * key is created on the next call.
     *
     * This is the last resort of the recovery flow and it never touches
     * the database files: the caller is expected to archive them first, so
     * the encrypted bytes are preserved even when they can no longer be
     * opened.
     */
    @SuppressLint("UseKtx") // commit() síncrono: o retorno de sucesso é verificado.
    fun resetKeyMaterial() = synchronized(LOCK) {
        val cleared = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
            .edit().remove(KEY_WRAPPED_PASSPHRASE).commit()
        if (!cleared) {
            throw DatabaseKeyException("Não foi possível redefinir a chave do banco.")
        }
        // The alias itself is not needed anymore (the wrapped envelope is
        // gone), but a failure here must not block the recovery: the next
        // passphrase simply wraps a new random value with the same key.
        runCatching {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }.deleteEntry(keyAlias)
        }
    }

    private fun wrap(passphrase: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        return byteArrayOf(ENVELOPE_VERSION) + cipher.iv + cipher.doFinal(passphrase)
    }

    private fun unwrap(envelope: ByteArray): ByteArray {
        if (envelope.size <= 1 + IV_BYTES) {
            throw DatabaseKeyException("A chave do banco está corrompida.")
        }
        if (envelope[0] != ENVELOPE_VERSION) {
            throw DatabaseKeyException("A versão da chave do banco não é suportada.")
        }
        val iv = envelope.copyOfRange(1, 1 + IV_BYTES)
        val ciphertext = envelope.copyOfRange(1 + IV_BYTES, envelope.size)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (e: DatabaseKeyException) {
            throw e
        } catch (e: Exception) {
            // The Keystore key or the wrapped passphrase is gone/rotated:
            // the existing encrypted database cannot be opened safely.
            throw DatabaseKeyException(cause = e)
        }
    }

    private fun secretKey(): SecretKey {
        val keyStore = try {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        } catch (e: Exception) {
            throw DatabaseKeyException("O armazenamento de chaves do aparelho está indisponível.", e)
        }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        return try {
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
            generator.generateKey()
        } catch (e: Exception) {
            throw DatabaseKeyException("O armazenamento de chaves do aparelho está indisponível.", e)
        }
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

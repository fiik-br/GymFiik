package com.gymfiik.app.data.backup

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** A senha digitada não abre o arquivo (ou ele foi alterado). */
class InvalidBackupPasswordException :
    Exception("Senha incorreta ou arquivo corrompido")

/** O arquivo não é um backup do GymFiik (cabeçalho/versão inválidos). */
class CorruptBackupException(message: String) : Exception(message)

/**
 * Password-based encryption of the backup document — the whole app data
 * in one file that only opens with the chosen password.
 *
 * Format (`GFK1`): 4 magic bytes + 1 version byte + 16-byte random salt
 * + 12-byte random IV + AES-256-GCM ciphertext (tag appended by GCM).
 * The key is derived per file from the password with PBKDF2-HMAC-SHA256;
 * nothing about the password is ever stored. GCM makes any wrong
 * password or tampering fail the authentication tag cleanly — a restore
 * can never import garbage silently.
 */
object BackupCrypto {

    private val MAGIC = "GFK1".toByteArray()
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_LENGTH = 16
    private const val IV_LENGTH = 12
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 310_000
    // 4 magic bytes ("GFK1") + 1 version byte + salt + IV.
    private const val HEADER_LENGTH = 4 + 1 + SALT_LENGTH + IV_LENGTH

    private val random = SecureRandom()

    /** Encrypts [plaintext] with the key derived from [password]. */
    fun encrypt(plaintext: ByteArray, password: CharArray): ByteArray {
        val salt = ByteArray(SALT_LENGTH).also(random::nextBytes)
        val iv = ByteArray(IV_LENGTH).also(random::nextBytes)
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)

        return MAGIC + byteArrayOf(FORMAT_VERSION) + salt + iv + ciphertext
    }

    /**
     * Decrypts a [GFK1][encrypt] document. Throws
     * [InvalidBackupPasswordException] for a wrong password or tampered
     * content and [CorruptBackupException] for a file that is not a
     * GymFiik backup (or a future version).
     */
    fun decrypt(input: ByteArray, password: CharArray): ByteArray {
        if (input.size <= HEADER_LENGTH || !input.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw CorruptBackupException("Arquivo de backup inválido")
        }
        if (input[MAGIC.size] != FORMAT_VERSION) {
            throw CorruptBackupException("Versão do backup não suportada")
        }
        val salt = input.copyOfRange(MAGIC.size + 1, MAGIC.size + 1 + SALT_LENGTH)
        val ivStart = MAGIC.size + 1 + SALT_LENGTH
        val iv = input.copyOfRange(ivStart, ivStart + IV_LENGTH)
        val ciphertext = input.copyOfRange(HEADER_LENGTH, input.size)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return try {
            cipher.doFinal(ciphertext)
        } catch (e: Exception) {
            // GCM authentication failure: wrong password or bit rot —
            // both mean "this file will not open with this password".
            throw InvalidBackupPasswordException()
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val key = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(key, "AES")
    }
}

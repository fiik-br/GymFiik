package com.gymfiik.app.data.backup

import java.util.Base64
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** A senha automática é reversível apenas com a chave do cofre do aparelho. */
class BackupPasswordCipherTest {

    private val key = SecretKeySpec(ByteArray(32) { (it + 7).toByte() }, "AES")
    private val otherKey = SecretKeySpec(ByteArray(32) { (it + 19).toByte() }, "AES")
    private val password = "GymF77k!".toCharArray()

    @Test
    fun wrapThenUnwrapReturnsTheSamePassword() {
        val cipher = BackupPasswordCipher(key)
        val envelope = cipher.wrap(password)

        assertArrayEquals(password, cipher.unwrap(envelope))
    }

    @Test
    fun eachWrapUsesAFreshIv() {
        val cipher = BackupPasswordCipher(key)
        assertTrue(cipher.wrap(password).contentEquals(cipher.wrap(password)).not())
    }

    @Test
    fun envelopeHasVersionAndIv() {
        val envelope = BackupPasswordCipher(key).wrap(password)
        assertEquals(1.toByte(), envelope[0])
        assertTrue(envelope.size > 1 + 12 + password.size)
        // O envelope é binário e não contém a senha em texto.
        assertFalse(
            String(envelope, Charsets.UTF_8).contains(String(password)),
        )
    }

    @Test
    fun anotherKeyCannotUnwrap() {
        val envelope = BackupPasswordCipher(key).wrap(password)
        assertThrows(InvalidBackupEnvelopeException::class.java) {
            BackupPasswordCipher(otherKey).unwrap(envelope)
        }
    }

    @Test
    fun tamperedEnvelopeIsRejected() {
        val envelope = BackupPasswordCipher(key).wrap(password)
        envelope[envelope.lastIndex] = (envelope.last().toInt() xor 1).toByte()
        assertThrows(InvalidBackupEnvelopeException::class.java) {
            BackupPasswordCipher(key).unwrap(envelope)
        }
    }

    @Test
    fun truncatedEnvelopeIsRejected() {
        assertThrows(InvalidBackupEnvelopeException::class.java) {
            BackupPasswordCipher(key).unwrap(byteArrayOf(1, 2, 3))
        }
    }

    @Test
    fun envelopeIsBase64Friendly() {
        val envelope = BackupPasswordCipher(key).wrap(password)
        val decoded = Base64.getDecoder().decode(Base64.getEncoder().encodeToString(envelope))
        assertArrayEquals(envelope, decoded)
    }

}

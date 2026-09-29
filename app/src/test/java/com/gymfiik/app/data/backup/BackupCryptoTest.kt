package com.gymfiik.app.data.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupCryptoTest {

    private val secret = "senhã!Forte-123".toCharArray()

    @Test
    fun `encrypt then decrypt returns the same bytes`() {
        val plaintext = "{\"app\":\"gymfiik\"}".toByteArray()
        val ciphertext = BackupCrypto.encrypt(plaintext, secret)
        val decrypted = BackupCrypto.decrypt(ciphertext, secret)
        assertArrayEquals(plaintext, decrypted)
    }

    @Test
    fun `wrong password throws InvalidBackupPasswordException`() {
        val ciphertext = BackupCrypto.encrypt("dado secreto".toByteArray(), secret)
        try {
            BackupCrypto.decrypt(ciphertext, "errada".toCharArray())
            fail("deveria ter recusado a senha errada")
        } catch (e: InvalidBackupPasswordException) {
            // esperado: mensagem clara para a UI
            assertTrue(e.message!!.contains("senha", ignoreCase = true))
        }
    }

    @Test
    fun `tampered ciphertext is rejected`() {
        val ciphertext = BackupCrypto.encrypt("dado secreto".toByteArray(), secret)
        ciphertext[ciphertext.size / 2] = (ciphertext[ciphertext.size / 2].toInt() xor 0x5A).toByte()
        try {
            BackupCrypto.decrypt(ciphertext, secret)
            fail("arquivo adulterado deveria ser recusado")
        } catch (e: Exception) {
            assertTrue(
                e is InvalidBackupPasswordException || e is CorruptBackupException
            )
        }
    }

    @Test
    fun `garbage input throws CorruptBackupException`() {
        val garbage = ByteArray(64) { it.toByte() }
        try {
            BackupCrypto.decrypt(garbage, secret)
            fail("entrada sem cabeçalho válido deveria ser recusada")
        } catch (e: CorruptBackupException) {
            assertEquals("Arquivo de backup inválido", e.message)
        }
    }

    @Test
    fun `same content and password produce different files`() {
        val plaintext = "conteudo igual".toByteArray()
        val first = BackupCrypto.encrypt(plaintext, secret)
        val second = BackupCrypto.encrypt(plaintext, secret)
        // salt e IV aleatórios por arquivo: dois backups nunca são idênticos
        assertNotEquals(first.toList(), second.toList())
        assertArrayEquals(
            plaintext,
            BackupCrypto.decrypt(second, secret),
        )
    }
}

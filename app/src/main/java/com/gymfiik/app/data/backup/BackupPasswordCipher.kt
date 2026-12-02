package com.gymfiik.app.data.backup

import java.io.IOException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Envelope inválido: chave errada, bytes alterados ou formato desconhecido. */
class InvalidBackupEnvelopeException :
    IOException("Não foi possível abrir a senha guardada")

/**
 * Cifra a senha dos backups automáticos com uma chave AES-256-GCM.
 *
 * Diferente do `.gfk` (cifrado com uma senha digitada), aqui a senha precisa
 * ser recuperável sem intervenção do usuário. Ela fica cifrada com uma chave
 * não exportável do Android Keystore e só é descriptografada no momento de
 * gerar um backup. A classe recebe a chave por injeção para que a criptografia
 * seja testável na JVM, sem Keystore.
 *
 * Formato: versão (1 byte) + IV (12 bytes) + ciphertext com tag GCM.
 */
class BackupPasswordCipher(private val key: SecretKey) {

    fun wrap(password: CharArray): ByteArray {
        // O IV é gerado pela própria chave (Keystore exige IV aleatório
        // fornecido pelo sistema): por isso ele é lido de volta do cipher.
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(String(password).toByteArray(Charsets.UTF_8))
        return byteArrayOf(VERSION) + iv + ciphertext
    }

    fun unwrap(envelope: ByteArray): CharArray {
        if (envelope.size <= VERSION_AND_IV_BYTES) throw InvalidBackupEnvelopeException()
        if (envelope[0] != VERSION) throw InvalidBackupEnvelopeException()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                key,
                GCMParameterSpec(TAG_BITS, envelope.copyOfRange(1, VERSION_AND_IV_BYTES)),
            )
            String(cipher.doFinal(envelope.copyOfRange(VERSION_AND_IV_BYTES, envelope.size)), Charsets.UTF_8)
                .toCharArray()
        } catch (e: Exception) {
            throw InvalidBackupEnvelopeException().also { it.initCause(e) }
        }
    }

    private companion object {
        const val VERSION: Byte = 1
        const val IV_BYTES = 12
        const val VERSION_AND_IV_BYTES = 1 + IV_BYTES
        const val TAG_BITS = 128
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

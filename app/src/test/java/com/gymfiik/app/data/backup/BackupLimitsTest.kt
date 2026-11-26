package com.gymfiik.app.data.backup

import java.io.ByteArrayInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class BackupLimitsTest {

    @Test
    fun `readAtMost returns the whole document when it fits`() {
        val payload = ByteArray(1_024) { it.toByte() }

        val read = ByteArrayInputStream(payload).readAtMost(1_024)

        assertArrayEquals(payload, read)
    }

    @Test
    fun `readAtMost accepts an empty stream`() {
        assertEquals(0, ByteArrayInputStream(ByteArray(0)).readAtMost(10).size)
    }

    @Test
    fun `readAtMost rejects a document one byte over the limit`() {
        try {
            ByteArrayInputStream(ByteArray(11)).readAtMost(10)
            fail("deveria recusar o arquivo acima do teto")
        } catch (e: BackupTooLargeException) {
            // esperado: nada é devolvido para a tela
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `readAtMost rejects a non-positive limit`() {
        ByteArrayInputStream(ByteArray(1)).readAtMost(0)
    }

    @Test
    fun `export accepts the exact limit and rejects one byte over`() {
        validateBackupDocumentSize(1_024, maxBytes = 1_024)
        try {
            validateBackupDocumentSize(1_025, maxBytes = 1_024)
            fail("exportação acima do teto de importação deveria ser recusada")
        } catch (e: BackupTooLargeException) {
            // esperado: nenhum arquivo inimportável é oferecido para salvar
        }
    }
}

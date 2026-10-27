package com.gymfiik.app.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DatabaseEncryptionTest {

    @Test
    fun `plaintext sqlite database is detected by its header`() {
        val file = File.createTempFile("plain", ".db")
        try {
            file.writeBytes("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII) + ByteArray(64))
            assertTrue(isPlaintextSqliteDatabase(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `encrypted database with random header is not plaintext`() {
        val file = File.createTempFile("encrypted", ".db")
        try {
            // SQLCipher encrypts the header with a random salt; any header
            // that does not match the SQLite magic must be treated as encrypted.
            file.writeBytes(ByteArray(100) { (it * 31 + 7).toByte() })
            assertFalse(isPlaintextSqliteDatabase(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `short file is not plaintext`() {
        val file = File.createTempFile("short", ".db")
        try {
            file.writeBytes(byteArrayOf('S'.code.toByte(), 'Q'.code.toByte()))
            assertFalse(isPlaintextSqliteDatabase(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `missing file is not plaintext`() {
        val file = File.createTempFile("missing", ".db")
        file.delete()
        assertFalse(isPlaintextSqliteDatabase(file))
    }
}

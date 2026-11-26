package com.gymfiik.app.data.backup

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupPayloadSecurityTest {

    @Test
    fun unsupportedPayloadVersionIsRejected() {
        val bytes = validRoot().put("version", 2).toString().toByteArray()

        assertThrows(CorruptBackupException::class.java) { parseBackupPayload(bytes) }
    }

    @Test
    fun everyRequiredArrayMustBePresentWithTheRightType() {
        val missing = validRoot().apply { remove("metrics") }.toString().toByteArray()
        val wrongType = validRoot().put("metrics", JSONObject()).toString().toByteArray()

        assertThrows(CorruptBackupException::class.java) { parseBackupPayload(missing) }
        assertThrows(CorruptBackupException::class.java) { parseBackupPayload(wrongType) }
    }

    @Test
    fun excessiveNestingIsRejectedBeforeTheRecursiveParser() {
        val bytes = ("[".repeat(33) + "]".repeat(33)).toByteArray()

        assertThrows(CorruptBackupException::class.java) { parseBackupPayload(bytes) }
    }

    @Test
    fun excessiveContainerCountIsRejectedBeforeBuildingTheJsonTree() {
        val json = buildString {
            append('[')
            repeat(100_001) { index ->
                if (index > 0) append(',')
                append("{}")
            }
            append(']')
        }

        assertThrows(CorruptBackupException::class.java) { parseBackupPayload(json.toByteArray()) }
    }

    @Test
    fun malformedJsonErrorDoesNotExposeDecryptedContent() {
        val secret = "PESO_E_MEDIDA_SIGILOSA"
        val malformed = """{"secret":"$secret","exercises":[ }""".toByteArray()

        val failure = assertThrows(CorruptBackupException::class.java) {
            parseBackupPayload(malformed)
        }

        assertFalse(failure.message.orEmpty().contains(secret))
        assertNull(failure.cause)
    }

    private fun validRoot() = JSONObject().apply {
        put("version", 1)
        put("exportedAt", 1_700_000_000_000L)
        put("accentArgb", 0xFF48C7FF.toInt())
        put("exercises", org.json.JSONArray())
        put("templates", org.json.JSONArray())
        put("templateExercises", org.json.JSONArray())
        put("sessions", org.json.JSONArray())
        put("sessionExercises", org.json.JSONArray())
        put("sets", org.json.JSONArray())
        put("metrics", org.json.JSONArray())
        put("photos", org.json.JSONArray())
    }
}

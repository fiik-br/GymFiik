package com.gymfiik.app.data.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPasswordPolicyTest {

    @Test
    fun `accepts passwords inside the range`() {
        assertNull(BackupPasswordPolicy.validate("a".repeat(BackupPasswordPolicy.MIN_LENGTH)))
        assertNull(BackupPasswordPolicy.validate("a".repeat(BackupPasswordPolicy.MAX_LENGTH)))
    }

    @Test
    fun `rejects short passwords`() {
        assertNotNull(
            BackupPasswordPolicy.validate("a".repeat(BackupPasswordPolicy.MIN_LENGTH - 1))
        )
    }

    @Test
    fun `rejects passwords over the maximum`() {
        assertNotNull(
            BackupPasswordPolicy.validate("a".repeat(BackupPasswordPolicy.MAX_LENGTH + 1))
        )
        assertTrue(
            BackupPasswordPolicy.isTooLong(
                "a".repeat(BackupPasswordPolicy.MAX_LENGTH + 1)
            )
        )
        assertFalse(
            BackupPasswordPolicy.isTooLong(
                "a".repeat(BackupPasswordPolicy.MAX_LENGTH)
            )
        )
    }
}

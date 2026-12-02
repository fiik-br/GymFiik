package com.gymfiik.app.data.backup

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Cofre real do Android Keystore, com aliases isolados dos dados do usuário. */
@RunWith(AndroidJUnit4::class)
class BackupPasswordVaultInstrumentedTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferencesName = "gymfiik_backup_vault_test"
    private val keyAlias = "gymfiik_auto_backup_test_v1"

    private fun vault() = BackupPasswordVault(
        context,
        preferencesName = preferencesName,
        keyAlias = keyAlias,
    )

    @Test
    fun passwordIsSavedWrappedAndSurvivesANewInstance() {
        val vault = vault()
        vault.clear()
        assertFalse(vault.hasPassword())

        val password = "GymF77k!".toCharArray()
        vault.setPassword(password)
        assertTrue(vault.hasPassword())

        val stored = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
            .getString("wrapped_auto_backup_password_v1", null)
        assertNotNull(stored)
        assertFalse(stored!!.contains("GymF77k"))

        assertArrayEquals(password, vault().readPassword())

        vault.clear()
        assertFalse(vault.hasPassword())
    }
}

package com.gymfiik.app.data.local

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore

/**
 * Exercises the real Android Keystore: the database passphrase must be
 * random, stable across app launches, and persisted only wrapped.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseKeyStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val preferencesName = "test_gymfiik_security"
    private val keyAlias = "test_gymfiik_db_wrap_v1"

    @Before
    fun cleanState() {
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
            .edit().clear().commit()
        keyStore().deleteEntry(keyAlias)
    }

    @After
    fun removeKey() {
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
            .edit().clear().commit()
        keyStore().deleteEntry(keyAlias)
    }

    @Test
    fun passphraseIsRandomAndStableAcrossInstances() {
        val first = DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()
        val second = DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()

        assertEquals(32, first.size)
        assertArrayEquals(first, second)
    }

    @Test
    fun storedEnvelopeDoesNotContainTheRawPassphrase() {
        val passphrase = DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()

        val stored = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
            .getString("wrapped_db_passphrase_v1", null)
        assertNotNull(stored)

        val envelope = Base64.decode(stored, Base64.NO_WRAP)
        assertEquals(1, envelope[0].toInt())
        // version + 12-byte GCM IV + ciphertext/tag.
        assertTrue(envelope.size > 1 + 12)
        assertFalse(envelope.containsSubsequence(passphrase))
    }

    @Test
    fun differentKeyStoresGenerateDifferentPassphrases() {
        val first = DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()
        keyStore().deleteEntry(keyAlias)
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
            .edit().clear().commit()

        val second = DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun brokenEnvelopeFailsWithTypedErrorAndKeepsTheStoredValue() {
        DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()
        val preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
        // version + an IV but no room for the GCM tag: cannot be unwrapped.
        val broken = Base64.encodeToString(byteArrayOf(1, 2, 3, 4, 5), Base64.NO_WRAP)
        preferences.edit().putString("wrapped_db_passphrase_v1", broken).commit()

        val failure = assertThrows(DatabaseKeyException::class.java) {
            DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()
        }
        assertTrue(failure.message!!.contains("chave", ignoreCase = true))
        assertEquals(
            broken,
            preferences.getString("wrapped_db_passphrase_v1", null),
        )
    }

    @Test
    fun resetKeyMaterialAllowsAFreshPassphrase() {
        val first = DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()
        DatabaseKeyStore(context, preferencesName, keyAlias).resetKeyMaterial()

        assertFalse(
            context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
                .contains("wrapped_db_passphrase_v1")
        )
        val second = DatabaseKeyStore(context, preferencesName, keyAlias).passphrase()
        assertEquals(32, second.size)
        assertFalse(first.contentEquals(second))
    }

    private fun keyStore(): KeyStore =
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun ByteArray.containsSubsequence(other: ByteArray): Boolean {
        if (other.isEmpty() || other.size > size) return false
        for (start in 0..size - other.size) {
            if (copyOfRange(start, start + other.size).contentEquals(other)) return true
        }
        return false
    }
}

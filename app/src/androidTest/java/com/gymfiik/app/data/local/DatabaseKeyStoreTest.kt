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

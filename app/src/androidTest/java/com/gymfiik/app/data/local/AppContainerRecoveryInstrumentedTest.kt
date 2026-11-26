package com.gymfiik.app.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.AppContainer
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppContainerRecoveryInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "container_recovery_${UUID.randomUUID()}.db"
    private val keyStore: DatabaseKeyStore get() = DatabaseKeyStore(context)
    private var archived: File? = null

    @Before
    fun cleanState() {
        context.deleteDatabase(databaseName)
        keyStore.resetKeyMaterial()
        DatabaseEncryption.loadLibrary()
    }

    @After
    fun removeState() {
        context.deleteDatabase(databaseName)
        archived?.let { file ->
            listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                File(file.path + suffix).delete()
            }
        }
        keyStore.resetKeyMaterial()
    }

    @Test
    fun nonKeyOpeningFailureIsGatedAndRecoveryPreservesCurrentKeyMaterial() {
        val originalPassphrase = keyStore.passphrase()
        val first = AppContainer(context, databaseName)
        runBlocking { first.database.exerciseDao().getAll() }
        first.database.close()

        keyStore.resetKeyMaterial()
        val currentPassphrase = keyStore.passphrase()
        val envelopeBefore = context.getSharedPreferences("gymfiik_security", Context.MODE_PRIVATE)
            .getString("wrapped_db_passphrase_v1", null)
        val failing = AppContainer(context, databaseName)

        assertThrows(Exception::class.java) { failing.database }

        archived = failing.prepareBackupRestoreAfterFailure(resetKeyMaterial = false)

        assertNotNull(archived)
        val envelopeAfter = context.getSharedPreferences("gymfiik_security", Context.MODE_PRIVATE)
            .getString("wrapped_db_passphrase_v1", null)
        assertEquals(envelopeBefore, envelopeAfter)
        assertArrayEquals(currentPassphrase, keyStore.passphrase())

        val opened = SQLiteDatabase.openDatabase(
            archived!!.path,
            originalPassphrase,
            null as SQLiteDatabase.CursorFactory?,
            SQLiteDatabase.OPEN_READONLY,
            null,
        )
        try {
            opened.query("SELECT count(*) FROM exercises").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue("banco arquivado perdeu os dados", cursor.getInt(0) > 0)
            }
        } finally {
            opened.close()
        }
    }
}

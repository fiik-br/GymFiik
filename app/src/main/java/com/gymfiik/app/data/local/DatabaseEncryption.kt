package com.gymfiik.app.data.local

import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File

/** Cabeçalho de um arquivo SQLite comum (não criptografado). */
private val SQLITE_PLAINTEXT_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

/**
 * True when [file] starts with the standard SQLite header. SQLCipher
 * encrypts the header too (random salt), so an encrypted database never
 * matches this check.
 */
internal fun isPlaintextSqliteDatabase(file: File): Boolean {
    if (!file.isFile || file.length() < SQLITE_PLAINTEXT_HEADER.size) return false
    val header = ByteArray(SQLITE_PLAINTEXT_HEADER.size)
    file.inputStream().use { input ->
        var offset = 0
        while (offset < header.size) {
            val read = input.read(header, offset, header.size - offset)
            if (read == -1) return false
            offset += read
        }
    }
    return header.contentEquals(SQLITE_PLAINTEXT_HEADER)
}

/**
 * Encryption/migration support for the Room database.
 *
 * Fresh installs are created directly by SQLCipher. Users upgrading from
 * a version that stored `gymfiik.db` in plaintext are migrated once:
 * the plaintext database is attached read-only and copied (schema,
 * indexes, triggers, data and `user_version`) into a new SQLCipher file
 * with `sqlcipher_export`. The encrypted file is verified with
 * `integrity_check` before it replaces the plaintext one, and a crash
 * between the delete and the rename is recovered on the next launch.
 */
object DatabaseEncryption {

    private const val ENCRYPTING_SUFFIX = ".encrypting"
    private val DATABASE_SUFFIXES = listOf("", "-wal", "-shm", "-journal")

    /** Loads the SQLCipher JNI library; safe to call more than once. */
    fun loadLibrary() {
        System.loadLibrary("sqlcipher")
    }

    /**
     * Migrates [databaseName] from plaintext to SQLCipher when needed.
     * Does nothing when the file is absent (fresh install) or already
     * encrypted.
     */
    @Synchronized
    fun migrateIfNeeded(context: Context, databaseName: String, passphrase: ByteArray) {
        val databaseFile = context.getDatabasePath(databaseName)
        val parent = databaseFile.parentFile ?: return
        parent.mkdirs()

        val encryptedTemp = File(parent, databaseFile.name + ENCRYPTING_SUFFIX)
        recoverInterruptedMigration(databaseFile, encryptedTemp)

        if (!isPlaintextSqliteDatabase(databaseFile)) {
            encryptedTemp.delete()
            return
        }

        loadLibrary()
        encryptedTemp.delete()

        val encrypted = SQLiteDatabase.openOrCreateDatabase(encryptedTemp, passphrase, null, null, null)
        try {
            encrypted.rawExecSQL(
                "ATTACH DATABASE ? AS plaintext KEY ''",
                databaseFile.absolutePath,
            )
            encrypted.rawExecSQL("SELECT sqlcipher_export('main', 'plaintext')")
            copyUserVersion(encrypted)
            encrypted.rawExecSQL("DETACH DATABASE plaintext")
            check(integrityOk(encrypted)) { "Falha ao verificar o banco criptografado" }
            encrypted.rawExecSQL("PRAGMA main.wal_checkpoint(TRUNCATE)")
            encrypted.rawExecSQL("PRAGMA main.journal_mode = DELETE")
        } finally {
            encrypted.close()
        }

        // The export is verified: from here the plaintext file is obsolete.
        deleteDatabaseFiles(databaseFile)
        check(encryptedTemp.renameTo(databaseFile)) {
            "Não foi possível concluir a migração do banco"
        }
        deleteDatabaseFiles(encryptedTemp)
    }

    private fun recoverInterruptedMigration(databaseFile: File, encryptedTemp: File) {
        if (!databaseFile.exists() && encryptedTemp.exists()) {
            check(encryptedTemp.renameTo(databaseFile)) {
                "Não foi possível recuperar a migração do banco"
            }
        }
    }

    private fun copyUserVersion(database: SQLiteDatabase) {
        val version = database.query("PRAGMA plaintext.user_version").use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
        database.rawExecSQL("PRAGMA main.user_version = $version")
    }

    private fun integrityOk(database: SQLiteDatabase): Boolean =
        database.query("PRAGMA main.integrity_check").use { cursor ->
            cursor.moveToFirst() && cursor.getString(0) == "ok"
        }

    private fun deleteDatabaseFiles(databaseFile: File) {
        DATABASE_SUFFIXES.forEach { suffix -> File(databaseFile.path + suffix).delete() }
    }
}

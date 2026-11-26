package com.gymfiik.app.data.local

import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
 *
 * After a successful migration the plaintext main file and every SQLite
 * sidecar (`-wal`, `-shm`, `-journal`) are deleted; the temporary
 * `.encrypting` file and its sidecars are removed as well. The same
 * cleanup runs on later launches when an already-encrypted database is
 * found, so leftovers from a crash cannot keep plaintext bytes around.
 */
object DatabaseEncryption {

    private const val ENCRYPTING_SUFFIX = ".encrypting"
    private const val RECOVERY_DIRECTORY = "database_recovery"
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
        val recovered = recoverInterruptedMigration(databaseFile, encryptedTemp)

        if (!isPlaintextSqliteDatabase(databaseFile)) {
            if (recovered) {
                // The main file was already verified before the crash. Any
                // sidecar left at the old plaintext path must not survive.
                deleteDatabaseSidecars(databaseFile)
            }
            deleteDatabaseFiles(encryptedTemp)
            return
        }

        loadLibrary()
        deleteDatabaseFiles(encryptedTemp)

        try {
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
        } catch (t: Throwable) {
            // The plaintext is still intact: failed temporaries are safe to drop.
            deleteDatabaseFiles(encryptedTemp)
            throw t
        }

        // The export is verified: from here the plaintext file is obsolete.
        // After this point the temporary is intentionally kept for crash recovery.
        deleteDatabaseFiles(databaseFile)
        check(encryptedTemp.renameTo(databaseFile)) {
            "Não foi possível concluir a migração do banco"
        }
        deleteDatabaseFiles(encryptedTemp)
    }

    private fun recoverInterruptedMigration(databaseFile: File, encryptedTemp: File): Boolean {
        if (databaseFile.exists() || !encryptedTemp.exists()) return false
        check(encryptedTemp.renameTo(databaseFile)) {
            "Não foi possível recuperar a migração do banco"
        }
        return true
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

    private fun deleteDatabaseSidecars(databaseFile: File) {
        DATABASE_SUFFIXES.filter { it.isNotEmpty() }
            .forEach { suffix -> File(databaseFile.path + suffix).delete() }
    }

    /**
     * Moves an unreadable encrypted database (main file plus `-wal`,
     * `-shm` and `-journal`) under `filesDir/database_recovery`, keeping
     * the exact bytes. Used when the Keystore key can no longer unwrap the
     * passphrase: the app needs a fresh database to restore a `.gfk`
     * backup, but the old one is preserved instead of deleted.
     *
     * The main file is moved last, so a failure while moving sidecars
     * leaves the database itself in place.
     *
     * @return the archived main file, or null when no database file exists.
     */
    @Synchronized
    fun archiveUnreadableDatabase(
        context: Context,
        databaseName: String,
        now: () -> Long = System::currentTimeMillis,
    ): File? {
        val databaseFile = context.getDatabasePath(databaseName)
        val hasAnyFile = DATABASE_SUFFIXES.any { File(databaseFile.path + it).exists() }
        if (!hasAnyFile) return null

        val recoveryDirectory = File(context.filesDir, RECOVERY_DIRECTORY).apply { mkdirs() }
        check(recoveryDirectory.isDirectory) {
            "Não foi possível preparar o diretório de recuperação"
        }

        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now()))
        val baseName = uniqueArchiveName(recoveryDirectory, "gymfiik-$stamp.db")

        // Dependents first: if one of them cannot be moved, the main
        // database stays untouched and the user can simply retry.
        DATABASE_SUFFIXES.filter { it.isNotEmpty() }.forEach { suffix ->
            val source = File(databaseFile.path + suffix)
            if (source.exists()) {
                check(source.renameTo(File(recoveryDirectory, baseName + suffix))) {
                    "Não foi possível arquivar ${source.name}"
                }
            }
        }

        if (!databaseFile.exists()) return null
        val archived = File(recoveryDirectory, baseName)
        check(databaseFile.renameTo(archived)) {
            "Não foi possível arquivar ${databaseFile.name}"
        }
        return archived
    }

    private fun uniqueArchiveName(directory: File, baseName: String): String {
        var candidate = baseName
        var counter = 1
        // Sidecars may already have been moved by an interrupted attempt.
        // Only a completed main file proves that this base name is occupied.
        while (File(directory, candidate).exists()) {
            candidate = baseName.removeSuffix(".db") + "-${counter++}.db"
        }
        return candidate
    }
}

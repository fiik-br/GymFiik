package com.gymfiik.app.data.backup

import java.io.File
import java.util.UUID

/**
 * Owns the transient copy of an exported backup that is shared through the
 * [androidx.core.content.FileProvider] (`cache/backup_share`).
 *
 * The file must outlive the `ACTION_SEND` chooser (the receiving app reads
 * the content URI asynchronously), so it is not deleted immediately after
 * the intent. Instead, copies older than [maxAgeMillis] are pruned when the
 * app starts and before each new export. The durable copy is the one the
 * user saved through the system document picker, outside the app sandbox.
 */
class BackupShareStore(
    private val directory: File,
    private val maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
    private val now: () -> Long = { System.currentTimeMillis() },
) {

    /** Creates the directory if needed, prunes stale copies and returns the new file. */
    fun prepare(fileName: String): File {
        directory.mkdirs()
        prune()
        val safeName = File(fileName).name
            .takeIf { it.isNotBlank() && it != "." && it != ".." }
            ?: DEFAULT_FILE_NAME
        // A previous recipient may keep its URI grant alive: never let a
        // later export overwrite the ciphertext behind that same URI.
        return File(directory, "${UUID.randomUUID()}-$safeName")
    }

    /** Deletes shareable copies older than [maxAgeMillis]. */
    fun prune() {
        val cutoff = now() - maxAgeMillis
        directory.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() <= cutoff) {
                file.delete()
            }
        }
    }

    companion object {
        /** One hour is enough for the chooser/receiving app to read the file. */
        const val DEFAULT_MAX_AGE_MILLIS = 60L * 60L * 1000L

        private const val DEFAULT_FILE_NAME = "gymfiik-backup.gfk"
    }
}

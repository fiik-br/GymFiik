package com.gymfiik.app.media

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Copies exercise photos into the app's internal storage so the catalog
 * never depends on the picked/captured image still existing in the
 * gallery or camera folder (spec rule: "persistir no banco apenas o
 * caminho/URI local").
 *
 * All stored paths belong to one of two managed locations:
 *  - `filesDir/exercise_images/` — the permanent copies persisted in the DB;
 *  - `cacheDir/exercise_capture/` — staging files a camera app writes to
 *    (shared via [FileProvider] because the camera is another process);
 *    they are deleted as soon as the capture is copied or discarded.
 *
 * Threading: methods perform disk IO and are blocking; callers should
 * invoke them from a background dispatcher. Failures throw [IOException]
 * so the caller can keep the form state intact and show a message.
 */
class ExerciseImageStore(
    private val context: Context,
    private val maxImageBytes: Int = MAX_STORED_IMAGE_BYTES,
) {

    init {
        require(maxImageBytes > 0) { "O limite da imagem deve ser positivo" }
    }

    /** Name used for the permanent image directory inside [Context.filesDir]. */
    private val imageDirectory: File
        get() = File(context.filesDir, IMAGE_DIR_NAME).apply { mkdirs() }

    /**
     * Copies the image behind [uri] (gallery photo-picker result or camera
     * staging file) into `filesDir/exercise_images/` under a fresh name.
     *
     * @return the absolute path of the stored copy — the exact string to
     * persist in [com.gymfiik.app.domain.model.Exercise.photoUri].
     * @throws IOException when the source cannot be opened or the copy
     * fails; on failure no leftover file is kept.
     */
    fun copyToInternalStorage(uri: Uri): String {
        val source = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Não foi possível abrir a imagem")
        val target = File(imageDirectory, "${UUID.randomUUID()}$IMAGE_EXTENSION")
        try {
            source.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > maxImageBytes) {
                            throw IOException("A imagem excede o limite de $maxImageBytes bytes")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return target.absolutePath
    }

    /**
     * Best-effort deletion of a stored image (used when a photo is
     * replaced or removed on save). Missing files are ignored; paths
     * outside the app's managed directories are never touched.
     */
    fun deleteIfExists(path: String) {
        if (path.isBlank()) return
        val file = File(path)
        if (!file.isFile || !isInsideManagedStorage(file)) return
        file.delete()
    }

    /**
     * Strict variant used by custom-exercise deletion. Unlike the best-effort
     * cleanup above, an existing managed file that cannot be deleted aborts
     * the caller's database transaction instead of leaving a partial result.
     */
    @Throws(IOException::class)
    fun deleteManaged(path: String) {
        if (path.isBlank()) return
        val file = File(path)
        if (!file.isFile || !isInsideManagedStorage(file)) return
        if (!file.delete()) throw IOException("Não foi possível excluir a foto do exercício")
    }

    /**
     * Reads the stored copy behind [path] for the encrypted backup, or
     * null when the file is gone (the exercise keeps its record, the
     * backup simply carries no image for it).
     */
    fun readStoredImage(path: String): ByteArray? {
        if (path.isBlank()) return null
        if (path.startsWith("asset:")) {
            val assetPath = path.removePrefix("asset:")
            return try {
                context.assets.open(assetPath).use { it.readBytes() }
            } catch (e: IOException) {
                null
            }
        }
        val file = File(path)
        if (!file.isFile || !isInside(file, File(context.filesDir, IMAGE_DIR_NAME))) return null
        return try {
            file.readBytes()
        } catch (e: IOException) {
            null
        }
    }

    /**
     * Writes a photo coming from a restored backup into the permanent
     * image directory under a fresh name — device paths never match,
     * so the restore maps old paths to the returned new one.
     */
    fun writeRestoredImage(bytes: ByteArray): String {
        val target = File(imageDirectory, "${UUID.randomUUID()}$IMAGE_EXTENSION")
        target.writeBytes(bytes)
        return target.absolutePath
    }

    /** Drops camera staging abandoned by process death, never a recent capture. */
    fun pruneCaptureStaging(
        maxAgeMillis: Long = DEFAULT_CAPTURE_MAX_AGE_MILLIS,
        now: () -> Long = System::currentTimeMillis,
    ) {
        val cutoff = now() - maxAgeMillis
        File(context.cacheDir, CAPTURE_DIR_NAME).listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() <= cutoff) file.delete()
        }
    }

    /** Creates a fresh staging file the camera app will write into. */
    fun newCaptureStagingFile(): File {
        val directory = File(context.cacheDir, CAPTURE_DIR_NAME).apply { mkdirs() }
        return File(directory, "${UUID.randomUUID()}$IMAGE_EXTENSION")
    }

    /**
     * Content [Uri] through which the (own-process) [FileProvider] shares a
     * staging file with the external camera app; the manifest provider and
     * `res/xml/file_paths.xml` must match this authority.
     */
    fun shareableUriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.$FILE_PROVIDER_SUFFIX", file)

    private fun isInsideManagedStorage(file: File): Boolean =
        isInside(file, File(context.filesDir, IMAGE_DIR_NAME)) ||
            isInside(file, File(context.cacheDir, CAPTURE_DIR_NAME))

    /** Canonical containment also rejects `..` and symlink escapes. */
    private fun isInside(file: File, root: File): Boolean = try {
        val canonicalRoot = root.canonicalFile
        val canonicalFile = file.canonicalFile
        canonicalFile != canonicalRoot && canonicalFile.toPath().startsWith(canonicalRoot.toPath())
    } catch (_: Exception) {
        false
    }

    private companion object {
        const val MAX_STORED_IMAGE_BYTES = 32 * 1024 * 1024
        const val DEFAULT_CAPTURE_MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L
        const val IMAGE_DIR_NAME = "exercise_images"
        const val CAPTURE_DIR_NAME = "exercise_capture"
        const val IMAGE_EXTENSION = ".jpg"
        const val FILE_PROVIDER_SUFFIX = "fileprovider"
    }
}

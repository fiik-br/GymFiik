package com.gymfiik.app.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.CompressFormat
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToInt

enum class ProfileImageKind(val maxDimension: Int) {
    PHOTO(512),
    BANNER(1600),
}

/**
 * Stores bounded JPEG profile images under `filesDir/profile_images`.
 * Methods perform blocking IO and must be called off the main thread.
 */
class ProfileImageStore(
    private val context: Context,
    private val maxImageBytes: Int = MAX_SOURCE_BYTES,
) {
    init {
        require(maxImageBytes > 0) { "O limite da imagem deve ser positivo" }
    }

    private val imageDirectory: File
        get() = File(context.filesDir, IMAGE_DIR_NAME).apply {
            if (!isDirectory && !mkdirs()) {
                throw IOException("Não foi possível criar o diretório de imagens")
            }
        }

    /**
     * Imports and resizes an image without enlarging it, returning the
     * absolute path of the new managed JPEG.
     */
    @Throws(IOException::class)
    fun importImage(uri: Uri, kind: ProfileImageKind): String {
        val source = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Não foi possível abrir a imagem")
        val bytes = source.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                if (output.size() > maxImageBytes) throw IOException("Imagem muito grande")
            }
            output.toByteArray()
        }
        if (bytes.isEmpty()) throw IOException("Imagem vazia")
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IOException("Imagem inválida")

        try {
            val resized = bitmap.resizeWithin(kind.maxDimension)
            try {
                val target = File(
                    imageDirectory,
                    "${kind.name.lowercase()}-${UUID.randomUUID()}.jpg",
                )
                try {
                    FileOutputStream(target).use { output ->
                        if (!resized.compress(CompressFormat.JPEG, 88, output)) {
                            throw IOException("Não foi possível gravar a imagem")
                        }
                    }
                    return target.absolutePath
                } catch (e: Exception) {
                    target.delete()
                    throw e
                }
            } finally {
                if (resized !== bitmap) resized.recycle()
            }
        } finally {
            bitmap.recycle()
        }
    }

    /** Returns bytes only for a canonical file inside the managed directory. */
    fun read(path: String, kind: ProfileImageKind): ByteArray? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.isFile || !isManagedProfileFile(file)) return null
        return try {
            file.readBytes()
        } catch (_: IOException) {
            null
        }
    }

    /**
     * Writes the exact bytes of a restored backup into a fresh managed JPEG,
     * returning its absolute path. Device paths are never reused; on failure
     * no partial file is left behind.
     */
    fun writeRestoredImage(bytes: ByteArray, kind: ProfileImageKind): String {
        val target = File(imageDirectory, "${kind.name.lowercase()}-${UUID.randomUUID()}.jpg")
        try {
            target.writeBytes(bytes)
            return target.absolutePath
        } catch (e: Exception) {
            target.delete()
            throw e
        }
    }

    /** Best-effort deletion limited to canonical files in the managed directory. */
    fun delete(path: String) {
        if (path.isBlank()) return
        val file = File(path)
        if (!file.isFile || !isManagedProfileFile(file)) return
        file.delete()
    }

    private fun Bitmap.resizeWithin(maxDimension: Int): Bitmap {
        val largestSide = maxOf(width, height)
        if (largestSide <= maxDimension) return this
        val scale = maxDimension.toFloat() / largestSide
        return Bitmap.createScaledBitmap(
            this,
            (width * scale).roundToInt().coerceAtLeast(1),
            (height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
    }

    private fun isManagedProfileFile(file: File): Boolean = try {
        val root = File(context.filesDir, IMAGE_DIR_NAME).canonicalFile
        val canonical = file.canonicalFile
        canonical != root && canonical.toPath().startsWith(root.toPath())
    } catch (_: Exception) {
        false
    }

    private companion object {
        const val MAX_SOURCE_BYTES = 5 * 1024 * 1024
        const val DEFAULT_BUFFER_SIZE = 8192
        const val IMAGE_DIR_NAME = "profile_images"
    }
}

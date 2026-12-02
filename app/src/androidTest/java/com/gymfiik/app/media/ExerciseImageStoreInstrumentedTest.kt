package com.gymfiik.app.media

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseImageStoreInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun filesOutsideManagedImageDirectoriesCannotBeReadOrDeleted() {
        val store = ExerciseImageStore(context)
        val outside = File(context.filesDir, "image-store-outside-test.txt")
        outside.writeText("dado interno que deve permanecer")
        val traversal = File(context.filesDir, "exercise_images/../${outside.name}").path

        try {
            assertNull(store.readStoredImage(outside.path))
            assertNull(store.readStoredImage(traversal))
            store.deleteIfExists(outside.path)
            store.deleteIfExists(traversal)
            assertTrue("arquivo externo foi apagado", outside.isFile)
        } finally {
            outside.delete()
        }
    }

    @Test
    fun strictDeletionRemovesManagedPhotoWithoutTouchingOutsideFiles() {
        val store = ExerciseImageStore(context)
        val managed = File(store.writeRestoredImage("foto".toByteArray()))
        val outside = File(context.filesDir, "image-store-strict-outside-test.txt")
        outside.writeText("preservar")

        try {
            store.deleteManaged(managed.path)
            store.deleteManaged(outside.path)

            assertFalse(managed.exists())
            assertTrue(outside.isFile)
        } finally {
            managed.delete()
            outside.delete()
        }
    }

    @Test
    fun capturePruneDeletesOnlyAbandonedOldStagingFiles() {
        val store = ExerciseImageStore(context)
        val directory = File(context.cacheDir, "exercise_capture").apply { mkdirs() }
        // Timestamps em segundos cheios: alguns sistemas de arquivos do
        // Android arredondam mtime e um valor em milissegundos seria lido
        // como "muito antigo", apagando também o arquivo recente.
        val now = 1_000_000L
        val stale = File(directory, "stale.jpg").apply {
            writeText("stale")
            setLastModified(now - 10_000L)
        }
        val fresh = File(directory, "fresh.jpg").apply {
            writeText("fresh")
            setLastModified(now - 1_000L)
        }

        try {
            store.pruneCaptureStaging(maxAgeMillis = 5_000L, now = { now })

            assertFalse(stale.exists())
            assertTrue(fresh.isFile)
        } finally {
            stale.delete()
            fresh.delete()
        }
    }

    @Test
    fun imageCopyStopsAtTheLimitAndLeavesNoPartialFile() {
        val source = File(context.cacheDir, "image-store-large-source.jpg")
        source.writeBytes(ByteArray(100) { (it + 1).toByte() })
        val store = ExerciseImageStore(context, maxImageBytes = 32)
        val imageDirectory = File(context.filesDir, "exercise_images")
        val before = imageDirectory.listFiles()?.map { it.name }?.toSet().orEmpty()

        try {
            assertThrows(IOException::class.java) {
                store.copyToInternalStorage(Uri.fromFile(source))
            }
            val after = imageDirectory.listFiles()?.map { it.name }?.toSet().orEmpty()
            assertTrue("cópia parcial deixada: ${after - before}", before == after)
            assertFalse(source.readBytes().isEmpty())
        } finally {
            source.delete()
        }
    }
}

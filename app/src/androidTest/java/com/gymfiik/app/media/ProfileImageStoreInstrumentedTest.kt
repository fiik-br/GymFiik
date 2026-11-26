package com.gymfiik.app.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Bitmap.CompressFormat
import android.graphics.BitmapFactory
import android.net.Uri
import android.system.Os
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileImageStoreInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun importedPhotoCanBeReadAndDeleted() {
        val store = ProfileImageStore(context)
        val fixture = createJpeg(width = 16, height = 16)
        var path: String? = null

        try {
            path = store.importImage(Uri.fromFile(fixture), ProfileImageKind.PHOTO)

            assertTrue(File(path).isFile)
            assertEquals(
                File(context.filesDir, "profile_images").canonicalFile,
                File(path).parentFile!!.canonicalFile,
            )
            assertTrue(store.read(path, ProfileImageKind.PHOTO)!!.isNotEmpty())

            store.delete(path)
            assertFalse(File(path).exists())
        } finally {
            fixture.delete()
            path?.let(store::delete)
        }
    }

    @Test
    fun importRejectsEmptyInput() {
        val store = ProfileImageStore(context)
        val emptyFile = File(context.cacheDir, "profile-empty-${System.nanoTime()}.jpg")

        try {
            emptyFile.createNewFile()
            assertThrows(IOException::class.java) {
                store.importImage(Uri.fromFile(emptyFile), ProfileImageKind.BANNER)
            }
        } finally {
            emptyFile.delete()
        }
    }

    @Test
    fun importRejectsOversizedImage() {
        val store = ProfileImageStore(context, maxImageBytes = 1)
        val largeFile = File(context.cacheDir, "profile-large-${System.nanoTime()}.jpg")

        try {
            largeFile.writeBytes(ByteArray(10) { 1 })
            assertThrows(IOException::class.java) {
                store.importImage(Uri.fromFile(largeFile), ProfileImageKind.PHOTO)
            }
        } finally {
            largeFile.delete()
        }
    }

    @Test
    fun importRejectsInvalidImage() {
        val store = ProfileImageStore(context)
        val invalidFile = File(context.cacheDir, "profile-invalid-${System.nanoTime()}.jpg")

        try {
            invalidFile.writeText("not a jpeg")
            assertThrows(IOException::class.java) {
                store.importImage(Uri.fromFile(invalidFile), ProfileImageKind.PHOTO)
            }
        } finally {
            invalidFile.delete()
        }
    }

    @Test
    fun importBoundsDimensionsWithoutEnlarging() {
        assertArrayEquals(intArrayOf(512, 384), importedDimensions(1024, 768, ProfileImageKind.PHOTO))
        assertArrayEquals(intArrayOf(1600, 800), importedDimensions(2000, 1000, ProfileImageKind.BANNER))
        assertArrayEquals(intArrayOf(16, 8), importedDimensions(16, 8, ProfileImageKind.BANNER))
    }

    @Test
    fun filesOutsideManagedDirectoryCannotBeReadOrDeleted() {
        val store = ProfileImageStore(context)
        val outside = File(context.filesDir, "profile-store-outside-${System.nanoTime()}.txt")
        val traversal = File(context.filesDir, "profile_images/../${outside.name}").path
        val symlink = File(context.filesDir, "profile_images/outside-link-${System.nanoTime()}")

        try {
            outside.writeText("dado interno que deve permanecer")
            symlink.parentFile!!.mkdirs()
            Os.symlink(outside.absolutePath, symlink.absolutePath)

            assertNull(store.read(outside.path, ProfileImageKind.PHOTO))
            assertNull(store.read(traversal, ProfileImageKind.PHOTO))
            assertNull(store.read(symlink.path, ProfileImageKind.PHOTO))
            store.delete(outside.path)
            store.delete(traversal)
            store.delete(symlink.path)
            assertTrue("arquivo externo foi apagado", outside.isFile)
        } finally {
            symlink.delete()
            outside.delete()
        }
    }

    private fun importedDimensions(
        width: Int,
        height: Int,
        kind: ProfileImageKind,
    ): IntArray {
        val fixture = createJpeg(width, height)
        val store = ProfileImageStore(context)
        var path: String? = null

        try {
            path = store.importImage(Uri.fromFile(fixture), kind)
            val bytes = store.read(path, kind)!!
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)!!
            return try {
                intArrayOf(bitmap.width, bitmap.height)
            } finally {
                bitmap.recycle()
            }
        } finally {
            fixture.delete()
            path?.let(store::delete)
        }
    }

    private fun createJpeg(width: Int, height: Int): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        val fixture = File(context.cacheDir, "profile-fixture-${System.nanoTime()}.jpg")
        try {
            fixture.outputStream().use { output ->
                assertTrue(bitmap.compress(CompressFormat.JPEG, 80, output))
            }
            return fixture
        } finally {
            bitmap.recycle()
        }
    }
}

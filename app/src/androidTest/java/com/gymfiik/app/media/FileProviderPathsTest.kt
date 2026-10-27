package com.gymfiik.app.media

import android.content.Context
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The provider must expose only the two transient cache directories used
 * for camera staging and backup sharing; the database, preferences and
 * permanent photos under filesDir must stay unreachable.
 */
@RunWith(AndroidJUnit4::class)
class FileProviderPathsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val authority = "${context.packageName}.fileprovider"

    @Test
    fun exposesOnlyTheManagedCacheDirectories() {
        val backup = File(context.cacheDir, "backup_share/test.gfk")
        val capture = File(context.cacheDir, "exercise_capture/test.jpg")
        try {
            backup.parentFile?.mkdirs()
            capture.parentFile?.mkdirs()
            backup.writeText("backup")
            capture.writeText("photo")

            assertEquals("content", FileProvider.getUriForFile(context, authority, backup).scheme)
            assertEquals("content", FileProvider.getUriForFile(context, authority, capture).scheme)
        } finally {
            backup.delete()
            capture.delete()
        }
    }

    @Test
    fun doesNotExposeFilesDirOrArbitraryCacheFiles() {
        val database = File(context.filesDir, "gymfiik.db")
        val permanentPhoto = File(context.filesDir, "exercise_images/photo.jpg")
        val arbitraryCacheFile = File(context.cacheDir, "private.txt")

        assertThrows(IllegalArgumentException::class.java) {
            FileProvider.getUriForFile(context, authority, database)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FileProvider.getUriForFile(context, authority, permanentPhoto)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FileProvider.getUriForFile(context, authority, arbitraryCacheFile)
        }
    }
}

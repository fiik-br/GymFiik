package com.gymfiik.app.ui.screens.exercises

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.repository.ExerciseRepository
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseViewModelInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: AppDatabase
    private lateinit var imageStore: ExerciseImageStore
    private lateinit var cleanupScope: CoroutineScope

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        imageStore = ExerciseImageStore(context)
        cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    @After
    fun tearDown() {
        database.close()
        cleanupScope.cancel()
    }

    @Test
    fun saveIsRejectedWhilePhotoCopyIsRunning() = runBlocking<Unit> {
        val copyStarted = CompletableDeferred<Unit>()
        val finishCopy = CompletableDeferred<Unit>()
        val viewModel = viewModel(
            copyPhoto = {
                copyStarted.complete(Unit)
                finishCopy.await()
                imageStore.writeRestoredImage(byteArrayOf(1))
            },
        )
        viewModel.updateName("Supino")

        viewModel.onGalleryResult(Uri.parse("content://example/slow.jpg"))
        copyStarted.await()
        viewModel.save()

        assertTrue(viewModel.formState.value.photoLoading)
        assertNotNull(viewModel.formState.value.photoError)
        assertFalse(viewModel.formState.value.saved)
        finishCopy.complete(Unit)
    }

    @Test
    fun newestPhotoSelectionWinsWhenCopiesFinishOutOfOrder() = runBlocking<Unit> {
        val firstStarted = CompletableDeferred<Unit>()
        val finishFirst = CompletableDeferred<Unit>()
        val firstReturned = CompletableDeferred<Unit>()
        val viewModel = viewModel(
            copyPhoto = { uri ->
                if (uri.lastPathSegment == "old.jpg") {
                    firstStarted.complete(Unit)
                    withContext(NonCancellable) { finishFirst.await() }
                    imageStore.writeRestoredImage(byteArrayOf(1)).also { firstReturned.complete(Unit) }
                } else {
                    imageStore.writeRestoredImage(byteArrayOf(2))
                }
            },
        )

        viewModel.onGalleryResult(Uri.parse("content://example/old.jpg"))
        firstStarted.await()
        viewModel.onGalleryResult(Uri.parse("content://example/new.jpg"))
        val newest = viewModel.formState.first { it.photoPath != null && !it.photoLoading }.photoPath
        finishFirst.complete(Unit)
        firstReturned.await()
        val finalState = viewModel.formState.first { !it.photoLoading }

        assertEquals(newest, finalState.photoPath)
        assertEquals(2, imageStore.readStoredImage(finalState.photoPath!!)!!.single().toInt())
    }

    @Test
    fun abandoningFormDeletesUnsavedPendingPhoto() = runBlocking<Unit> {
        val viewModel = viewModel(
            copyPhoto = { imageStore.writeRestoredImage(byteArrayOf(3)) },
        )
        viewModel.onGalleryResult(Uri.parse("content://example/pending.jpg"))
        val pending = viewModel.formState.first { it.photoPath != null }.photoPath!!
        val store = ViewModelStore()
        store.put("exercise", viewModel)

        store.clear()

        withTimeout(2_000) {
            while (File(pending).exists()) delay(10)
        }
        assertFalse(File(pending).exists())
    }

    private fun viewModel(copyPhoto: suspend (Uri) -> String): ExerciseViewModel =
        ExerciseViewModel(
            repository = ExerciseRepository(database.exerciseDao()),
            imageStore = imageStore,
            cleanupScope = cleanupScope,
            photoCopier = copyPhoto,
        )
}

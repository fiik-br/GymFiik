package com.gymfiik.app.ui.screens.exercises

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.ExercisePhoto

/**
 * Create/edit exercise form. Name is the only required field (spec);
 * muscle group, equipment and notes are optional. The photo section
 * offers camera capture and gallery pick — both copy the image into
 * internal storage and keep only the local path — and removal. Errors
 * (invalid name, camera/gallery failure, save failure) keep every typed
 * field and show a message instead of failing silently.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseFormScreen(
    exerciseId: Long,
    onNavigateBack: () -> Unit,
    viewModel: ExerciseViewModel = viewModel(factory = ExerciseViewModel.Factory),
) {
    val state by viewModel.formState.collectAsState()
    var actionError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(exerciseId) { viewModel.load(exerciseId) }

    // A completed save pops the form; the list updates reactively.
    LaunchedEffect(state.saved) {
        if (state.saved) onNavigateBack()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onCaptureResult(success = result.resultCode == Activity.RESULT_OK)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onGalleryResult(uri)
    }

    val cameraUnavailableMessage = stringResource(R.string.camera_unavailable)
    val cameraOpenFailedMessage = stringResource(R.string.exercise_camera_open_failed)
    fun launchCamera() {
        val uri = viewModel.prepareCapture() ?: run {
            actionError = cameraOpenFailedMessage
            return
        }
        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        try {
            cameraLauncher.launch(cameraIntent)
        } catch (e: ActivityNotFoundException) {
            viewModel.onCaptureResult(success = false)
            actionError = cameraUnavailableMessage
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(if (exerciseId == 0L) stringResource(R.string.exercises_new) else stringResource(R.string.exercise_edit_title))
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        if (!state.loaded) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::updateName,
                    label = { Text(stringResource(R.string.exercise_name_required)) },
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { error -> { Text(error) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.primaryMuscleGroup,
                    onValueChange = viewModel::updateMuscleGroup,
                    label = { Text(stringResource(R.string.exercise_muscle_group)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.equipment,
                    onValueChange = viewModel::updateEquipment,
                    label = { Text(stringResource(R.string.exercise_equipment)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = viewModel::updateNotes,
                    label = { Text(stringResource(R.string.exercise_notes)) },
                    modifier = Modifier.fillMaxWidth(),
                )

                ExercisePhoto(
                    photoPath = state.photoPath,
                    fallbackLabel = stringResource(R.string.exercise_no_photo),
                    contentDescription = stringResource(R.string.exercise_photo_cd),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { launchCamera() }, enabled = !state.saving) {
                        Text(stringResource(R.string.exercise_take_photo))
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        enabled = !state.saving,
                    ) {
                        Text(stringResource(R.string.exercise_gallery))
                    }
                }

                if (state.photoPath != null) {
                    TextButton(onClick = { viewModel.removePhoto() }, enabled = !state.saving) {
                        Text(stringResource(R.string.exercise_remove_photo))
                    }
                }

                actionError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                state.photoError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                state.saveError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = { viewModel.save() },
                    // Saved-state guard: `saved` pops the form, and a
                    // second tap during that transition must not save twice.
                    enabled = !state.saving && !state.saved,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.common_save))
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

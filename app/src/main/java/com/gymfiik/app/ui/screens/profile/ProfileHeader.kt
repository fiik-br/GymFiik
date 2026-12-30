package com.gymfiik.app.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.Sex
import com.gymfiik.app.domain.model.frameByTierIndex
import com.gymfiik.app.domain.model.titleById
import com.gymfiik.app.ui.util.profileTitleLabel
import com.gymfiik.app.ui.screens.tabs.ProfileViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.media.ProfileImageKind
import com.gymfiik.app.ui.components.ExercisePhoto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileHeader(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileMediaViewModel = viewModel(factory = ProfileMediaViewModel.Factory),
    profileViewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val displayName by profileViewModel.displayName.collectAsState()
    val selectedFrameTier by profileViewModel.profileFrameTier.collectAsState()
    val selectedTitleId by profileViewModel.profileTitle.collectAsState()
    val profileState by profileViewModel.state.collectAsState()
    var imageActions by remember { mutableStateOf<ProfileImageKind?>(null) }
    val bannerLabel = stringResource(R.string.profile_banner)
    val noBannerLabel = stringResource(R.string.profile_no_banner)
    val bannerSelectedLabel = stringResource(R.string.profile_banner_selected)
    val noPhotoLabel = stringResource(R.string.exercise_no_photo)
    val photoSelectedLabel = stringResource(R.string.profile_photo_selected)
    val bannerActionsLabel = stringResource(R.string.profile_banner_actions)
    val photoLabel = stringResource(R.string.home_profile_photo_cd)
    val photoActionsLabel = stringResource(R.string.profile_photo_actions)
    val updatingImageLabel = stringResource(R.string.profile_updating_image)

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { viewModel.select(it, ProfileImageKind.PHOTO) }
    }
    val bannerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { viewModel.select(it, ProfileImageKind.BANNER) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            ExercisePhoto(
                photoPath = state.selectedBannerPath,
                fallbackLabel = noBannerLabel,
                contentDescription = null,
                shape = RoundedCornerShape(20.dp),
                maxDecodeDimension = ProfileImageKind.BANNER.maxDimension,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clickable(enabled = !state.busy) {
                        imageActions = ProfileImageKind.BANNER
                    }
                    .clearAndSetSemantics {
                        contentDescription = bannerLabel
                        stateDescription = if (state.selectedBannerPath == null) {
                            noBannerLabel
                        } else {
                            bannerSelectedLabel
                        }
                        role = Role.Button
                        if (!state.busy) {
                            onClick(label = bannerActionsLabel) {
                                imageActions = ProfileImageKind.BANNER
                                true
                            }
                        }
                    },
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = CircleShape,
                // Superfície inversa sobre o banner: contraste garantido
                // sobre qualquer foto, nos dois temas.
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.35f),
                ),
            ) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }
            }

            ExercisePhoto(
                photoPath = state.selectedPhotoPath,
                fallbackLabel = noPhotoLabel,
                contentDescription = null,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp)
                    .size(76.dp)
                    .border(
                        width = 3.dp,
                        color = selectedFrameTier?.let { tier ->
                            frameByTierIndex(tier)
                                ?.takeIf { profileState.ranking.current.index >= it.requiredLevelIndex }
                                ?.color
                        } ?: MaterialTheme.colorScheme.background,
                        shape = CircleShape,
                    )
                    .clickable(enabled = !state.busy) {
                        imageActions = ProfileImageKind.PHOTO
                    }
                    .clearAndSetSemantics {
                        contentDescription = photoLabel
                        stateDescription = if (state.selectedPhotoPath == null) {
                            noPhotoLabel
                        } else {
                            photoSelectedLabel
                        }
                        role = Role.Button
                        if (!state.busy) {
                            onClick(label = photoActionsLabel) {
                                imageActions = ProfileImageKind.PHOTO
                                true
                            }
                        }
                    },
            )

            if (state.busy) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(32.dp)
                        .semantics { contentDescription = updatingImageLabel },
                )
            }
        }

        val shownTitle = titleById(selectedTitleId)
        if (shownTitle != null && profileState.ranking.current.index >= shownTitle.requiredLevelIndex) {
            Text(
                text = profileTitleLabel(shownTitle),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 10.dp, start = 20.dp),
            )
        } else if (displayName.isNotBlank()) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 10.dp, start = 20.dp),
            )
        }

        state.error?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }

    imageActions?.let { kind ->
        val hasImage = when (kind) {
            ProfileImageKind.PHOTO -> state.selectedPhotoPath != null
            ProfileImageKind.BANNER -> state.selectedBannerPath != null
        }
        ModalBottomSheet(onDismissRequest = { imageActions = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = when (kind) {
                        ProfileImageKind.PHOTO -> stringResource(R.string.home_profile_photo_cd)
                        ProfileImageKind.BANNER -> stringResource(R.string.profile_banner)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                TextButton(
                    onClick = {
                        imageActions = null
                        val request = PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                        )
                        when (kind) {
                            ProfileImageKind.PHOTO -> photoPicker.launch(request)
                            ProfileImageKind.BANNER -> bannerPicker.launch(request)
                        }
                    },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when (kind) {
                            ProfileImageKind.PHOTO -> stringResource(R.string.profile_choose_photo)
                            ProfileImageKind.BANNER -> stringResource(R.string.profile_choose_banner)
                        },
                    )
                }
                if (hasImage) {
                    TextButton(
                        onClick = {
                            imageActions = null
                            viewModel.remove(kind)
                        },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            when (kind) {
                                ProfileImageKind.PHOTO -> stringResource(R.string.exercise_remove_photo)
                                ProfileImageKind.BANNER -> stringResource(R.string.profile_remove_banner)
                            },
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

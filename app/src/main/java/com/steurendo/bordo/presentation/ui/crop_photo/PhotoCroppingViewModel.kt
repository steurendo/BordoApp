package com.steurendo.bordo.presentation.ui.crop_photo

import androidx.lifecycle.ViewModel
import com.steurendo.bordo.domain.cropping.CropCorner
import com.steurendo.bordo.domain.cropping.CropMaskEditor
import com.steurendo.bordo.domain.cropping.CropSide
import com.steurendo.bordo.domain.model.CropMask
import com.steurendo.bordo.domain.model.computedAspectRatio
import com.steurendo.bordo.domain.model.getReferencePhoto
import com.steurendo.bordo.domain.usecases.album_management.ApplyCropMaskUseCase
import com.steurendo.bordo.domain.usecases.album_management.GetCurrentAlbumManagementUseCase
import com.steurendo.bordo.presentation.mapper.toUiModel
import com.steurendo.bordo.presentation.navigation.destinations.PhotoCroppingDestination
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class PhotoCroppingMode {
    FreeTransform,
    ReferencePhoto
}

@HiltViewModel(assistedFactory = PhotoCroppingViewModel.Factory::class)
class PhotoCroppingViewModel @AssistedInject constructor(
    // Album management
    getCurrentAlbumManagementUseCase: GetCurrentAlbumManagementUseCase,
    private val applyCropMaskUseCase: ApplyCropMaskUseCase,
    //Params
    @Assisted val navKey: PhotoCroppingDestination
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(navKey: PhotoCroppingDestination): PhotoCroppingViewModel
    }

    private val _uiState = MutableStateFlow(PhotoCroppingUiState())
    val uiState: StateFlow<PhotoCroppingUiState> = _uiState.asStateFlow()

    private val cropMaskEditor: CropMaskEditor

    init {
        val album = getCurrentAlbumManagementUseCase.invoke()
        val photoIndex = navKey.photoIndex
        val photo = album.photos[photoIndex]
        cropMaskEditor = CropMaskEditor(
            photo = photo,
            referenceAspectRatio = album.getReferencePhoto().computedAspectRatio
        )
        _uiState.update {
            PhotoCroppingUiState(
                album = album.toUiModel(),
                photoIndex = photoIndex,
                newCropMask = photo.cropMask
            )
        }
    }

    fun pinchCorner(corner: CropCorner, offsetX: Float, offsetY: Float) = _uiState.update {
        it.copy(
            newCropMask = when (it.croppingMode) {
                PhotoCroppingMode.FreeTransform ->
                    cropMaskEditor.resizeCorner(it.newCropMask, corner, offsetX, offsetY)

                PhotoCroppingMode.ReferencePhoto ->
                    cropMaskEditor.resizeCornerKeepingRatio(it.newCropMask, corner, offsetX, offsetY)
            }
        )
    }

    fun pinchSide(side: CropSide, offset: Float) = _uiState.update {
        when (it.croppingMode) {
            PhotoCroppingMode.FreeTransform ->
                it.copy(newCropMask = cropMaskEditor.resizeSide(it.newCropMask, side, offset))

            PhotoCroppingMode.ReferencePhoto -> it
        }
    }

    fun moveCropMask(offsetX: Float, offsetY: Float) = _uiState.update {
        it.copy(newCropMask = cropMaskEditor.move(it.newCropMask, offsetX, offsetY))
    }

    fun setCroppingMode(croppingMode: PhotoCroppingMode) {
        if (croppingMode == PhotoCroppingMode.ReferencePhoto)
            restoreCropMask(croppingMode)
        else _uiState.update { it.copy(croppingMode = croppingMode) }
    }

    fun restoreCropMask(croppingMode: PhotoCroppingMode? = null) = _uiState.update {
        val usedCroppingMode = croppingMode ?: it.croppingMode
        it.copy(
            newCropMask = when (usedCroppingMode) {
                PhotoCroppingMode.FreeTransform -> CropMask()
                PhotoCroppingMode.ReferencePhoto -> cropMaskEditor.fitToReference()
            },
            croppingMode = usedCroppingMode
        )
    }

    fun saveCropping() {
        applyCropMaskUseCase.invoke(
            photoIndex = _uiState.value.photoIndex,
            cropMask = _uiState.value.newCropMask
        )
    }
}

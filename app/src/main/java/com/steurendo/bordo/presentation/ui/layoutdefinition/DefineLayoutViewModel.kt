package com.steurendo.bordo.presentation.ui.layoutdefinition

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steurendo.bordo.domain.model.MAX_PHOTOS_PER_ALBUM
import com.steurendo.bordo.domain.model.Album
import com.steurendo.bordo.domain.usecases.album_management.AddPhotosToCurrentAlbumManagementFromUrisUseCase
import com.steurendo.bordo.domain.usecases.album_management.GetCurrentAlbumManagementUseCase
import com.steurendo.bordo.domain.usecases.album_management.RemovePhotoFromCurrentAlbumManagementUseCase
import com.steurendo.bordo.domain.usecases.album_management.SetCurrentAlbumManagementUseCase
import com.steurendo.bordo.domain.usecases.album_management.SetReferencePhotoToCurrentAlbumManagementUseCase
import com.steurendo.bordo.domain.usecases.albums.UpdateAlbumUseCase
import com.steurendo.bordo.presentation.mapper.toDomain
import com.steurendo.bordo.presentation.mapper.toUiModel
import com.steurendo.bordo.presentation.navigation.destinations.DefineLayoutDestination
import com.steurendo.bordo.utils.Logger
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = DefineLayoutViewModel.Factory::class)
class DefineLayoutViewModel @AssistedInject constructor(
    // Album management
    private val getCurrentAlbumManagementUseCase: GetCurrentAlbumManagementUseCase,
    private val setCurrentAlbumManagementUseCase: SetCurrentAlbumManagementUseCase,
    private val setReferencePhotoToCurrentAlbumManagementUseCase: SetReferencePhotoToCurrentAlbumManagementUseCase,
    private val removePhotoFromCurrentAlbumManagementUseCase: RemovePhotoFromCurrentAlbumManagementUseCase,
    private val addPhotosToCurrentAlbumManagementFromUrisUseCase: AddPhotosToCurrentAlbumManagementFromUrisUseCase,
    // Albums
    private val updateAlbumUseCase: UpdateAlbumUseCase,
    // Params
    @Assisted val navKey: DefineLayoutDestination
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(navKey: DefineLayoutDestination): DefineLayoutViewModel
    }

    private val _uiState = MutableStateFlow(DefineLayoutUiState())
    val uiState: StateFlow<DefineLayoutUiState> = _uiState.asStateFlow()

    init {
        val album: Album = checkNotNull(getCurrentAlbumManagementUseCase.invoke())
        val selectedPhotoIndex = navKey.selectedPhotoIndex.coerceIn(album.photos.indices)
        _uiState.update {
            it.copy(
                changeMode = navKey.changeMode,
                album = album.toUiModel(),
                selectedPhotoIndex = selectedPhotoIndex,
                canChangeReferencePhoto = album.referencePhotoIndex != selectedPhotoIndex,
                visibleAddPhotosButton = album.photos.size < MAX_PHOTOS_PER_ALBUM,
            )
        }
    }

    fun toggleRemoveDialog(show: Boolean) = _uiState.update { it.copy(showRemoveDialog = show) }

    fun toggleExitDialog(show: Boolean) = _uiState.update { it.copy(showExitDialog = show) }

    fun setReferencePhoto() {
        Logger.i("Setting reference photo to ${_uiState.value.selectedPhotoIndex}", "removePhotoFromNewAlbum")
        setReferencePhotoToCurrentAlbumManagementUseCase(_uiState.value.selectedPhotoIndex)
        val updatedAlbum = getCurrentAlbumManagementUseCase()
        _uiState.update {
            it.copy(
                album = updatedAlbum.toUiModel(),
                canChangeReferencePhoto = false,
            )
        }
    }

    fun setSelectedPhoto(photoIndex: Int) {
        _uiState.update {
            it.copy(
                selectedPhotoIndex = photoIndex,
                canChangeReferencePhoto = photoIndex != it.album.referencePhotoIndex
            )
        }
    }

    fun addPhotosToAlbumFromUris(uriPhotos: List<Uri>) {
        Logger.i("Adding ${uriPhotos.size} photos into the new album", "addPhotosToAlbum")
        _uiState.update { it.copy(visibleProgressDialog = true) }
        viewModelScope.launch {
            addPhotosToCurrentAlbumManagementFromUrisUseCase(uriPhotos = uriPhotos.map(Uri::toString))
            val updatedAlbum = getCurrentAlbumManagementUseCase()
            _uiState.update { it.copy(album = updatedAlbum.toUiModel(), visibleProgressDialog = false) }
        }
    }

    fun removePhotoFromNewAlbum() {
        Logger.i("Removing selected photo from the new album", "removePhotoFromNewAlbum")
        removePhotoFromCurrentAlbumManagementUseCase(_uiState.value.selectedPhotoIndex)
        val updatedAlbum = getCurrentAlbumManagementUseCase()
        _uiState.update {
            val newSelectedIndex = it.selectedPhotoIndex.coerceAtMost(it.album.photos.size - 2)
            return@update it.copy(
                album = updatedAlbum.toUiModel(),
                selectedPhotoIndex = newSelectedIndex,
                canChangeReferencePhoto = newSelectedIndex != it.album.referencePhotoIndex,
                visibleAddPhotosButton = true
            )
        }
    }

    fun passNewAlbum() {
        setCurrentAlbumManagementUseCase.invoke(album = _uiState.value.album.toDomain())
    }

    suspend fun updateAlbum() {
        _uiState.update { it.copy(visibleProgressDialog = true) }
        try {
            val updatedAlbum = updateAlbumUseCase.invoke(album = _uiState.value.album.toDomain())
            setCurrentAlbumManagementUseCase.invoke(album = updatedAlbum)
        } finally {
            _uiState.update { it.copy(visibleProgressDialog = false) }
        }
    }
}
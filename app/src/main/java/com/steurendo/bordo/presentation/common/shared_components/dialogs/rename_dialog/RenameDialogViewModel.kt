package com.steurendo.bordo.presentation.common.shared_components.dialogs.rename_dialog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steurendo.bordo.domain.model.Album
import com.steurendo.bordo.domain.usecases.album_management.GetCurrentAlbumManagementUseCase
import com.steurendo.bordo.domain.usecases.albums.GetAllAlbumsUseCase
import com.steurendo.bordo.domain.usecases.albums.GetDefaultAlbumNameUseCase
import com.steurendo.bordo.domain.usecases.albums.IsAlbumNameAvailableUseCase
import com.steurendo.bordo.domain.usecases.albums.IsAlbumNameValidUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RenameDialogViewModel @Inject constructor(
    private val getCurrentAlbumManagementUseCase: GetCurrentAlbumManagementUseCase,
    private val getAllAlbumsUseCase: GetAllAlbumsUseCase,
    private val getDefaultAlbumNameUseCase: GetDefaultAlbumNameUseCase,
    private val isAlbumNameAvailableUseCase: IsAlbumNameAvailableUseCase,
    private val isAlbumNameValidUseCase: IsAlbumNameValidUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(RenameDialogUiState())
    val uiState: StateFlow<RenameDialogUiState> = _uiState.asStateFlow()

    private var usedNames: List<String> = emptyList()

    init {
        val isNewAlbum = getCurrentAlbumManagementUseCase().name == ""
        viewModelScope.launch {
            usedNames = getAllAlbumsUseCase.invoke().map { it.map(Album::name) }.first()
            _uiState.update {
                val defaultName =
                    if (isNewAlbum) getDefaultAlbumNameUseCase(usedNames)
                    else getCurrentAlbumManagementUseCase().name
                return@update it.copy(
                    defaultName = defaultName,
                    isNameAvailable = isNameAvailable(it.name, defaultName)
                )
            }
        }
    }

    fun setDefaultName(defaultName: String) = _uiState.update { it.copy(defaultName = defaultName) }

    fun setName(name: String) = _uiState.update {
        it.copy(
            name = name,
            isNameAvailable = isNameAvailable(name, it.defaultName),
            isNameValid = name.isBlank() || isAlbumNameValidUseCase(name.trim())
        )
    }

    fun resetName() = _uiState.update {
        it.copy(
            name = "",
            isNameAvailable = true,
            isNameValid = true
        )
    }

    private fun isNameAvailable(name: String, currentName: String): Boolean =
        name.isBlank() || isAlbumNameAvailableUseCase(name.trim(), usedNames - currentName)
}
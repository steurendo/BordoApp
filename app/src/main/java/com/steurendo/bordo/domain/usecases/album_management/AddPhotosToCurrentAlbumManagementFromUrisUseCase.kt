package com.steurendo.bordo.domain.usecases.album_management

import com.steurendo.bordo.domain.model.AlbumPhoto
import com.steurendo.bordo.domain.usecases.io.GetImageDimensionsUseCase
import javax.inject.Inject

class AddPhotosToCurrentAlbumManagementFromUrisUseCase @Inject constructor(
    private val getCurrentAlbumManagementUseCase: GetCurrentAlbumManagementUseCase,
    private val setCurrentAlbumManagementUseCase: SetCurrentAlbumManagementUseCase,
    private val getImageDimensionsUseCase: GetImageDimensionsUseCase
) {
    suspend operator fun invoke(uriPhotos: List<String>) {
        val currentPhotosUri = getCurrentAlbumManagementUseCase.invoke().photos.map { it.uriString }
        val newPhotos: List<AlbumPhoto> = uriPhotos
            .filter { it !in currentPhotosUri }
            .map { uriPhoto ->
                val photoSize = getImageDimensionsUseCase.invoke(uriString = uriPhoto)
                return@map AlbumPhoto(
                    uriString = uriPhoto,
                    width = photoSize.width,
                    height = photoSize.height
                )
            }
        val album = getCurrentAlbumManagementUseCase.invoke()
        val updatedAlbum = album.copy(photos = album.photos + newPhotos)
        setCurrentAlbumManagementUseCase.invoke(updatedAlbum)
    }
}
package com.steurendo.bordo.domain.usecases.albums

import com.steurendo.bordo.domain.model.Album
import com.steurendo.bordo.domain.model.AlbumPhoto
import com.steurendo.bordo.domain.repository.AlbumsRepository
import com.steurendo.bordo.domain.repository.IORepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class UpdateAlbumUseCase @Inject constructor(
    private val albumsRepository: AlbumsRepository,
    private val ioRepository: IORepository
) {
    suspend operator fun invoke(album: Album): Album = withContext(NonCancellable) {
        val previousUris =
            albumsRepository.getAlbumStream(album.id).first().photos.map(AlbumPhoto::uriString)
        val removedUris = previousUris - album.photos.map(AlbumPhoto::uriString).toSet()
        val updatedAlbum = album.copy(
            photos = album.photos.map { photo ->
                if (photo.uriString in previousUris) photo
                else photo.copy(uriString = ioRepository.savePhotoToLocal(photo.uriString))
            }
        )
        albumsRepository.upsertAlbum(updatedAlbum)
        removedUris.forEach { ioRepository.deletePhotoFromLocal(it) }
        return@withContext updatedAlbum
    }
}
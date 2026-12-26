package com.steurendo.bordo.domain.usecases.albums

import com.steurendo.bordo.domain.repository.AlbumsRepository
import com.steurendo.bordo.domain.repository.IORepository
import com.steurendo.bordo.utils.Logger
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class DeleteAlbumUseCase @Inject constructor(
    private val albumsRepository: AlbumsRepository,
    private val ioRepository: IORepository
) {
    suspend operator fun invoke(albumId: Int) = withContext(NonCancellable) {
        val album = albumsRepository.getAlbumStream(albumId).first()
        Logger.i("Deleting album '${album.name}'", "deleteAlbum")
        albumsRepository.deleteAlbum(album)
        album.photos.forEach { ioRepository.deletePhotoFromLocal(it.uriString) }
    }
}
package com.steurendo.bordo.domain.usecases.albums

import com.steurendo.bordo.domain.model.Album
import com.steurendo.bordo.domain.repository.IORepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.util.Date
import javax.inject.Inject

class PersistAlbumUseCase @Inject constructor(
    private val ioRepository: IORepository,
    private val upsertAlbumUseCase: UpsertAlbumUseCase
) {
    suspend operator fun invoke(album: Album) = withContext(NonCancellable) {
        val updatedAlbum = album.copy(
            photos = album.photos.map { photo ->
                val newUri = ioRepository.savePhotoToLocal(uriString = photo.uriString)
                return@map photo.copy(uriString = newUri)
            },
            creationDate = Date()
        )
        upsertAlbumUseCase.invoke(updatedAlbum)
    }
}
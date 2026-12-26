package com.steurendo.bordo.domain.usecases.albums

import com.steurendo.bordo.domain.model.AlbumPhoto
import com.steurendo.bordo.domain.repository.AlbumsRepository
import com.steurendo.bordo.domain.repository.IORepository
import com.steurendo.bordo.domain.usecases.io.GetImageDimensionsUseCase
import com.steurendo.bordo.utils.Logger
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AddPhotosToAlbumUseCase @Inject constructor(
    private val ioRepository: IORepository,
    private val albumsRepository: AlbumsRepository,
    private val getImageDimensionsUseCase: GetImageDimensionsUseCase
) {
    suspend operator fun invoke(albumId: Int, uriPhotos: List<String>) = withContext(NonCancellable) {
        val newPhotos = uriPhotos.map { uriPhoto ->
            val photoSize = getImageDimensionsUseCase.invoke(uriPhoto)
            val newUri = ioRepository.savePhotoToLocal(uriPhoto)
            return@map AlbumPhoto(
                uriString = newUri,
                width = photoSize.width,
                height = photoSize.height
            )
        }
        val album = albumsRepository.getAlbumStream(albumId).first()
        Logger.i("Adding ${newPhotos.size} photos into album '${album.name}'", "addPhotosToAlbum")
        albumsRepository.upsertAlbum(album.copy(photos = album.photos + newPhotos))
    }
}

package com.steurendo.bordo.domain.usecases.gallery

import com.steurendo.bordo.domain.model.Album
import com.steurendo.bordo.domain.model.computedAspectRatio
import com.steurendo.bordo.domain.model.getReferencePhoto
import com.steurendo.bordo.domain.repository.GalleryRepository
import com.steurendo.bordo.domain.usecases.albums.IsAlbumNameValidUseCase
import javax.inject.Inject

class GenerateAlbumToGalleryUseCase @Inject constructor(
    private val galleryRepository: GalleryRepository,
    private val isAlbumNameValidUseCase: IsAlbumNameValidUseCase
) {
    suspend operator fun invoke(album: Album): Boolean {
        if (!isAlbumNameValidUseCase(album.name))
            return false

        val albumAspectRatio = album.getReferencePhoto().computedAspectRatio

        if (!galleryRepository.clearAlbumDirectory(album.name))
            return false

        var success = true
        album.photos.forEachIndexed { index, photo ->
            val saved = galleryRepository.exportPhoto(
                photo = photo,
                aspectRatio = albumAspectRatio,
                effect = album.paddingEffect,
                params = album.effectParams,
                albumName = album.name,
                fileName = "${album.name}_${index + 1}.jpg"
            )
            if (!saved) success = false
        }

        return success
    }
}

package com.steurendo.bordo.domain.usecases.gallery

import com.steurendo.bordo.domain.model.Album
import com.steurendo.bordo.domain.model.computedAspectRatio
import com.steurendo.bordo.domain.model.getReferencePhoto
import com.steurendo.bordo.domain.repository.GalleryRepository
import javax.inject.Inject

class GenerateAlbumToGalleryUseCase @Inject constructor(
    private val galleryRepository: GalleryRepository
) {
    suspend operator fun invoke(album: Album): Boolean {
        val albumAspectRatio = album.getReferencePhoto().computedAspectRatio

        if (!galleryRepository.prepareAlbumDirectory(album.name))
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

package com.steurendo.bordo.domain.repository

import com.steurendo.bordo.domain.model.AlbumPhoto
import com.steurendo.bordo.domain.model.EffectParams
import com.steurendo.bordo.domain.model.PaddingEffect

interface GalleryRepository {
    suspend fun prepareAlbumDirectory(albumName: String): Boolean
    suspend fun exportPhoto(
        photo: AlbumPhoto,
        aspectRatio: Float,
        effect: PaddingEffect,
        params: EffectParams,
        albumName: String,
        fileName: String
    ): Boolean
}
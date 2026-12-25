package com.steurendo.bordo.domain.model

import java.util.Date

data class Album(
    val id: Int = 0,
    val name: String,
    val referencePhotoIndex: Int,
    val photos: List<AlbumPhoto>,
    val paddingEffect: PaddingEffect,
    val effectParams: EffectParams,
    val creationDate: Date
)

fun Album.getReferencePhoto(): AlbumPhoto = photos[referencePhotoIndex]
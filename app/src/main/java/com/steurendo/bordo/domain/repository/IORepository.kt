package com.steurendo.bordo.domain.repository

import com.steurendo.bordo.domain.model.PhotoSize

interface IORepository {
    fun getImageDimensions(uriString: String): PhotoSize
    fun savePhotoToLocal(uriString: String): String
    fun deletePhotoFromLocal(uriString: String): Boolean
}

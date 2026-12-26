package com.steurendo.bordo.domain.repository

import com.steurendo.bordo.domain.model.PhotoSize

interface IORepository {
    suspend fun getImageDimensions(uriString: String): PhotoSize
    suspend fun savePhotoToLocal(uriString: String): String
    suspend fun deletePhotoFromLocal(uriString: String): Boolean
}

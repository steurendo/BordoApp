package com.steurendo.bordo.domain.usecases.io

import com.steurendo.bordo.domain.model.PhotoSize
import com.steurendo.bordo.domain.repository.IORepository
import javax.inject.Inject

class GetImageDimensionsUseCase @Inject constructor(
    private val ioRepository: IORepository
) {
    suspend operator fun invoke(uriString: String): PhotoSize {
        return ioRepository.getImageDimensions(uriString)
    }
}
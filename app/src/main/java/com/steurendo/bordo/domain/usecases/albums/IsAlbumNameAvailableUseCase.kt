package com.steurendo.bordo.domain.usecases.albums

import javax.inject.Inject

class IsAlbumNameAvailableUseCase @Inject constructor() {
    operator fun invoke(name: String, usedNames: List<String>): Boolean =
        usedNames.none { it.equals(name, ignoreCase = true) }
}
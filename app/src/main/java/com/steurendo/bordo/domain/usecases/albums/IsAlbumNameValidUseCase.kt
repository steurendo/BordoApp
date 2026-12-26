package com.steurendo.bordo.domain.usecases.albums

import javax.inject.Inject

class IsAlbumNameValidUseCase @Inject constructor() {
    companion object {
        private const val FORBIDDEN_CHARACTERS = "/\\:*?\"<>|"
        private const val MAX_NAME_BYTES = 200
    }

    operator fun invoke(name: String): Boolean =
        name.isNotBlank() &&
                name == name.trim() &&
                !name.startsWith('.') &&
                !name.endsWith('.') &&
                name.none { it in FORBIDDEN_CHARACTERS || it.isISOControl() } &&
                name.toByteArray().size <= MAX_NAME_BYTES
}

package com.steurendo.bordo.domain.usecases.albums

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class GetDefaultAlbumNameUseCase @Inject constructor(
    private val isAlbumNameAvailableUseCase: IsAlbumNameAvailableUseCase
) {
    operator fun invoke(usedNames: List<String>): String {
        val baseName = "Album ${LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))}"
        var name = baseName
        var number = 2
        while (!isAlbumNameAvailableUseCase(name, usedNames)) {
            name = "$baseName $number"
            number++
        }
        return name
    }
}
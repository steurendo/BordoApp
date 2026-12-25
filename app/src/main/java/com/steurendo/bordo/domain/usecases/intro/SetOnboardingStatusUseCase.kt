package com.steurendo.bordo.domain.usecases.intro

import com.steurendo.bordo.domain.repository.PreferencesRepository
import javax.inject.Inject

class SetOnboardingStatusUseCase @Inject constructor(private val preferencesRepository: PreferencesRepository) {
    suspend operator fun invoke(showOnboarding: Boolean) =
        preferencesRepository.setShowOnboarding(showOnboarding = showOnboarding)
}
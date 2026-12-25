package com.steurendo.bordo.domain.usecases.intro

import com.steurendo.bordo.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetOnboardingStatusUseCase @Inject constructor(private val preferencesRepository: PreferencesRepository) {
    operator fun invoke(): Flow<Boolean> = preferencesRepository.getShowOnboarding()
}
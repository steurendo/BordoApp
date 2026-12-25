package com.steurendo.bordo.presentation.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steurendo.bordo.domain.usecases.intro.SetOnboardingStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val setOnboardingStatusUseCase: SetOnboardingStatusUseCase) :
    ViewModel() {
    fun setOnboardingCompleted() = viewModelScope.launch {
        setOnboardingStatusUseCase(showOnboarding = false)
    }
}
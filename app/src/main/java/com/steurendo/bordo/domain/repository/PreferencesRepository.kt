package com.steurendo.bordo.domain.repository

import kotlinx.coroutines.flow.Flow


interface PreferencesRepository {
    fun getShowOnboarding(): Flow<Boolean>
    suspend fun setShowOnboarding(showOnboarding: Boolean)
}
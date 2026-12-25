package com.steurendo.bordo.data.repository

import android.content.Context
import com.steurendo.bordo.data.prefs.AppPreferences
import com.steurendo.bordo.data.prefs.AppPreferencesKeys
import com.steurendo.bordo.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ImplPreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : PreferencesRepository {
    override fun getShowOnboarding(): Flow<Boolean> =
        AppPreferences.getValueFlow(
            key = AppPreferencesKeys.showOnboarding,
            default = true,
            context = context
        )

    override suspend fun setShowOnboarding(showOnboarding: Boolean) =
        AppPreferences.setValue(
            value = showOnboarding,
            key = AppPreferencesKeys.showOnboarding,
            context = context
        )
}

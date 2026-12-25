package com.steurendo.bordo.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

object AppPreferencesKeys {
    val showOnboarding = booleanPreferencesKey("show_onboarding")
}

object AppPreferences {
    private const val DATASTORE_NAME = "bordo_preferences"
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = DATASTORE_NAME)

    suspend fun <T : Any> setValue(value: T?, key: Preferences.Key<T>, context: Context) {
        context.dataStore.edit {
            if (value == null) it.remove(key)
            else it[key] = value
        }
    }

    fun <T : Any> getValueFlow(key: Preferences.Key<T>, context: Context): Flow<T?> =
        context.dataStore.data.catch { exception ->
            when (exception) {
                is IOException -> emit(emptyPreferences())
                else -> throw exception
            }
        }.map { it[key] }

    fun <T : Any> getValueFlow(key: Preferences.Key<T>, default: T, context: Context): Flow<T> =
        getValueFlow(key, context).map { it ?: default }
}
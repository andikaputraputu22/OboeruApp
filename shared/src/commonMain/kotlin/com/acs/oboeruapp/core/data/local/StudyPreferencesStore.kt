package com.acs.oboeruapp.core.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class StudyPreferencesStore(
    private val dataStore: DataStore<Preferences>,
) {
    val showFurigana: Flow<Boolean> = dataStore.data
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyPreferences())
        }
        .map { prefs ->
            prefs[KEY_SHOW_FURIGANA] ?: DEFAULT_SHOW_FURIGANA
        }
        .distinctUntilChanged()

    suspend fun setShowFurigana(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_FURIGANA] = enabled
        }
    }

    suspend fun toggleFurigana() {
        dataStore.edit { prefs ->
            val current = prefs[KEY_SHOW_FURIGANA] ?: DEFAULT_SHOW_FURIGANA
            prefs[KEY_SHOW_FURIGANA] = !current
        }
    }

    private companion object {
        val KEY_SHOW_FURIGANA = booleanPreferencesKey("study_show_furigana")
        const val DEFAULT_SHOW_FURIGANA = true
    }
}

package com.acs.oboeruapp.core.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.acs.oboeruapp.core.i18n.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class LanguagePreferencesStore(
    private val dataStore: DataStore<Preferences>,
) {
    val language: Flow<AppLanguage> = dataStore.data
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyPreferences())
        }
        .map { prefs ->
            AppLanguage.fromCode(prefs[KEY_APP_LANGUAGE])
        }
        .distinctUntilChanged()

    suspend fun getCurrentLanguage(): AppLanguage = language.first()

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = language.code
        }
    }

    private companion object {
        val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
    }
}

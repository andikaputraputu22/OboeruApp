package com.acs.oboeruapp.core.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.acs.oboeruapp.core.notification.ReminderTimeFormatter
import com.acs.oboeruapp.core.notification.StudyReminderConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ReminderPreferencesStore(
    private val dataStore: DataStore<Preferences>,
) {
    val config: Flow<StudyReminderConfig> = dataStore.data
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyPreferences())
        }
        .map { prefs -> prefs.toReminderConfig() }
        .distinctUntilChanged()

    val isHomePromptDismissed: Flow<Boolean> = dataStore.data
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyPreferences())
        }
        .map { prefs -> prefs[KEY_HOME_PROMPT_DISMISSED] ?: false }
        .distinctUntilChanged()

    suspend fun getConfig(): StudyReminderConfig = config.first()

    suspend fun setHomePromptDismissed(dismissed: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HOME_PROMPT_DISMISSED] = dismissed
        }
    }

    suspend fun save(
        enabled: Boolean,
        hour: Int,
        minute: Int,
    ) {
        val safeHour = ReminderTimeFormatter.clampHour(hour)
        val safeMinute = ReminderTimeFormatter.clampMinute(minute)
        dataStore.edit { prefs ->
            prefs[KEY_ENABLED] = enabled
            prefs[KEY_HOUR] = safeHour
            prefs[KEY_MINUTE] = safeMinute
        }
    }

    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_ENABLED)
            prefs.remove(KEY_HOUR)
            prefs.remove(KEY_MINUTE)
            prefs.remove(KEY_HOME_PROMPT_DISMISSED)
        }
    }

    private fun Preferences.toReminderConfig(): StudyReminderConfig = StudyReminderConfig(
        enabled = this[KEY_ENABLED] ?: false,
        hour = ReminderTimeFormatter.clampHour(this[KEY_HOUR] ?: StudyReminderConfig.DEFAULT_HOUR),
        minute = ReminderTimeFormatter.clampMinute(this[KEY_MINUTE] ?: StudyReminderConfig.DEFAULT_MINUTE),
    )

    private companion object {
        val KEY_ENABLED = booleanPreferencesKey("study_reminder_enabled")
        val KEY_HOUR = intPreferencesKey("study_reminder_hour")
        val KEY_MINUTE = intPreferencesKey("study_reminder_minute")
        val KEY_HOME_PROMPT_DISMISSED = booleanPreferencesKey("study_reminder_home_prompt_dismissed")
    }
}

package com.acs.oboeruapp.core.data.sync

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class SyncMetadata(
    val lastSyncedUserId: String? = null,
    val lastSyncedAtMillis: Long? = null,
    val lastRemoteWatermarkMillis: Long = 0L,
)

class SyncPreferencesStore(
    private val dataStore: DataStore<Preferences>,
) {
    val metadata: Flow<SyncMetadata> = dataStore.data
        .catch { e ->
            if (e is CancellationException) throw e
            emit(emptyPreferences())
        }
        .map { prefs ->
            SyncMetadata(
                lastSyncedUserId = prefs[KEY_LAST_SYNCED_USER_ID]?.takeIf { it.isNotBlank() },
                lastSyncedAtMillis = prefs[KEY_LAST_SYNCED_AT_MILLIS],
                lastRemoteWatermarkMillis = prefs[KEY_LAST_REMOTE_WATERMARK_MILLIS] ?: 0L,
            )
        }
        .distinctUntilChanged()

    suspend fun getMetadata(): SyncMetadata = metadata.first()

    suspend fun saveSyncSuccess(
        userId: String,
        syncedAtMillis: Long,
        remoteWatermarkMillis: Long,
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNCED_USER_ID] = userId
            prefs[KEY_LAST_SYNCED_AT_MILLIS] = syncedAtMillis
            prefs[KEY_LAST_REMOTE_WATERMARK_MILLIS] = remoteWatermarkMillis
        }
    }

    suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_LAST_SYNCED_USER_ID)
            prefs.remove(KEY_LAST_SYNCED_AT_MILLIS)
            prefs.remove(KEY_LAST_REMOTE_WATERMARK_MILLIS)
        }
    }

    private companion object {
        val KEY_LAST_SYNCED_USER_ID = stringPreferencesKey("sync_last_user_id")
        val KEY_LAST_SYNCED_AT_MILLIS = longPreferencesKey("sync_last_synced_at_millis")
        val KEY_LAST_REMOTE_WATERMARK_MILLIS = longPreferencesKey("sync_last_remote_watermark_millis")
    }
}

package com.acs.oboeruapp.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.acs.oboeruapp.core.audio.AndroidJapaneseSpeechPlayer
import com.acs.oboeruapp.core.audio.JapaneseSpeechPlayer
import com.acs.oboeruapp.core.data.local.AndroidDatabaseDriverFactory
import com.acs.oboeruapp.core.data.local.DATA_STORE_FILE_NAME
import com.acs.oboeruapp.core.data.local.DatabaseDriverFactory
import com.acs.oboeruapp.core.data.local.createAppDataStore
import com.acs.oboeruapp.core.notification.AndroidStudyReminderScheduler
import com.acs.oboeruapp.core.notification.StudyReminderScheduler
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<DataStore<Preferences>> {
        val context: Context = get()
        createAppDataStore {
            context.filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath
        }
    }

    single<DatabaseDriverFactory> {
        AndroidDatabaseDriverFactory(context = get())
    }

    single<JapaneseSpeechPlayer> {
        AndroidJapaneseSpeechPlayer(context = get())
    }

    single<StudyReminderScheduler> {
        AndroidStudyReminderScheduler(
            context = get(),
            timeProvider = get(),
        )
    }
}

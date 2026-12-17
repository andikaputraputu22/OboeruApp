package com.acs.oboeruapp.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.acs.oboeruapp.core.data.local.ReminderPreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

class StudyReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val koin = GlobalContext.getOrNull() ?: return@launch
                val preferencesStore = koin.get<ReminderPreferencesStore>()
                val scheduler = koin.get<StudyReminderScheduler>()

                val config = preferencesStore.getConfig()
                if (config.enabled) {
                    scheduler.scheduleDaily(config.hour, config.minute)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Never crash the process on a transient boot/timezone broadcast error.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
        )
    }
}

package com.acs.oboeruapp.core.notification

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.acs.oboeruapp.core.data.local.LanguagePreferencesStore
import com.acs.oboeruapp.core.data.local.ReminderPreferencesStore
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.shared.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

class StudyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val koin = GlobalContext.getOrNull() ?: return@launch
                val preferencesStore = koin.get<ReminderPreferencesStore>()
                val languageStore = koin.getOrNull<LanguagePreferencesStore>()
                val scheduler = koin.get<StudyReminderScheduler>()

                val config = preferencesStore.getConfig()
                if (!config.enabled) return@launch

                val language = languageStore?.getCurrentLanguage() ?: AppLanguage.DEFAULT

                if (canPostNotification(appContext)) {
                    showReminderNotification(appContext, language)
                }

                // Schedule the next day's reminder after firing today's slot.
                val androidScheduler = scheduler as? AndroidStudyReminderScheduler
                if (androidScheduler != null) {
                    androidScheduler.scheduleNextDayAfterFire(config.hour, config.minute)
                } else {
                    scheduler.scheduleDaily(config.hour, config.minute)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Never crash the process on a transient background broadcast error.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun canPostNotification(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun showReminderNotification(context: Context, language: AppLanguage) {
        AndroidStudyReminderScheduler.ensureNotificationChannel(context)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                AndroidStudyReminderScheduler.ALARM_REQUEST_CODE,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val notification = NotificationCompat.Builder(context, AndroidStudyReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_oboeru)
            .setContentTitle(StudyReminderCopy.title(language))
            .setContentText(StudyReminderCopy.body(language))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .apply {
                if (contentIntent != null) {
                    setContentIntent(contentIntent)
                }
            }
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                AndroidStudyReminderScheduler.NOTIFICATION_INT_ID,
                notification,
            )
        }
    }
}

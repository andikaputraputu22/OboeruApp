package com.acs.oboeruapp.core.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.acs.oboeruapp.core.domain.time.TimeProvider
import kotlinx.coroutines.CancellationException

class AndroidStudyReminderScheduler(
    private val context: Context,
    private val timeProvider: TimeProvider,
) : StudyReminderScheduler {

    override suspend fun getPermissionState(): NotificationPermissionState =
        AndroidNotificationPermissionBridge.getPermissionState(context)

    override suspend fun requestPermission(): Boolean =
        AndroidNotificationPermissionBridge.requestPermission(context)

    override suspend fun scheduleDaily(hour: Int, minute: Int): Result<Unit> =
        scheduleFromReference(
            hour = hour,
            minute = minute,
            referenceEpochMillis = timeProvider.nowEpochMillis(),
        )

    internal suspend fun scheduleNextDayAfterFire(hour: Int, minute: Int): Result<Unit> =
        scheduleFromReference(
            hour = hour,
            minute = minute,
            // Advance past the current minute so early AlarmManager wakeups never double-fire.
            referenceEpochMillis = timeProvider.nowEpochMillis() + POST_FIRE_BUFFER_MILLIS,
        )

    private fun scheduleFromReference(
        hour: Int,
        minute: Int,
        referenceEpochMillis: Long,
    ): Result<Unit> {
        return try {
            ensureNotificationChannel(context)
            val triggerAtMillis = ReminderTimeFormatter.computeNextTriggerEpochMillis(
                nowEpochMillis = referenceEpochMillis,
                hour = hour,
                minute = minute,
            )
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return Result.failure(IllegalStateException("AlarmManager is unavailable on this device."))

            val pendingIntent = buildAlarmPendingIntent(
                context = context,
                flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ) ?: return Result.failure(IllegalStateException("Unable to create reminder PendingIntent."))

            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                DELIVERY_WINDOW_MILLIS,
                pendingIntent,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun cancel() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val existing = buildAlarmPendingIntent(
            context = context,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null) {
            alarmManager?.cancel(existing)
            existing.cancel()
        }
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_INT_ID)
    }

    override fun openNotificationSettings() {
        val primaryIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(primaryIntent) }.isSuccess
        if (!opened) {
            val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallbackIntent) }
        }
    }

    internal companion object {
        private const val LEGACY_CHANNEL_ID: String = "oboeru_daily_reminders"
        const val CHANNEL_ID: String = "oboeru_daily_reminders_v2"
        const val CHANNEL_NAME: String = "Daily Study Reminders"
        const val CHANNEL_DESCRIPTION: String = "Gentle daily reminders to keep your Japanese study streak alive."
        const val ALARM_REQUEST_CODE: Int = 4001
        const val NOTIFICATION_INT_ID: Int = 4001
        private const val DELIVERY_WINDOW_MILLIS: Long = 60_000L
        private const val POST_FIRE_BUFFER_MILLIS: Long = 65_000L

        fun ensureNotificationChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = CHANNEL_DESCRIPTION
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        fun buildAlarmPendingIntent(context: Context, flags: Int): PendingIntent? {
            val intent = Intent(context, StudyReminderReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                flags,
            )
        }
    }
}

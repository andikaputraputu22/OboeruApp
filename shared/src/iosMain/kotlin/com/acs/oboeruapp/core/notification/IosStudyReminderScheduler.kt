package com.acs.oboeruapp.core.notification

import com.acs.oboeruapp.core.data.local.LanguagePreferencesStore
import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSDateComponents
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
class IosStudyReminderScheduler(
    private val languagePreferencesStore: LanguagePreferencesStore,
) : StudyReminderScheduler {

    private val center: UNUserNotificationCenter
        get() = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun getPermissionState(): NotificationPermissionState =
        suspendCancellableCoroutine { continuation ->
            center.getNotificationSettingsWithCompletionHandler { settings ->
                if (!continuation.isActive) return@getNotificationSettingsWithCompletionHandler
                val state = when (settings?.authorizationStatus) {
                    UNAuthorizationStatusAuthorized,
                    UNAuthorizationStatusProvisional,
                    UNAuthorizationStatusEphemeral,
                    -> NotificationPermissionState.GRANTED

                    UNAuthorizationStatusDenied -> NotificationPermissionState.DENIED
                    UNAuthorizationStatusNotDetermined -> NotificationPermissionState.NOT_DETERMINED
                    else -> NotificationPermissionState.NOT_DETERMINED
                }
                continuation.resume(state)
            }
        }

    override suspend fun requestPermission(): Boolean =
        suspendCancellableCoroutine { continuation ->
            val options = UNAuthorizationOptionAlert or
                UNAuthorizationOptionSound or
                UNAuthorizationOptionBadge
            center.requestAuthorizationWithOptions(options) { granted, _ ->
                if (continuation.isActive) {
                    continuation.resume(granted)
                }
            }
        }

    override suspend fun scheduleDaily(hour: Int, minute: Int): Result<Unit> {
        val safeHour = ReminderTimeFormatter.clampHour(hour)
        val safeMinute = ReminderTimeFormatter.clampMinute(minute)

        val language = languagePreferencesStore.getCurrentLanguage()

        center.removePendingNotificationRequestsWithIdentifiers(listOf(StudyReminderCopy.NOTIFICATION_ID))

        val content = UNMutableNotificationContent().apply {
            setTitle(StudyReminderCopy.title(language))
            setBody(StudyReminderCopy.body(language))
            setSound(UNNotificationSound.defaultSound)
        }

        val dateComponents = NSDateComponents().apply {
            setHour(safeHour.toLong())
            setMinute(safeMinute.toLong())
        }

        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
            dateComponents = dateComponents,
            repeats = true,
        )

        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = StudyReminderCopy.NOTIFICATION_ID,
            content = content,
            trigger = trigger,
        )

        return suspendCancellableCoroutine { continuation ->
            center.addNotificationRequest(request) { error ->
                if (!continuation.isActive) return@addNotificationRequest
                if (error == null) {
                    continuation.resume(Result.success(Unit))
                } else {
                    continuation.resume(
                        Result.failure(
                            IllegalStateException(error.localizedDescription),
                        ),
                    )
                }
            }
        }
    }

    override suspend fun cancel() {
        val ids = listOf(StudyReminderCopy.NOTIFICATION_ID)
        center.removePendingNotificationRequestsWithIdentifiers(ids)
        center.removeDeliveredNotificationsWithIdentifiers(ids)
    }

    override fun openNotificationSettings() {
        dispatch_async(dispatch_get_main_queue()) {
            val app = UIApplication.sharedApplication
            val notifUrl = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString)
            val targetUrl = if (notifUrl != null && app.canOpenURL(notifUrl)) {
                notifUrl
            } else {
                NSURL.URLWithString(UIApplicationOpenSettingsURLString)
            } ?: return@dispatch_async

            app.openURL(
                url = targetUrl,
                options = emptyMap<Any?, Any?>(),
                completionHandler = null,
            )
        }
    }
}

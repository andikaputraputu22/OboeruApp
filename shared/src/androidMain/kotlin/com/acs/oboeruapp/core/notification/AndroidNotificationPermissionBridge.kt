package com.acs.oboeruapp.core.notification

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lifecycle-safe bridge connecting [MainActivity]'s Activity Result launcher for
 * `POST_NOTIFICATIONS` (API 33+) with [AndroidStudyReminderScheduler] without retaining
 * an Activity reference in Koin.
 */
object AndroidNotificationPermissionBridge {

    private const val PREFS_NAME = "oboeru_notification_prefs"
    private const val KEY_ASKED_PERMISSION = "asked_post_notifications"

    private val lock = Any()
    private val requestMutex = Mutex()
    private var requestLauncher: (() -> Unit)? = null
    private var pendingResult: CompletableDeferred<Boolean>? = null

    fun attach(launcher: () -> Unit) {
        synchronized(lock) {
            requestLauncher = launcher
        }
    }

    fun detach(launcher: () -> Unit) {
        synchronized(lock) {
            if (requestLauncher === launcher) {
                requestLauncher = null
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        val deferred = synchronized(lock) {
            val current = pendingResult
            pendingResult = null
            current
        }
        deferred?.complete(granted)
    }

    fun getPermissionState(context: Context): NotificationPermissionState {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return if (notificationsEnabled) {
                NotificationPermissionState.GRANTED
            } else {
                NotificationPermissionState.DENIED
            }
        }

        val hasRuntimePermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasRuntimePermission) {
            return if (notificationsEnabled) {
                NotificationPermissionState.GRANTED
            } else {
                NotificationPermissionState.DENIED
            }
        }

        val askedBefore = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ASKED_PERMISSION, false)

        return if (askedBefore) {
            NotificationPermissionState.DENIED
        } else {
            NotificationPermissionState.NOT_DETERMINED
        }
    }

    suspend fun requestPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        if (
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        return requestMutex.withLock {
            val launcher = synchronized(lock) { requestLauncher } ?: return@withLock false
            val deferred = CompletableDeferred<Boolean>()
            synchronized(lock) {
                pendingResult?.cancel()
                pendingResult = deferred
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ASKED_PERMISSION, true)
                .apply()

            try {
                withContext(Dispatchers.Main.immediate) {
                    launcher()
                }
                deferred.await()
            } finally {
                synchronized(lock) {
                    if (pendingResult === deferred) {
                        pendingResult = null
                    }
                }
            }
        }
    }
}

package com.acs.oboeruapp.core.notification

interface StudyReminderScheduler {
    suspend fun getPermissionState(): NotificationPermissionState
    suspend fun requestPermission(): Boolean
    suspend fun scheduleDaily(hour: Int, minute: Int): Result<Unit>
    suspend fun cancel()
    fun openNotificationSettings()
}

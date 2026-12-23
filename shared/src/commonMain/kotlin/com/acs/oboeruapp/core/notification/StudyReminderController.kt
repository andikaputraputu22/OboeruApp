package com.acs.oboeruapp.core.notification

import com.acs.oboeruapp.core.data.local.ReminderPreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class StudyReminderUiState(
    val config: StudyReminderConfig = StudyReminderConfig(),
    val isHomePromptDismissed: Boolean = true,
    val permissionState: NotificationPermissionState = NotificationPermissionState.NOT_DETERMINED,
    val isUpdating: Boolean = false,
    val error: StudyReminderError? = null,
    val deniedAttentionTick: Int = 0,
) {
    val showHomePrompt: Boolean
        get() = !config.enabled && !isHomePromptDismissed
}

/**
 * Shared coordinator for Daily Reminder state, permission checks, and OS scheduling.
 * Injected into both HomeViewModel and ProfileViewModel so state stays synchronized
 * and concurrent toggle/time updates are serialized through a single [Mutex].
 */
class StudyReminderController(
    private val preferencesStore: ReminderPreferencesStore,
    private val scheduler: StudyReminderScheduler,
) {
    private val permissionState = MutableStateFlow(NotificationPermissionState.NOT_DETERMINED)
    private val isUpdating = MutableStateFlow(false)
    private val errorState = MutableStateFlow<StudyReminderError?>(null)
    private val deniedAttentionTick = MutableStateFlow(0)
    private val mutex = Mutex()

    private val interactionStateFlow = combine(
        permissionState,
        isUpdating,
        errorState,
        deniedAttentionTick,
    ) { permission, updating, error, attentionTick ->
        ReminderInteractionState(
            permissionState = permission,
            isUpdating = updating,
            error = error,
            deniedAttentionTick = attentionTick,
        )
    }

    val state: Flow<StudyReminderUiState> = combine(
        preferencesStore.config,
        preferencesStore.isHomePromptDismissed,
        interactionStateFlow,
    ) { config, dismissed, interaction ->
        StudyReminderUiState(
            config = config,
            isHomePromptDismissed = dismissed,
            permissionState = interaction.permissionState,
            isUpdating = interaction.isUpdating,
            error = interaction.error,
            deniedAttentionTick = interaction.deniedAttentionTick,
        )
    }

    suspend fun refreshPermission() {
        try {
            permissionState.value = scheduler.getPermissionState()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Retain last known state on transient platform query error.
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        mutex.withLock {
            isUpdating.value = true
            errorState.value = null
            try {
                val current = preferencesStore.getConfig()
                if (enabled) {
                    var permState = scheduler.getPermissionState()
                    val wasAlreadyDenied = permState == NotificationPermissionState.DENIED
                    if (permState == NotificationPermissionState.NOT_DETERMINED) {
                        scheduler.requestPermission()
                        permState = scheduler.getPermissionState()
                    }
                    permissionState.value = permState

                    if (permState != NotificationPermissionState.GRANTED) {
                        if (wasAlreadyDenied) {
                            deniedAttentionTick.value += 1
                        }
                        withContext(NonCancellable) {
                            preferencesStore.save(
                                enabled = false,
                                hour = current.hour,
                                minute = current.minute,
                            )
                        }
                        return@withLock
                    }

                    scheduler.scheduleDaily(current.hour, current.minute)
                        .onSuccess {
                            withContext(NonCancellable) {
                                preferencesStore.save(
                                    enabled = true,
                                    hour = current.hour,
                                    minute = current.minute,
                                )
                                preferencesStore.setHomePromptDismissed(true)
                            }
                        }
                        .onFailure {
                            errorState.value = StudyReminderError.SCHEDULE_FAILED
                        }
                } else {
                    withContext(NonCancellable) {
                        scheduler.cancel()
                        preferencesStore.save(
                            enabled = false,
                            hour = current.hour,
                            minute = current.minute,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                errorState.value = StudyReminderError.UPDATE_FAILED
            } finally {
                isUpdating.value = false
            }
        }
    }

    suspend fun selectTime(hour: Int, minute: Int) {
        mutex.withLock {
            isUpdating.value = true
            errorState.value = null
            try {
                val safeHour = ReminderTimeFormatter.clampHour(hour)
                val safeMinute = ReminderTimeFormatter.clampMinute(minute)
                val current = preferencesStore.getConfig()

                if (current.enabled) {
                    val permState = scheduler.getPermissionState()
                    permissionState.value = permState
                    if (permState == NotificationPermissionState.GRANTED) {
                        scheduler.scheduleDaily(safeHour, safeMinute)
                            .onSuccess {
                                withContext(NonCancellable) {
                                    preferencesStore.save(
                                        enabled = true,
                                        hour = safeHour,
                                        minute = safeMinute,
                                    )
                                }
                            }
                            .onFailure {
                                errorState.value = StudyReminderError.RESCHEDULE_FAILED
                            }
                    } else {
                        withContext(NonCancellable) {
                            preferencesStore.save(
                                enabled = false,
                                hour = safeHour,
                                minute = safeMinute,
                            )
                        }
                    }
                } else {
                    withContext(NonCancellable) {
                        preferencesStore.save(
                            enabled = false,
                            hour = safeHour,
                            minute = safeMinute,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                errorState.value = StudyReminderError.UPDATE_TIME_FAILED
            } finally {
                isUpdating.value = false
            }
        }
    }

    /**
     * Re-applies the active reminder schedule so OS-managed notification copy (especially on iOS)
     * stays in sync after the user switches the app language.
     */
    suspend fun rescheduleForLanguageChange() {
        mutex.withLock {
            try {
                val current = preferencesStore.getConfig()
                if (!current.enabled) return@withLock
                if (scheduler.getPermissionState() == NotificationPermissionState.GRANTED) {
                    scheduler.scheduleDaily(current.hour, current.minute)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort refresh; never disrupt language switching.
            }
        }
    }

    suspend fun dismissHomePrompt() {
        withContext(NonCancellable) {
            preferencesStore.setHomePromptDismissed(true)
        }
    }

    /**
     * Cancels any scheduled OS daily reminder and clears persisted reminder preferences
     * when the user deletes their account.
     */
    suspend fun clearForAccountDeletion() {
        mutex.withLock {
            withContext(NonCancellable) {
                runCatching { scheduler.cancel() }
                runCatching { preferencesStore.clear() }
                errorState.value = null
                deniedAttentionTick.value = 0
            }
        }
    }

    fun openNotificationSettings() {
        scheduler.openNotificationSettings()
    }

    private data class ReminderInteractionState(
        val permissionState: NotificationPermissionState,
        val isUpdating: Boolean,
        val error: StudyReminderError?,
        val deniedAttentionTick: Int,
    )
}

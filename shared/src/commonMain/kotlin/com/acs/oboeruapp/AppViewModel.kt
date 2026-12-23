package com.acs.oboeruapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.LanguagePreferencesStore
import com.acs.oboeruapp.core.data.local.ThemePreferencesStore
import com.acs.oboeruapp.core.data.sync.SyncManager
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.notification.StudyReminderController
import com.acs.oboeruapp.features.auth.domain.model.AuthState
import com.acs.oboeruapp.features.auth.domain.repository.AuthRepository
import com.acs.oboeruapp.features.onboarding.domain.repository.OnboardingRepository
import com.acs.oboeruapp.navigation.Screen
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppUiState(
    val authState: AuthState = AuthState.Loading,
    val initialDestination: Screen? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isThemeLoaded: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.DEFAULT,
    val isLanguageLoaded: Boolean = false,
)

class AppViewModel(
    authRepository: AuthRepository,
    private val onboardingRepository: OnboardingRepository,
    private val syncManager: SyncManager,
    themePreferencesStore: ThemePreferencesStore,
    private val languagePreferencesStore: LanguagePreferencesStore,
    private val studyReminderController: StudyReminderController,
) : ViewModel() {

    private val initialDestination = MutableStateFlow<Screen?>(null)
    private var languageUpdateJob: Job? = null

    val uiState: StateFlow<AppUiState> = combine(
        authRepository.authState,
        initialDestination,
        themePreferencesStore.themeMode,
        languagePreferencesStore.language,
    ) { authState, startDestination, themeMode, appLanguage ->
        AppUiState(
            authState = authState,
            initialDestination = startDestination,
            themeMode = themeMode,
            isThemeLoaded = true,
            appLanguage = appLanguage,
            isLanguageLoaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppUiState(),
    )

    init {
        viewModelScope.launch {
            val resolvedDestination = combine(
                authRepository.authState,
                onboardingRepository.hasCompletedOnboarding,
            ) { authState, hasCompletedOnboarding ->
                when (authState) {
                    is AuthState.Loading -> null
                    is AuthState.Authenticated -> Screen.Home
                    is AuthState.Unauthenticated -> {
                        if (hasCompletedOnboarding) Screen.Landing else Screen.Onboarding
                    }
                }
            }.first { it != null }

            initialDestination.value = resolvedDestination
        }

        viewModelScope.launch {
            combine(
                authRepository.authState,
                onboardingRepository.hasCompletedOnboarding,
            ) { authState, completed ->
                authState is AuthState.Authenticated && !completed
            }
                .filter { it }
                .take(1)
                .collect {
                    onboardingRepository.setOnboardingCompleted()
                }
        }

        viewModelScope.launch {
            authRepository.authState
                .map { (it as? AuthState.Authenticated)?.user?.id }
                .distinctUntilChanged()
                .filterNotNull()
                .collect {
                    if (authRepository.verifyActiveSession()) {
                        syncManager.syncInBackground()
                    }
                }
        }

        viewModelScope.launch {
            syncManager.sessionInvalidationSignals.collect {
                authRepository.verifyActiveSession()
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted()
        }
    }

    fun setLanguage(language: AppLanguage) {
        val previousJob = languageUpdateJob
        languageUpdateJob = viewModelScope.launch {
            previousJob?.cancelAndJoin()
            withContext(NonCancellable) {
                languagePreferencesStore.setLanguage(language)
                studyReminderController.rescheduleForLanguageChange()
            }
        }
    }
}

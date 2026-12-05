package com.acs.oboeruapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.acs.oboeruapp.core.data.local.ThemePreferencesStore
import com.acs.oboeruapp.core.data.sync.SyncManager
import com.acs.oboeruapp.core.designsystem.theme.ThemeMode
import com.acs.oboeruapp.features.auth.domain.model.AuthState
import com.acs.oboeruapp.features.auth.domain.repository.AuthRepository
import com.acs.oboeruapp.features.onboarding.domain.repository.OnboardingRepository
import com.acs.oboeruapp.navigation.Screen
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

data class AppUiState(
    val authState: AuthState = AuthState.Loading,
    val initialDestination: Screen? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isThemeLoaded: Boolean = false,
)

class AppViewModel(
    authRepository: AuthRepository,
    private val onboardingRepository: OnboardingRepository,
    private val syncManager: SyncManager,
    themePreferencesStore: ThemePreferencesStore,
) : ViewModel() {

    private val initialDestination = MutableStateFlow<Screen?>(null)

    val uiState: StateFlow<AppUiState> = combine(
        authRepository.authState,
        initialDestination,
        themePreferencesStore.themeMode,
    ) { authState, startDestination, themeMode ->
        AppUiState(
            authState = authState,
            initialDestination = startDestination,
            themeMode = themeMode,
            isThemeLoaded = true,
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
                    syncManager.syncInBackground()
                }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted()
        }
    }
}

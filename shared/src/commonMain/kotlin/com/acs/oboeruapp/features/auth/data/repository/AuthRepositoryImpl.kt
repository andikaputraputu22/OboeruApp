package com.acs.oboeruapp.features.auth.data.repository

import com.acs.oboeruapp.core.data.sync.SyncManager
import com.acs.oboeruapp.core.notification.StudyReminderController
import com.acs.oboeruapp.features.auth.domain.model.AuthProviderFormatter
import com.acs.oboeruapp.features.auth.domain.model.AuthSessionErrorClassifier
import com.acs.oboeruapp.features.auth.domain.model.AuthState
import com.acs.oboeruapp.features.auth.domain.model.AuthUser
import com.acs.oboeruapp.features.auth.domain.repository.AuthRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class AuthRepositoryImpl(
    private val supabase: SupabaseClient,
    private val syncManager: SyncManager,
    private val studyReminderController: StudyReminderController,
) : AuthRepository {

    private val sessionLifecycleMutex = Mutex()

    override val authState: Flow<AuthState> = supabase.auth.sessionStatus
        .map { status ->
            when (status) {
                is SessionStatus.Initializing -> AuthState.Loading
                is SessionStatus.Authenticated -> {
                    val user = status.session.user ?: supabase.auth.currentUserOrNull()
                    if (user != null) {
                        AuthState.Authenticated(user.toAuthUser())
                    } else {
                        AuthState.Unauthenticated
                    }
                }
                is SessionStatus.RefreshFailure -> {
                    val cachedUser = supabase.auth.currentUserOrNull()
                    if (cachedUser != null) {
                        AuthState.Authenticated(cachedUser.toAuthUser())
                    } else {
                        AuthState.Unauthenticated
                    }
                }
                is SessionStatus.NotAuthenticated -> AuthState.Unauthenticated
            }
        }
        .distinctUntilChanged()

    override suspend fun signInWithGoogle(): Result<Unit> = runAuthAction {
        supabase.auth.signInWith(Google)
    }

    override suspend fun signOut(): Result<Unit> = sessionLifecycleMutex.withLock {
        runAuthAction {
            syncManager.syncBestEffortBeforeSignOut()
            withContext(NonCancellable) {
                runCatching { syncManager.clearLocalUserData() }
                val remoteSignOut = runCatching { supabase.auth.signOut() }
                if (remoteSignOut.isFailure) {
                    // Fallback to local sign-out when offline or if the account was already
                    // deleted/revoked from another device, so the user is never trapped signed in.
                    runCatching { supabase.auth.signOut(SignOutScope.LOCAL) }
                }
            }
        }
    }

    override suspend fun deleteAccount(): Result<Unit> = sessionLifecycleMutex.withLock {
        runAuthAction {
            if (supabase.auth.currentUserOrNull() == null) {
                throw IllegalStateException("No authenticated session.")
            }

            // 1. Delete the remote auth user (and cascading cloud rows) first.
            //    If the device is offline or the RPC fails, abort before wiping any local state.
            supabase.postgrest.rpc(DELETE_OWN_ACCOUNT_RPC)

            // 2. Remote account is permanently removed — complete local cleanup atomically
            //    before clearing the local auth session so UI navigates cleanly to Landing.
            clearLocalSessionForInvalidAccount()
        }
    }

    override suspend fun verifyActiveSession(): Boolean = sessionLifecycleMutex.withLock {
        if (supabase.auth.currentUserOrNull() == null) return@withLock false
        try {
            supabase.auth.retrieveUserForCurrentSession(updateSession = true)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val initialError = buildErrorSummary(e)
            if (!AuthSessionErrorClassifier.isPermanentInvalidSession(initialError)) {
                // Offline, timeout, or transient 5xx: preserve offline-first session.
                return@withLock true
            }

            // If the access token simply expired while the account is still valid, try
            // refreshing once before concluding the account/session was deleted or revoked.
            if (AuthSessionErrorClassifier.isRecoverableJwtExpiry(initialError)) {
                val recovered = try {
                    supabase.auth.refreshCurrentSession()
                    supabase.auth.retrieveUserForCurrentSession(updateSession = true)
                    true
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (refreshError: Exception) {
                    val refreshSummary = buildErrorSummary(refreshError)
                    if (!AuthSessionErrorClassifier.isPermanentInvalidSession(refreshSummary)) {
                        return@withLock true
                    }
                    false
                }
                if (recovered) return@withLock true
            }

            // Server explicitly confirmed the user/session no longer exists (e.g. deleted on
            // another device). Clear local data and sign out locally to redirect to Landing.
            clearLocalSessionForInvalidAccount()
            false
        }
    }

    private suspend fun clearLocalSessionForInvalidAccount() {
        withContext(NonCancellable) {
            studyReminderController.clearForAccountDeletion()
            runCatching { syncManager.clearLocalUserData() }
            runCatching { supabase.auth.signOut(SignOutScope.LOCAL) }
        }
    }

    private fun buildErrorSummary(error: Throwable): String = buildString {
        append(error::class.simpleName.orEmpty())
        append(' ')
        append(error.message.orEmpty())
        error.cause?.message?.let {
            append(' ')
            append(it)
        }
    }

    private suspend fun runAuthAction(block: suspend () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun UserInfo.toAuthUser(): AuthUser {
        val metadata = userMetadata
        val rawProvider = appMetadata?.stringOrNull("provider")
            ?: identities?.firstOrNull()?.provider
        return AuthUser(
            id = id,
            email = email,
            displayName = metadata?.stringOrNull("full_name")
                ?: metadata?.stringOrNull("name"),
            photoUrl = metadata?.stringOrNull("avatar_url")
                ?: metadata?.stringOrNull("picture"),
            authProvider = AuthProviderFormatter.format(rawProvider),
        )
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private companion object {
        const val DELETE_OWN_ACCOUNT_RPC = "delete_own_account"
    }
}



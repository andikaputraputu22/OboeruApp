package com.acs.oboeruapp.features.auth.domain.model

data class AuthUser(
    val id: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
    val authProvider: String? = null,
)

object AuthProviderFormatter {
    fun format(rawProvider: String?): String? {
        val normalized = rawProvider?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return when (normalized) {
            "google" -> "Google"
            "apple" -> "Apple"
            "email" -> "Email"
            else -> normalized.replaceFirstChar { it.uppercase() }
        }
    }
}

object AuthSessionErrorClassifier {
    /**
     * Returns true ONLY when Supabase Auth explicitly reports that the current user or session
     * is permanently invalid (e.g., deleted on another device or revoked).
     *
     * Network failures, timeouts, and 5xx server outages always return false so offline-first
     * sessions are never cleared or signed out.
     */
    fun isPermanentInvalidSession(rawMessage: String?): Boolean {
        val lower = rawMessage?.lowercase()?.trim().orEmpty()
        if (lower.isEmpty()) return false
        if (isTransientError(lower)) return false

        return lower.contains("user_not_found") ||
            lower.contains("session_not_found") ||
            lower.contains("user from sub claim in jwt does not exist") ||
            lower.contains("session from session_id claim in jwt does not exist") ||
            lower.contains("invalid_jwt") ||
            lower.contains("bad_jwt") ||
            lower.contains("invalid claim") ||
            lower.contains("jwt expired") ||
            lower.contains("token is expired") ||
            lower.contains("invalid refresh token") ||
            lower.contains("refresh_token_not_found") ||
            lower.contains("401") ||
            lower.contains("403") ||
            lower.contains("unauthorized")
    }

    /**
     * Returns true when an error may simply be an expired short-lived access token whose
     * refresh token could still be valid on a live account.
     */
    fun isRecoverableJwtExpiry(rawMessage: String?): Boolean {
        val lower = rawMessage?.lowercase()?.trim().orEmpty()
        if (lower.isEmpty()) return false
        if (lower.contains("user_not_found") ||
            lower.contains("user from sub claim in jwt does not exist") ||
            lower.contains("session_not_found") ||
            lower.contains("session from session_id claim in jwt does not exist") ||
            lower.contains("invalid refresh token") ||
            lower.contains("refresh_token_not_found")
        ) {
            return false
        }
        return lower.contains("jwt expired") ||
            lower.contains("token is expired") ||
            lower.contains("401") ||
            lower.contains("unauthorized")
    }

    private fun isTransientError(lower: String): Boolean =
        lower.contains("unknownhost") ||
            lower.contains("unable to resolve host") ||
            lower.contains("failed to connect") ||
            lower.contains("connectexception") ||
            lower.contains("socket") ||
            lower.contains("timeout") ||
            lower.contains("timed out") ||
            lower.contains("offline") ||
            lower.contains("nsurlerrordomain") ||
            lower.contains("http 500") ||
            lower.contains("http 502") ||
            lower.contains("http 503") ||
            lower.contains("http 504") ||
            lower.contains("status: 500") ||
            lower.contains("status: 502") ||
            lower.contains("status: 503") ||
            lower.contains("status: 504") ||
            lower.contains("bad gateway") ||
            lower.contains("service unavailable")
}


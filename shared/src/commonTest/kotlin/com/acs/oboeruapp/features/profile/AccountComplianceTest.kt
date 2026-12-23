package com.acs.oboeruapp.features.profile

import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.features.auth.domain.model.AuthProviderFormatter
import com.acs.oboeruapp.features.auth.domain.model.AuthSessionErrorClassifier
import com.acs.oboeruapp.features.profile.ui.DeleteAccountError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AccountComplianceTest {

    @Test
    fun authProviderFormatterNormalizesKnownAndCustomProviders() {
        assertEquals("Google", AuthProviderFormatter.format("google"))
        assertEquals("Google", AuthProviderFormatter.format("  GOOGLE "))
        assertEquals("Apple", AuthProviderFormatter.format("apple"))
        assertEquals("Email", AuthProviderFormatter.format("email"))
        assertEquals("Github", AuthProviderFormatter.format("github"))
        assertNull(AuthProviderFormatter.format(null))
        assertNull(AuthProviderFormatter.format("   "))
    }

    @Test
    fun deleteAccountErrorClassifiesNetworkRpcAndGenericFailures() {
        assertEquals(
            DeleteAccountError.NETWORK_UNREACHABLE,
            DeleteAccountError.classify("java.net.UnknownHostException: Unable to resolve host"),
        )
        assertEquals(
            DeleteAccountError.NETWORK_UNREACHABLE,
            DeleteAccountError.classify("NSURLErrorDomain Code=-1009 The Internet connection appears to be offline."),
        )
        assertEquals(
            DeleteAccountError.NETWORK_UNREACHABLE,
            DeleteAccountError.classify("Request timed out"),
        )
        assertEquals(
            DeleteAccountError.RPC_NOT_AVAILABLE,
            DeleteAccountError.classify("PGRST202: Could not find the function public.delete_own_account"),
        )
        assertEquals(
            DeleteAccountError.RPC_NOT_AVAILABLE,
            DeleteAccountError.classify("function public.delete_own_account() does not exist"),
        )
        assertEquals(
            DeleteAccountError.GENERIC,
            DeleteAccountError.classify("Unexpected server error"),
        )
        assertEquals(
            DeleteAccountError.GENERIC,
            DeleteAccountError.classify(null),
        )
    }

    @Test
    fun deleteAccountErrorHasDistinctNonBlankEnAndIdMessages() {
        DeleteAccountError.entries.forEach { error ->
            val en = error.localizedMessage(AppLanguage.ENGLISH)
            val id = error.localizedMessage(AppLanguage.INDONESIAN)
            assertTrue(en.isNotBlank(), "EN message blank for $error")
            assertTrue(id.isNotBlank(), "ID message blank for $error")
            assertNotEquals(en, id, "EN and ID messages should differ for $error")
        }
    }

    @Test
    fun sessionErrorClassifierDetectsDeletedUserAndRevokedSession() {
        assertTrue(
            AuthSessionErrorClassifier.isPermanentInvalidSession(
                "AuthRestException 403 user_not_found: User from sub claim in JWT does not exist",
            ),
        )
        assertTrue(
            AuthSessionErrorClassifier.isPermanentInvalidSession(
                "AuthRestException 401 session_not_found: Session from session_id claim in JWT does not exist",
            ),
        )
        assertTrue(
            AuthSessionErrorClassifier.isPermanentInvalidSession(
                "Invalid Refresh Token: Refresh Token Not Found",
            ),
        )
    }

    @Test
    fun sessionErrorClassifierNeverInvalidatesOnOfflineOrTransientErrors() {
        assertFalse(
            AuthSessionErrorClassifier.isPermanentInvalidSession(
                "UnknownHostException: Unable to resolve host",
            ),
        )
        assertFalse(
            AuthSessionErrorClassifier.isPermanentInvalidSession(
                "NSURLErrorDomain Code=-1009 The Internet connection appears to be offline.",
            ),
        )
        assertFalse(
            AuthSessionErrorClassifier.isPermanentInvalidSession(
                "Request timed out",
            ),
        )
        assertFalse(
            AuthSessionErrorClassifier.isPermanentInvalidSession(
                "HTTP 503 Service Unavailable",
            ),
        )
        assertFalse(AuthSessionErrorClassifier.isPermanentInvalidSession(null))
        assertFalse(AuthSessionErrorClassifier.isPermanentInvalidSession(""))
    }

    @Test
    fun sessionErrorClassifierDistinguishesRecoverableJwtExpiryFromDeletedUser() {
        assertTrue(
            AuthSessionErrorClassifier.isRecoverableJwtExpiry(
                "401 Unauthorized: JWT expired",
            ),
        )
        assertFalse(
            AuthSessionErrorClassifier.isRecoverableJwtExpiry(
                "403 user_not_found: User from sub claim in JWT does not exist",
            ),
        )
        assertFalse(
            AuthSessionErrorClassifier.isRecoverableJwtExpiry(
                "401 session_not_found: Session from session_id claim in JWT does not exist",
            ),
        )
    }
}

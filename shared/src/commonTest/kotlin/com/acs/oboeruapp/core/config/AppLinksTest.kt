package com.acs.oboeruapp.core.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppLinksTest {

    @Test
    fun legalUrlsAreHttpsAndNonBlank() {
        assertTrue(AppLinks.PRIVACY_POLICY_URL.startsWith("https://"))
        assertTrue(AppLinks.TERMS_OF_USE_URL.startsWith("https://"))
        assertTrue(AppLinks.SUPPORT_EMAIL.contains("@"))
        assertTrue(AppLinks.APP_VERSION.isNotBlank())
    }

    @Test
    fun storeUrlSelectsPlayStoreForAndroidAndAppStoreForIos() {
        assertEquals(
            AppLinks.PLAY_STORE_URL,
            AppLinks.storeUrlForPlatform("Android 35"),
        )
        assertEquals(
            AppLinks.PLAY_STORE_URL,
            AppLinks.storeUrlForPlatform("  android 14 "),
        )
        assertEquals(
            AppLinks.APP_STORE_REVIEW_URL,
            AppLinks.storeUrlForPlatform("iOS 18.2"),
        )
        assertEquals(
            AppLinks.APP_STORE_REVIEW_URL,
            AppLinks.storeUrlForPlatform("iPhone OS 16.0"),
        )
    }

    @Test
    fun feedbackMailtoUriPercentEncodesSubjectAndBody() {
        val uri = AppLinks.buildFeedbackMailtoUri(
            platformName = "iOS 18.2",
            appVersion = "1.0.0",
        )
        assertTrue(uri.startsWith("mailto:${AppLinks.SUPPORT_EMAIL}?subject="))
        assertTrue(uri.contains("Oboeru%20v1.0.0%20Feedback"))
        assertTrue(uri.contains("Platform%3A%20iOS%2018.2"))
        assertTrue(!uri.contains(" "))
        assertTrue(!uri.contains("\n"))
    }

    @Test
    fun feedbackMailtoUriHandlesBlankInputsSafely() {
        val uri = AppLinks.buildFeedbackMailtoUri(
            platformName = "   ",
            appVersion = "",
        )
        assertTrue(uri.contains("Oboeru%20v${AppLinks.APP_VERSION}%20Feedback"))
        assertTrue(uri.contains("Platform%3A%20Unknown"))
    }

    @Test
    fun encodeQueryValuePreservesUnreservedAndEncodesSpecialChars() {
        assertEquals("abc-123_456.789~", AppLinks.encodeQueryValue("abc-123_456.789~"))
        assertEquals("Hello%20World%21%0A", AppLinks.encodeQueryValue("Hello World!\n"))
    }
}

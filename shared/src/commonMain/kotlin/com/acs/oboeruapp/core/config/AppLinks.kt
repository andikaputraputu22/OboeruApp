package com.acs.oboeruapp.core.config

import com.acs.oboeruapp.getPlatform

/**
 * Centralized legal, support, and store URLs for Oboeru.
 *
 * Placeholder links below are ready for a single-file swap prior to
 * Google Play and App Store submission.
 */
object AppLinks {
    const val APP_VERSION: String = "1.0.0"

    // TODO(release): Replace with hosted live Privacy Policy and Terms of Use URLs before store submission.
    const val PRIVACY_POLICY_URL: String = "https://oboeru.app/privacy"
    const val TERMS_OF_USE_URL: String = "https://oboeru.app/terms"

    // TODO(release): Replace with monitored support email before store submission.
    const val SUPPORT_EMAIL: String = "support@oboeru.app"

    const val PLAY_STORE_URL: String =
        "https://play.google.com/store/apps/details?id=com.acs.oboeruapp"

    // TODO(release): Replace id0000000000 with the numeric App Store Connect app ID before iOS submission.
    const val APP_STORE_REVIEW_URL: String =
        "https://apps.apple.com/app/id0000000000?action=write-review"

    fun storeUrlForPlatform(platformName: String = getPlatform().name): String {
        return if (platformName.trim().startsWith("Android", ignoreCase = true)) {
            PLAY_STORE_URL
        } else {
            APP_STORE_REVIEW_URL
        }
    }

    fun buildFeedbackMailtoUri(
        platformName: String = getPlatform().name,
        appVersion: String = APP_VERSION,
    ): String {
        val safeVersion = appVersion.trim().ifEmpty { APP_VERSION }
        val safePlatform = platformName.trim().ifEmpty { "Unknown" }
        val subject = "Oboeru v$safeVersion Feedback"
        val body = "\n\n---\nApp: Oboeru v$safeVersion\nPlatform: $safePlatform"
        return "mailto:$SUPPORT_EMAIL?subject=${encodeQueryValue(subject)}&body=${encodeQueryValue(body)}"
    }

    internal fun encodeQueryValue(value: String): String {
        val bytes = value.encodeToByteArray()
        val sb = StringBuilder(bytes.size * 2)
        for (byte in bytes) {
            val unsigned = byte.toInt() and 0xFF
            val isUnreserved = (unsigned in 'A'.code..'Z'.code) ||
                (unsigned in 'a'.code..'z'.code) ||
                (unsigned in '0'.code..'9'.code) ||
                unsigned == '-'.code ||
                unsigned == '_'.code ||
                unsigned == '.'.code ||
                unsigned == '~'.code
            if (isUnreserved) {
                sb.append(unsigned.toChar())
            } else {
                sb.append('%')
                sb.append(HEX_DIGITS[unsigned ushr 4])
                sb.append(HEX_DIGITS[unsigned and 0x0F])
            }
        }
        return sb.toString()
    }

    private const val HEX_DIGITS = "0123456789ABCDEF"
}

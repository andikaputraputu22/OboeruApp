package com.acs.oboeruapp.features.onboarding.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.config.AppLinks
import com.acs.oboeruapp.core.designsystem.components.LanguageBottomSheet
import com.acs.oboeruapp.core.designsystem.components.LanguagePillButton
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.auth.AuthViewModel
import com.acs.oboeruapp.features.onboarding.ui.components.AppleSignInButton
import com.acs.oboeruapp.features.onboarding.ui.components.GoogleSignInButton
import com.acs.oboeruapp.features.onboarding.ui.components.OrDivider
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LandingScreen(
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = koinViewModel(),
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    currentLanguage: AppLanguage = AppLanguage.DEFAULT,
    showAppleSignIn: Boolean = false,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onAppleSignInClick: () -> Unit = {},
    onLoginSuccess: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showLanguageSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isAuthenticated) {
        if (uiState.isAuthenticated) {
            onLoginSuccess()
        }
    }

    LandingScreenContent(
        modifier = modifier,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        currentLanguage = currentLanguage,
        showAppleSignIn = showAppleSignIn,
        isSigningIn = uiState.isSigningIn,
        errorMessage = uiState.errorMessage,
        onLanguageClick = { showLanguageSheet = true },
        onAppleSignInClick = onAppleSignInClick,
        onGoogleSignInClick = viewModel::signInWithGoogle,
    )

    if (showLanguageSheet) {
        LanguageBottomSheet(
            selectedLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showLanguageSheet = false },
        )
    }
}

@Composable
private fun LandingScreenContent(
    modifier: Modifier = Modifier,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    currentLanguage: AppLanguage = AppLanguage.DEFAULT,
    showAppleSignIn: Boolean = false,
    isSigningIn: Boolean = false,
    errorMessage: String? = null,
    onLanguageClick: () -> Unit = {},
    onAppleSignInClick: () -> Unit = {},
    onGoogleSignInClick: () -> Unit = {},
) {
    val effectiveTopPadding = if (topBarPadding > 0.dp) {
        topBarPadding
    } else {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    }

    val effectiveBottomPadding = if (bottomBarPadding > 0.dp) {
        bottomBarPadding
    } else {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = effectiveTopPadding,
                bottom = effectiveBottomPadding + 20.dp,
                start = 24.dp,
                end = 24.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top-right Language Selector Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            LanguagePillButton(
                language = currentLanguage,
                onClick = onLanguageClick,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }

        // Upper / Center Area: Prominent Kanji Logo ("覚") + Brand Title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "覚",
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    lineHeight = 76.sp,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Oboeru",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = 0.5.sp,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = tr(
                        "Your Japanese Learning Journey.",
                        "Perjalanan Belajar Bahasa Jepangmu.",
                    ),
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Bottom Area: Login Action Buttons (Apple, OR, Google) + Terms/Privacy Disclaimer
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!errorMessage.isNullOrBlank()) {
                val localizedError = if (errorMessage == "Failed to sign in with Google.") {
                    tr("Failed to sign in with Google.", "Gagal masuk dengan Google.")
                } else {
                    errorMessage
                }
                Text(
                    text = localizedError,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                )
            }

            if (showAppleSignIn) {
                // 1. Apple Sign In Button (enabled once Sign in with Apple entitlement is active)
                AppleSignInButton(
                    onClick = onAppleSignInClick,
                    enabled = !isSigningIn,
                )

                Spacer(modifier = Modifier.height(10.dp))

                // OR Divider
                OrDivider()

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Google Sign In Button
            GoogleSignInButton(
                onClick = onGoogleSignInClick,
                enabled = !isSigningIn,
                isLoading = isSigningIn,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Clickable Terms & Privacy Note
            val uriHandler = LocalUriHandler.current
            val linkColor = MaterialTheme.colorScheme.onBackground
            val linkStyles = TextLinkStyles(
                style = SpanStyle(
                    color = linkColor,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                ),
            )
            val safeLinkListener = remember(uriHandler) {
                LinkInteractionListener { link ->
                    val url = (link as? LinkAnnotation.Url)?.url ?: return@LinkInteractionListener
                    runCatching { uriHandler.openUri(url) }
                }
            }

            val termsPrefix = tr("By continuing, you agree to the ", "Dengan melanjutkan, kamu menyetujui ")
            val termsLabel = tr("Terms of Use", "Ketentuan Penggunaan")
            val termsMiddle = tr(" and acknowledge the ", " dan memahami ")
            val privacyLabel = tr("Privacy Policy", "Kebijakan Privasi")
            val termsSuffix = tr(" provided by Oboeru.", " dari Oboeru.")
            val termsText = buildAnnotatedString {
                append(termsPrefix)
                withLink(
                    LinkAnnotation.Url(
                        url = AppLinks.TERMS_OF_USE_URL,
                        styles = linkStyles,
                        linkInteractionListener = safeLinkListener,
                    ),
                ) {
                    append(termsLabel)
                }
                append(termsMiddle)
                withLink(
                    LinkAnnotation.Url(
                        url = AppLinks.PRIVACY_POLICY_URL,
                        styles = linkStyles,
                        linkInteractionListener = safeLinkListener,
                    ),
                ) {
                    append(privacyLabel)
                }
                append(termsSuffix)
            }

            Text(
                text = termsText,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Preview
@Composable
private fun LandingScreenPreview() {
    OboeruTheme {
        LandingScreenContent()
    }
}

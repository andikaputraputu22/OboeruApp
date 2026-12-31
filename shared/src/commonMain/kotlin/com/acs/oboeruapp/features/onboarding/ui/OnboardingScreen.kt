package com.acs.oboeruapp.features.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.LanguageBottomSheet
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.onboarding.ui.components.JourneyIllustration
import com.acs.oboeruapp.features.onboarding.ui.components.LearningSpaceIllustration
import com.acs.oboeruapp.features.onboarding.ui.components.OnboardingTopBar
import com.acs.oboeruapp.features.onboarding.ui.components.ProgressIllustration
import kotlinx.coroutines.launch
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import org.jetbrains.compose.resources.vectorResource

@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    currentLanguage: AppLanguage = AppLanguage.DEFAULT,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onFinishOnboarding: () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    val pageCount = 3
    val pagerState = rememberPagerState(initialPage = 0) { pageCount }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var hasFinished by remember { mutableStateOf(false) }
    val finishOnboardingOnce = {
        if (!hasFinished) {
            hasFinished = true
            onFinishOnboarding()
        }
    }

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
                top = effectiveTopPadding + 8.dp,
                bottom = effectiveBottomPadding + 20.dp,
            ),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Top Bar: Skip + Dots indicator + Language pill selector
        OnboardingTopBar(
            currentPage = pagerState.currentPage,
            pageCount = pageCount,
            currentLanguage = currentLanguage,
            onLanguageClick = { showLanguageSheet = true },
            onSkipClick = finishOnboardingOnce,
        )

        // 2. Horizontal Pager for 3 Onboarding Slides
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            val isActive = pagerState.currentPage == page || pagerState.targetPage == page
            val isOffscreen = pagerState.currentPage != page &&
                pagerState.settledPage != page &&
                pagerState.targetPage != page
            OnboardingPageItem(
                pageIndex = page,
                isActive = isActive,
                isOffscreen = isOffscreen,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            )
        }

        // 3. Bottom Action Pill Button ("Continue" / "Get Started")
        val colors = OboeruTheme.colors
        val isLastPage = pagerState.currentPage == pageCount - 1

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(colors.ctaBackground)
                    .clickable {
                        if (isLastPage) {
                            finishOnboardingOnce()
                        } else {
                            val nextPage = (pagerState.currentPage + 1).coerceAtMost(pageCount - 1)
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(nextPage)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isLastPage,
                    transitionSpec = {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                    },
                    label = "onboarding_cta_label",
                ) { lastPage ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (lastPage) {
                                tr("Get Started", "Mulai Sekarang")
                            } else {
                                tr("Continue", "Lanjut")
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ctaContent,
                        )
                        if (!lastPage) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_arrow_right),
                                contentDescription = null,
                                tint = colors.ctaContent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        LanguageBottomSheet(
            selectedLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showLanguageSheet = false },
        )
    }
}

@Composable
private fun OnboardingPageItem(
    pageIndex: Int,
    isActive: Boolean,
    isOffscreen: Boolean,
    modifier: Modifier = Modifier,
) {
    val (title, subtitle) = when (pageIndex) {
        0 -> tr(
            en = "Your Japanese Journey\nStarts Here",
            id = "Perjalanan Bahasa Jepangmu\nDimulai di Sini",
        ) to tr(
            en = "Make learning Japanese\npart of your everyday life.",
            id = "Jadikan belajar bahasa Jepang\nbagian dari keseharianmu.",
        )
        1 -> tr(
            en = "Build Your Own\nLearning Space",
            id = "Atur Ruang Belajarmu\nSendiri",
        ) to tr(
            en = "Choose what you want to learn,\nand organize your materials.",
            id = "Pilih materi yang ingin dipelajari,\ndan susun sesuai targetmu.",
        )
        else -> tr(
            en = "Make Every Learning\nSession Count",
            id = "Buat Setiap Sesi Belajar\nLebih Bermakna",
        ) to tr(
            en = "Track your progress and\nbuild consistent habits.",
            id = "Pantau perkembanganmu dan\nbangun kebiasaan belajar yang konsisten.",
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Illustration Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            when (pageIndex) {
                0 -> JourneyIllustration(isActive = isActive, isOffscreen = isOffscreen)
                1 -> LearningSpaceIllustration(isActive = isActive, isOffscreen = isOffscreen)
                else -> ProgressIllustration(isActive = isActive, isOffscreen = isOffscreen)
            }
        }

        // Text Content Section (Centered)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                lineHeight = 38.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = subtitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview
@Composable
private fun OnboardingScreenPreview() {
    OboeruTheme {
        OnboardingScreen()
    }
}

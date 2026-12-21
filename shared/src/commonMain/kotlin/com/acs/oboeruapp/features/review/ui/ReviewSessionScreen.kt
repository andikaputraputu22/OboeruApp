package com.acs.oboeruapp.features.review.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.audio.JapaneseSpeechPlayer
import com.acs.oboeruapp.core.designsystem.components.FuriganaTogglePill
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.jlpt.grammar.flashcard.ui.components.GrammarFlipCard
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.ui.components.KanjiFlipCard
import com.acs.oboeruapp.features.jlpt.vocab.flashcard.ui.components.VocabFlipCard
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.flashcard.SrsIntervalHints
import com.acs.oboeruapp.features.kana.flashcard.ui.components.FlashcardSessionComplete
import com.acs.oboeruapp.features.kana.flashcard.ui.components.KanaFlipCard
import com.acs.oboeruapp.features.kana.flashcard.ui.components.SrsRatingBar
import com.acs.oboeruapp.features.review.ReviewViewModel
import com.acs.oboeruapp.features.review.domain.model.ReviewCard
import com.acs.oboeruapp.features.review.ui.components.SrsInfoBottomSheet
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_back
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_question
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ReviewSessionScreen(
    blockId: String? = null,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: ReviewViewModel = koinViewModel(
        key = "review_session_${blockId ?: "standalone"}",
        parameters = { parametersOf(blockId) },
    ),
    speechPlayer: JapaneseSpeechPlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSrsInfoSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.cardTransitionKey) {
        speechPlayer.stop()
    }

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    ReviewSessionScreenContent(
        uiState = uiState,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onInfoClick = { showSrsInfoSheet = true },
        onToggleFurigana = viewModel::onToggleFurigana,
        onFlipCard = viewModel::onFlipCard,
        onRateCard = viewModel::onRateCard,
        onRefreshDueItems = viewModel::onRefreshDueItems,
        onPlayAudio = { text -> speechPlayer.speak(text) },
    )

    if (showSrsInfoSheet) {
        SrsInfoBottomSheet(
            onDismiss = { showSrsInfoSheet = false },
        )
    }
}

@Composable
private fun ReviewSessionScreenContent(
    uiState: ReviewUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onInfoClick: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onFlipCard: () -> Unit = {},
    onRateCard: (SrsRating) -> Unit = {},
    onRefreshDueItems: () -> Unit = {},
    onPlayAudio: (String) -> Unit = {},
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

    val colors = OboeruTheme.colors
    val reviewAccent = colors.orange
    val emerald = colors.emerald
    val barAccent = if (uiState.isAllCaughtUp || uiState.isSessionComplete) emerald else reviewAccent

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        label = "review_session_progress",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = effectiveTopPadding + 8.dp,
                bottom = effectiveBottomPadding + 16.dp,
            ),
    ) {
        ReviewTopBar(
            title = tr("Today's Review", "Ulasan Hari Ini"),
            onBackClick = onBackClick,
            onInfoClick = onInfoClick,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        if (!uiState.isLoading && !uiState.isAllCaughtUp) {
            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val language = LocalAppLanguage.current
                    val queueLabel = uiState.currentCard?.let {
                        val moduleLabel = it.localizedModuleLabel(language)
                        tr("SRS QUEUE · $moduleLabel", "ANTREAN SRS · $moduleLabel")
                    } ?: tr("SRS QUEUE", "ANTREAN SRS")

                    Text(
                        text = queueLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${uiState.completedCards} / ${uiState.totalDueCards}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = barAccent,
                    )
                }

                Spacer(Modifier.height(7.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(colors.progressTrack),
                ) {
                    if (animatedProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(barAccent),
                        )
                    }
                }
            }
        }

        if (!uiState.isLoading && !uiState.isSessionComplete && uiState.currentCard?.supportsFurigana == true) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FuriganaTogglePill(
                    enabled = uiState.showFurigana,
                    onToggle = onToggleFurigana,
                )
            }
            Spacer(Modifier.height(10.dp))
        } else {
            Spacer(Modifier.height(16.dp))
        }

        when {
            uiState.isLoading -> {
                Spacer(Modifier.weight(1f))
            }

            uiState.isAllCaughtUp -> {
                ReviewAllCaughtUpView(
                    onBackClick = onBackClick,
                    onCheckAgainClick = onRefreshDueItems,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                )
            }

            uiState.isSessionComplete -> {
                val unit = if (uiState.completedCards == 1) "item" else "items"
                FlashcardSessionComplete(
                    title = tr("Review Complete!", "Ulasan Selesai!"),
                    subtitle = tr(
                        "You cleared ${uiState.completedCards} due SRS $unit",
                        "Kamu menyelesaikan ${uiState.completedCards} item SRS yang jatuh tempo",
                    ),
                    goodCount = uiState.goodCount,
                    easyCount = uiState.easyCount,
                    againCount = uiState.againCount,
                    accuracyPercent = uiState.accuracyPercent,
                    onPrimaryClick = null,
                    onDoneClick = onBackClick,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                )
            }

            uiState.currentCard != null -> {
                val activeCard = uiState.currentCard
                val activeCardAccent = cardAccentColor(activeCard)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = uiState.cardTransitionKey,
                        transitionSpec = {
                            (slideInHorizontally(animationSpec = tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(animationSpec = tween(220)) { -it / 4 } + fadeOut(tween(180)))
                        },
                        label = "review_card_transition",
                    ) { transitionKey ->
                        val displayedCard = remember(transitionKey) { activeCard }
                        val displayedAccent = cardAccentColor(displayedCard)
                        var displayedFlipped by remember(transitionKey) { mutableStateOf(false) }
                        if (transitionKey == uiState.cardTransitionKey) {
                            displayedFlipped = uiState.isFlipped
                        }

                        val cardModifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 580.dp)
                            .fillMaxHeight()
                        val handleFlip: () -> Unit = {
                            if (transitionKey == uiState.cardTransitionKey) {
                                onFlipCard()
                            }
                        }

                        when (displayedCard) {
                            is ReviewCard.Kana -> {
                                KanaFlipCard(
                                    itemWithProgress = displayedCard.data,
                                    isFlipped = displayedFlipped,
                                    accentColor = displayedAccent,
                                    onFlip = handleFlip,
                                    onPlayCharacter = { onPlayAudio(displayedCard.data.item.character) },
                                    onPlayExample = { word -> onPlayAudio(word) },
                                    modifier = cardModifier,
                                )
                            }

                            is ReviewCard.Vocab -> {
                                VocabFlipCard(
                                    itemWithProgress = displayedCard.data,
                                    unitNumber = null,
                                    showFurigana = uiState.showFurigana,
                                    isFlipped = displayedFlipped,
                                    accentColor = displayedAccent,
                                    onFlip = handleFlip,
                                    onPlayWord = {
                                        val spoken = displayedCard.data.item.reading
                                            .ifBlank { displayedCard.data.item.word }
                                        onPlayAudio(spoken)
                                    },
                                    onPlayExample = onPlayAudio,
                                    modifier = cardModifier,
                                )
                            }

                            is ReviewCard.Kanji -> {
                                KanjiFlipCard(
                                    itemWithProgress = displayedCard.data,
                                    unitNumber = null,
                                    showFurigana = uiState.showFurigana,
                                    isFlipped = displayedFlipped,
                                    accentColor = displayedAccent,
                                    onFlip = handleFlip,
                                    onPlayExample = onPlayAudio,
                                    modifier = cardModifier,
                                )
                            }

                            is ReviewCard.Grammar -> {
                                GrammarFlipCard(
                                    itemWithProgress = displayedCard.data,
                                    unitNumber = null,
                                    showFurigana = uiState.showFurigana,
                                    isFlipped = displayedFlipped,
                                    accentColor = displayedAccent,
                                    onFlip = handleFlip,
                                    onPlayExample = onPlayAudio,
                                    modifier = cardModifier,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                SrsRatingBar(
                    isFlipped = uiState.isFlipped,
                    isSubmitting = uiState.isSubmittingRating,
                    intervalHints = uiState.intervalHints,
                    goodAccentColor = activeCardAccent,
                    onRevealClick = onFlipCard,
                    onRateClick = onRateCard,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun cardAccentColor(card: ReviewCard): Color {
    val colors = OboeruTheme.colors
    return when (card) {
        is ReviewCard.Kana -> if (card.data.item.script == KanaScript.HIRAGANA) colors.sky else colors.violet
        is ReviewCard.Vocab -> colors.sky
        is ReviewCard.Kanji -> colors.violet
        is ReviewCard.Grammar -> colors.emerald
    }
}

@Composable
private fun ReviewTopBar(
    title: String,
    onBackClick: () -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, CircleShape)
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_back),
                contentDescription = tr("Back", "Kembali"),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            ),
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, CircleShape)
                .clickable(onClick = onInfoClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_question),
                contentDescription = tr("How SRS works", "Cara kerja SRS"),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ReviewAllCaughtUpView(
    onBackClick: () -> Unit,
    onCheckAgainClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val emerald = colors.emerald

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                emerald.copy(alpha = 0.22f),
                                emerald.copy(alpha = 0.04f),
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(emerald.copy(alpha = 0.16f))
                        .border(1.dp, emerald.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_check),
                        contentDescription = null,
                        tint = emerald,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = tr("All Caught Up!", "Semua Selesai!"),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                lineHeight = 32.sp,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = tr(
                    "No reviews are due right now.\nPractice Kana or JLPT N5 Flashcards & Quizzes to build your queue.",
                    "Belum ada ulasan yang jatuh tempo saat ini.\nLatihan Kartu Belajar atau Kuis Kana & JLPT N5 untuk mengisi antreanmu.",
                ),
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(CircleShape)
                .background(colors.ctaBackground)
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tr("Back to Home", "Kembali ke Beranda"),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.ctaContent,
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, CircleShape)
                .clickable(onClick = onCheckAgainClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tr("Check Again", "Periksa Lagi"),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview
@Composable
private fun ReviewSessionActivePreview() {
    val sampleCard = ReviewCard.Kana(
        KanaItemWithProgress(
            item = KanaItem(
                id = "katakana_shi",
                script = KanaScript.KATAKANA,
                category = KanaCategory.BASIC,
                groupKey = "sa",
                character = "シ",
                romaji = "shi",
                exampleWord = "シャツ (shatsu)",
                exampleMeaning = "Shirt",
                rowIndex = 2,
                colIndex = 1,
                sortOrder = 11,
            ),
            status = ProgressStatus.LEARNING,
            correctCount = 1,
            wrongCount = 2,
        )
    )

    OboeruTheme {
        ReviewSessionScreenContent(
            uiState = ReviewUiState(
                isLoading = false,
                currentCard = sampleCard,
                isFlipped = false,
                intervalHints = SrsIntervalHints("10m", "1d", "7d"),
                completedCards = 2,
                totalDueCards = 6,
            ),
        )
    }
}

@Preview
@Composable
private fun ReviewSessionAllCaughtUpPreview() {
    OboeruTheme {
        ReviewSessionScreenContent(
            uiState = ReviewUiState(
                isLoading = false,
                isAllCaughtUp = true,
            ),
        )
    }
}

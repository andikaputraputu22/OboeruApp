package com.acs.oboeruapp.features.jlpt.kanji.flashcard.ui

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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.domain.srs.SrsRating
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.KanjiFlashcardFilter
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.KanjiFlashcardFilterCounts
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.KanjiFlashcardViewModel
import com.acs.oboeruapp.features.jlpt.kanji.flashcard.ui.components.KanjiFlipCard
import com.acs.oboeruapp.features.jlpt.ui.components.JlptSessionProgressHeader
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import com.acs.oboeruapp.features.kana.flashcard.SrsIntervalHints
import com.acs.oboeruapp.features.kana.flashcard.ui.components.FlashcardSessionComplete
import com.acs.oboeruapp.features.kana.flashcard.ui.components.SrsRatingBar
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun KanjiFlashcardScreen(
    unitId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: KanjiFlashcardViewModel = koinViewModel(
        key = "kanji_flashcard_$unitId",
        parameters = { parametersOf(unitId) },
    ),
    speechPlayer: JapaneseSpeechPlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.cardTransitionKey) {
        speechPlayer.stop()
    }

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    KanjiFlashcardScreenContent(
        uiState = uiState,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onToggleFurigana = viewModel::onToggleFurigana,
        onFilterSelected = viewModel::onFilterSelected,
        onFlipCard = viewModel::onFlipCard,
        onRateCard = viewModel::onRateCard,
        onRestartSession = viewModel::onRestartSession,
        onPlayAudio = { text -> speechPlayer.speak(text) },
    )
}

@Composable
private fun KanjiFlashcardScreenContent(
    uiState: KanjiFlashcardUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onFilterSelected: (KanjiFlashcardFilter) -> Unit = {},
    onFlipCard: () -> Unit = {},
    onRateCard: (SrsRating) -> Unit = {},
    onRestartSession: () -> Unit = {},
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
    val accentColor = colors.violet
    val progressAccent = if (uiState.isSessionComplete) colors.emerald else accentColor
    val topBarTitle = uiState.unit?.let { "Unit ${it.unitNumber}" } ?: "Kanji Flashcards"
    val unitHeaderLabel = uiState.unit?.let {
        "${it.level.displayLabel} · ${it.title.uppercase()}"
    } ?: "KANJI FLASHCARDS"

    val counterText = when {
        uiState.isLoading -> null
        uiState.totalCards > 0 -> "${uiState.completedCards} / ${uiState.totalCards}"
        else -> "0 / 0"
    }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        label = "kanji_flashcard_progress",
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
        JlptTopBar(
            title = topBarTitle,
            showFurigana = uiState.showFurigana,
            onBackClick = onBackClick,
            onToggleFurigana = onToggleFurigana,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(12.dp))

        JlptSessionProgressHeader(
            modeLabel = unitHeaderLabel,
            counterText = counterText,
            badgeAccent = progressAccent,
            animatedProgress = animatedProgress,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        if (!uiState.isSessionComplete) {
            Spacer(Modifier.height(14.dp))

            KanjiFlashcardFilterRow(
                selectedFilter = uiState.selectedFilter,
                counts = uiState.filterCounts,
                accentColor = accentColor,
                onSelectFilter = onFilterSelected,
            )
        }

        Spacer(Modifier.height(12.dp))

        when {
            uiState.isLoading -> {
                Spacer(Modifier.weight(1f))
            }

            uiState.isSessionComplete -> {
                val reviewed = uiState.completedCards
                val unitTitle = uiState.unit?.title ?: "unit"
                FlashcardSessionComplete(
                    title = "Session Complete!",
                    subtitle = "You reviewed $reviewed $unitTitle Kanji",
                    goodCount = uiState.goodCount,
                    easyCount = uiState.easyCount,
                    againCount = uiState.againCount,
                    accuracyPercent = uiState.accuracyPercent,
                    primaryButtonText = "Practice Again",
                    doneButtonText = "Back to Unit",
                    onPrimaryClick = onRestartSession,
                    onDoneClick = onBackClick,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                )
            }

            uiState.isEmptyFilter -> {
                KanjiFlashcardEmptyState(
                    filter = uiState.selectedFilter,
                    hasAnyKanji = uiState.filterCounts.allCount > 0,
                    onStudyAllClick = { onFilterSelected(KanjiFlashcardFilter.ALL) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                )
            }

            uiState.currentCard != null -> {
                val activeCard = uiState.currentCard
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
                        label = "kanji_flashcard_card_transition",
                    ) { transitionKey ->
                        val displayedCard = remember(transitionKey) { activeCard }
                        var displayedFlipped by remember(transitionKey) { mutableStateOf(false) }
                        if (transitionKey == uiState.cardTransitionKey) {
                            displayedFlipped = uiState.isFlipped
                        }
                        KanjiFlipCard(
                            itemWithProgress = displayedCard,
                            unitNumber = uiState.unit?.unitNumber,
                            showFurigana = uiState.showFurigana,
                            isFlipped = displayedFlipped,
                            accentColor = accentColor,
                            onFlip = {
                                if (transitionKey == uiState.cardTransitionKey) {
                                    onFlipCard()
                                }
                            },
                            onPlayExample = onPlayAudio,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 580.dp)
                                .fillMaxHeight(),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                SrsRatingBar(
                    isFlipped = uiState.isFlipped,
                    isSubmitting = uiState.isSubmittingRating,
                    intervalHints = uiState.intervalHints,
                    goodAccentColor = accentColor,
                    onRevealClick = onFlipCard,
                    onRateClick = onRateCard,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun KanjiFlashcardFilterRow(
    selectedFilter: KanjiFlashcardFilter,
    counts: KanjiFlashcardFilterCounts,
    accentColor: Color,
    onSelectFilter: (KanjiFlashcardFilter) -> Unit,
) {
    val colors = OboeruTheme.colors
    val chips = listOf(
        KanjiFlashcardFilter.ALL to "All · ${counts.allCount}",
        KanjiFlashcardFilter.UNMASTERED to "To Learn · ${counts.unmasteredCount}",
        KanjiFlashcardFilter.DUE to "Due · ${counts.dueCount}",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { (filter, label) ->
            val isSelected = filter == selectedFilter
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) accentColor.copy(alpha = 0.16f) else colors.subtleFill
                    )
                    .border(
                        width = 1.dp,
                        color = if (isSelected) accentColor.copy(alpha = 0.45f) else colors.cardBorderSubtle,
                        shape = CircleShape,
                    )
                    .clickable { onSelectFilter(filter) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun KanjiFlashcardEmptyState(
    filter: KanjiFlashcardFilter,
    hasAnyKanji: Boolean,
    onStudyAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val (title, subtitle) = when (filter) {
        KanjiFlashcardFilter.DUE -> {
            "All caught up!" to "No Kanji cards are due for review in this unit right now."
        }

        KanjiFlashcardFilter.UNMASTERED -> {
            "Unit mastered!" to "Every Kanji in this unit is already marked as mastered."
        }

        KanjiFlashcardFilter.ALL -> {
            "No Kanji found" to "This unit does not have any Kanji cards yet."
        }
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (filter != KanjiFlashcardFilter.ALL && hasAnyKanji) {
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(colors.ctaBackground)
                        .clickable(onClick = onStudyAllClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Study All Kanji",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ctaContent,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun KanjiFlashcardPreview() {
    val sampleUnit = CurriculumUnit(
        id = "n5_kanji_u02",
        level = JlptLevel.N5,
        moduleType = JlptModuleType.KANJI,
        unitNumber = 2,
        title = "Time & Calendar",
        subtitle = "Days of the week, years & clock time",
        itemCount = 10,
        isFree = false,
        sortOrder = 1,
    )
    val sampleCard = KanjiItemWithProgress(
        item = KanjiItem(
            id = "n5_kanji_011",
            level = JlptLevel.N5,
            unitId = "n5_kanji_u02",
            character = "日",
            meaning = "Day / Sun",
            onyomi = listOf("ニチ", "ジツ"),
            kunyomi = listOf("ひ", "か"),
            strokeCount = 4,
            radicalHint = "Pictograph of the sun",
            examples = listOf(
                KanjiExample("毎日", "まいにち", "mainichi", "Every day"),
                KanjiExample("日曜日", "にちようび", "nichiyoubi", "Sunday"),
            ),
            sortOrder = 0,
        ),
        status = ProgressStatus.LEARNING,
    )

    OboeruTheme {
        KanjiFlashcardScreenContent(
            uiState = KanjiFlashcardUiState(
                isLoading = false,
                unit = sampleUnit,
                showFurigana = true,
                filterCounts = KanjiFlashcardFilterCounts(10, 7, 2),
                currentCard = sampleCard,
                isFlipped = false,
                intervalHints = SrsIntervalHints("10m", "1d", "7d"),
                completedCards = 3,
                totalCards = 10,
            ),
        )
    }
}

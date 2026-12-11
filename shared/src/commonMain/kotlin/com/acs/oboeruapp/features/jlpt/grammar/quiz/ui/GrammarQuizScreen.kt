package com.acs.oboeruapp.features.jlpt.grammar.quiz.ui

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.audio.JapaneseSpeechPlayer
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.components.shouldDisplayFurigana
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarQuizPrompt
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizGenerator
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizOption
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizQuestion
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizViewModel
import com.acs.oboeruapp.features.jlpt.grammar.quiz.ui.components.GrammarQuizOptionList
import com.acs.oboeruapp.features.jlpt.grammar.quiz.ui.components.GrammarQuizSummaryView
import com.acs.oboeruapp.features.jlpt.ui.components.JlptSessionProgressHeader
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GrammarQuizScreen(
    unitId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: GrammarQuizViewModel = koinViewModel(
        key = "grammar_quiz_$unitId",
        parameters = { parametersOf(unitId) },
    ),
    speechPlayer: JapaneseSpeechPlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.questionTransitionKey, uiState.isSessionComplete) {
        speechPlayer.stop()
    }

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    GrammarQuizScreenContent(
        uiState = uiState,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onToggleFurigana = viewModel::onToggleFurigana,
        onModeSelected = viewModel::onModeSelected,
        onOptionSelected = viewModel::onOptionSelected,
        onNextQuestion = viewModel::onNextQuestion,
        onPracticeMissed = viewModel::onPracticeMissed,
        onRestartSession = viewModel::onRestartSession,
        onPlayAudio = { sentence -> speechPlayer.speak(sentence) },
    )
}

@Composable
private fun GrammarQuizScreenContent(
    uiState: GrammarQuizUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onModeSelected: (GrammarQuizMode) -> Unit = {},
    onOptionSelected: (GrammarQuizOption) -> Unit = {},
    onNextQuestion: () -> Unit = {},
    onPracticeMissed: () -> Unit = {},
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
    val accentColor = colors.emerald
    val topBarTitle = uiState.unit?.let { "Unit ${it.unitNumber} Quiz" } ?: "Grammar Quiz"
    val modeLabel = when {
        uiState.isMissedReviewMode -> "MISSED REVIEW"
        uiState.unit != null -> "${uiState.unit.level.displayLabel} · ${uiState.unit.title.uppercase()}"
        else -> "GRAMMAR QUIZ"
    }
    val counterText = when {
        uiState.isLoading -> null
        uiState.totalCount > 0 -> "${uiState.completedCount} / ${uiState.totalCount}"
        else -> null
    }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        label = "grammar_quiz_progress",
    )

    if (uiState.isSessionComplete) {
        val completionTitle = if (uiState.isMissedReviewMode) {
            "Review Complete!"
        } else {
            "Quiz Complete!"
        }
        val unitName = uiState.unit?.title ?: "Grammar"
        val completionSubtitle = "You answered ${uiState.correctCount} of ${uiState.completedCount} $unitName questions correctly"

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    top = effectiveTopPadding + 8.dp,
                    end = 16.dp,
                    bottom = effectiveBottomPadding + 20.dp,
                ),
        ) {
            JlptTopBar(
                title = topBarTitle,
                showFurigana = uiState.showFurigana,
                onBackClick = onBackClick,
                onToggleFurigana = onToggleFurigana,
            )

            Spacer(Modifier.height(12.dp))

            JlptSessionProgressHeader(
                modeLabel = modeLabel,
                counterText = counterText,
                badgeAccent = accentColor,
                animatedProgress = animatedProgress,
            )

            Spacer(Modifier.height(14.dp))

            GrammarQuizSummaryView(
                title = completionTitle,
                subtitle = completionSubtitle,
                correctCount = uiState.correctCount,
                wrongCount = uiState.wrongCount,
                accuracyPercent = uiState.accuracyPercent,
                accentColor = accentColor,
                missedItems = uiState.missedItems,
                onPlayAudio = onPlayAudio,
                onPracticeMissedClick = onPracticeMissed,
                onRestartClick = onRestartSession,
                onDoneClick = onBackClick,
            )
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isCompactHeight = maxHeight < 820.dp
        val containerModifier = if (isCompactHeight) {
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = effectiveTopPadding + 8.dp,
                    bottom = effectiveBottomPadding + 16.dp,
                )
        } else {
            Modifier
                .fillMaxSize()
                .padding(
                    top = effectiveTopPadding + 8.dp,
                    bottom = effectiveBottomPadding + 16.dp,
                )
        }

        Column(modifier = containerModifier) {
            JlptTopBar(
                title = topBarTitle,
                showFurigana = uiState.showFurigana,
                onBackClick = onBackClick,
                onToggleFurigana = onToggleFurigana,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(12.dp))

            JlptSessionProgressHeader(
                modeLabel = modeLabel,
                counterText = counterText,
                badgeAccent = accentColor,
                animatedProgress = animatedProgress,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(12.dp))

            val modeOptions = remember {
                GrammarQuizMode.entries.map { it to it.label }
            }
            OboeruSegmentedSwitcher(
                options = modeOptions,
                selectedOption = uiState.mode,
                onOptionSelected = onModeSelected,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(12.dp))

            when {
                uiState.isLoading -> {
                    if (!isCompactHeight) {
                        Spacer(Modifier.weight(1f))
                    }
                }

                uiState.isEmptyUnit -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(24.dp))
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No grammar questions available in this unit yet.",
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                uiState.currentQuestion != null -> {
                    val activeQuestion = uiState.currentQuestion
                    val questionHostModifier = if (isCompactHeight) {
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    } else {
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    }

                    AnimatedContent(
                        targetState = uiState.questionTransitionKey,
                        transitionSpec = {
                            (slideInHorizontally(animationSpec = tween(240)) { it / 4 } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(animationSpec = tween(200)) { -it / 4 } + fadeOut(tween(160)))
                        },
                        label = "grammar_quiz_question_transition",
                        modifier = questionHostModifier,
                    ) { transitionKey ->
                        val displayedQuestion = remember(transitionKey) { activeQuestion }
                        var displayedSelectedId by remember(transitionKey) { mutableStateOf<String?>(null) }
                        if (transitionKey == uiState.questionTransitionKey) {
                            displayedSelectedId = uiState.selectedOptionId
                        }

                        Column(
                            modifier = if (isCompactHeight) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            GrammarQuizPromptCard(
                                question = displayedQuestion,
                                selectedOptionId = displayedSelectedId,
                                showFurigana = uiState.showFurigana,
                                accentColor = accentColor,
                                onPlayAudio = onPlayAudio,
                                modifier = if (isCompactHeight) {
                                    Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 248.dp)
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                },
                            )

                            Spacer(Modifier.height(12.dp))

                            GrammarQuizOptionList(
                                options = displayedQuestion.options,
                                selectedOptionId = displayedSelectedId,
                                onOptionClick = { option ->
                                    if (transitionKey == uiState.questionTransitionKey) {
                                        onOptionSelected(option)
                                    }
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(52.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.hasAnsweredCurrent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(CircleShape)
                                    .background(colors.ctaBackground)
                                    .clickable(onClick = onNextQuestion),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (uiState.isLastQuestion) "View Summary" else "Continue",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ctaContent,
                                )
                            }
                        } else {
                            Text(
                                text = "Select the matching answer above",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarQuizPromptCard(
    question: GrammarQuizQuestion,
    selectedOptionId: String?,
    showFurigana: Boolean,
    accentColor: Color,
    onPlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = question.target.item
    val hasAnswered = selectedOptionId != null
    val isCorrect = selectedOptionId?.let { id ->
        question.options.firstOrNull { it.optionId == id }?.isCorrect
    }
    val emerald = colors.emerald
    val softRed = colors.softRed
    val cardShape = RoundedCornerShape(24.dp)

    val borderColor = when {
        !hasAnswered -> colors.cardBorder
        isCorrect == true -> emerald.copy(alpha = 0.45f)
        else -> softRed.copy(alpha = 0.45f)
    }

    val leftHeader = when (question.mode) {
        GrammarQuizMode.FILL_BLANK -> "Sentence Cloze"
        GrammarQuizMode.MEANING_TO_PATTERN -> "Grammar Meaning"
    }
    val rightHeader = when (question.mode) {
        GrammarQuizMode.FILL_BLANK -> "Fill the blank"
        GrammarQuizMode.MEANING_TO_PATTERN -> "Pick the pattern"
    }

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.elevatedCardTop, colors.elevatedCardBottom)
                )
            )
            .border(1.dp, borderColor, cardShape)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = leftHeader,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = rightHeader,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor.copy(alpha = 0.90f),
            )
        }

        // Center prompt
        val cloze = question.clozePrompt
        if (question.mode == GrammarQuizMode.FILL_BLANK && cloze != null) {
            val blankHighlightColor = if (hasAnswered) emerald else accentColor
            val blankDisplayToken = if (hasAnswered) cloze.correctAnswer else " ＿＿＿ "
            val jpAnnotated = remember(cloze.sentenceJp, blankDisplayToken, blankHighlightColor) {
                buildHighlightedBlankSentence(
                    template = cloze.sentenceJp,
                    replacement = blankDisplayToken,
                    highlightColor = blankHighlightColor,
                )
            }
            val romajiDisplay = remember(cloze.sentenceRomaji, cloze.correctAnswer, hasAnswered, blankHighlightColor) {
                if (hasAnswered) {
                    buildHighlightedBlankSentence(
                        template = cloze.sentenceRomaji,
                        replacement = GrammarQuizGenerator.answerRomajiFor(cloze),
                        highlightColor = blankHighlightColor,
                    )
                } else {
                    AnnotatedString(cloze.sentenceRomaji)
                }
            }
            val readingDisplay = if (hasAnswered) {
                GrammarQuizGenerator.filledSentenceReading(cloze)
            } else {
                cloze.sentenceReading
            }
            val showReading = shouldDisplayFurigana(
                word = cloze.sentenceJp,
                reading = cloze.sentenceReading,
                showFurigana = showFurigana,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showReading) {
                    Text(
                        text = readingDisplay,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = accentColor.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                }

                Text(
                    text = jpAnnotated,
                    fontSize = if (cloze.sentenceJp.length > 18) 19.sp else 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                if (cloze.sentenceRomaji.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = romajiDisplay,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.subtleFill)
                        .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = cloze.sentenceEn,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            // MEANING_TO_PATTERN mode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = item.title,
                    fontSize = if (item.title.length > 26) 19.sp else 22.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.28f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = item.shortMeaning,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Bottom post-answer feedback & note
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (hasAnswered) {
                val feedbackColor = if (isCorrect == true) emerald else softRed
                val correctAnswer = GrammarQuizGenerator.correctLabelFor(question)

                val primaryFeedback = when {
                    isCorrect == true ->
                        "✓ Correct! · ${item.pattern}"

                    question.mode == GrammarQuizMode.FILL_BLANK ->
                        "Correct: $correctAnswer · ${item.pattern}"

                    else ->
                        "Correct: $correctAnswer"
                }

                val audioSentence = if (question.mode == GrammarQuizMode.FILL_BLANK && cloze != null) {
                    GrammarQuizGenerator.filledSentenceJp(cloze)
                } else {
                    item.examples.firstOrNull()?.jp
                }

                val firstExample = item.examples.firstOrNull()

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = primaryFeedback,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = feedbackColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.40f else 0.55f))
                            .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.formation,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (question.mode == GrammarQuizMode.MEANING_TO_PATTERN && firstExample != null) {
                                Spacer(Modifier.height(3.dp))
                                if (shouldDisplayFurigana(firstExample.jp, firstExample.reading, showFurigana)) {
                                    Text(
                                        text = firstExample.reading,
                                        fontSize = 9.5.sp,
                                        lineHeight = 13.sp,
                                        color = accentColor.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = firstExample.jp,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (firstExample.romaji.isNotBlank()) {
                                    Text(
                                        text = firstExample.romaji,
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = firstExample.en,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Text(
                                    text = "${item.title} · ${item.shortMeaning}",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (!audioSentence.isNullOrBlank()) {
                            Spacer(Modifier.width(8.dp))
                            AudioIconButton(
                                onClick = { onPlayAudio(audioSentence) },
                                accentColor = accentColor,
                                size = 30.dp,
                                iconSize = 15.dp,
                                contentDescription = "Listen to complete sentence",
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildHighlightedBlankSentence(
    template: String,
    replacement: String,
    highlightColor: Color,
): AnnotatedString = buildAnnotatedString {
    val parts = template.split(GrammarQuizGenerator.BLANK_TOKEN)
    parts.forEachIndexed { index, part ->
        append(part)
        if (index < parts.lastIndex) {
            withStyle(
                SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.ExtraBold,
                )
            ) {
                append(replacement)
            }
        }
    }
}

@Preview
@Composable
private fun GrammarQuizScreenPreview() {
    val sampleUnit = CurriculumUnit(
        id = "n5_grammar_u05",
        level = JlptLevel.N5,
        moduleType = JlptModuleType.GRAMMAR,
        unitNumber = 5,
        title = "Te-Form Essentials",
        subtitle = "Requests, ongoing actions, permission & sequence",
        itemCount = 6,
        isFree = false,
        sortOrder = 4,
    )
    val samplePrompt = GrammarQuizPrompt(
        sentenceJp = "ちょっと待っ___ください。",
        sentenceReading = "ちょっとまっ___ください。",
        sentenceRomaji = "Chotto mat___ kudasai.",
        sentenceEn = "Please wait a moment.",
        correctAnswer = "て",
        distractors = listOf("た", "ない", "ます"),
    )
    val sampleTarget = GrammarItemWithProgress(
        item = GrammarItem(
            id = "n5_grammar_025",
            level = JlptLevel.N5,
            unitId = "n5_grammar_u05",
            pattern = "〜てください",
            title = "Polite Request",
            shortMeaning = "Please do ~",
            formation = "Verb (て-form) + ください",
            explanation = "Makes a polite request or instruction.",
            examples = listOf(
                GrammarExample("ちょっと待ってください。", "ちょっとまってください。", "Chotto matte kudasai.", "Please wait a moment.")
            ),
            quizPrompts = listOf(samplePrompt),
            sortOrder = 0,
        ),
        status = ProgressStatus.LEARNING,
    )
    val sampleQuestion = GrammarQuizQuestion(
        target = sampleTarget,
        mode = GrammarQuizMode.FILL_BLANK,
        clozePrompt = samplePrompt,
        options = listOf(
            GrammarQuizOption("n5_grammar_025_cloze_correct", "て", isCorrect = true),
            GrammarQuizOption("n5_grammar_025_cloze_d0", "た", isCorrect = false),
            GrammarQuizOption("n5_grammar_025_cloze_d1", "ない", isCorrect = false),
            GrammarQuizOption("n5_grammar_025_cloze_d2", "ます", isCorrect = false),
        ),
    )

    OboeruTheme {
        GrammarQuizScreenContent(
            uiState = GrammarQuizUiState(
                isLoading = false,
                unit = sampleUnit,
                showFurigana = true,
                currentQuestion = sampleQuestion,
                selectedOptionId = "n5_grammar_025_cloze_correct",
                completedCount = 2,
                totalCount = 6,
                correctCount = 2,
            ),
        )
    }
}

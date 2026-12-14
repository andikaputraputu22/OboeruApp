package com.acs.oboeruapp.features.jlpt.reading.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.AudioPillButton
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.shouldDisplayFurigana
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.reading.ReadingPassageViewModel
import com.acs.oboeruapp.features.jlpt.reading.domain.ReadingQuestionOutcome
import com.acs.oboeruapp.features.jlpt.reading.domain.ReadingQuizEvaluator
import com.acs.oboeruapp.features.jlpt.reading.domain.ReadingQuizSummary
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingKeyWord
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestionOption
import com.acs.oboeruapp.features.jlpt.ui.components.JlptSessionProgressHeader
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import kotlinx.coroutines.delay
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_language
import oboeruapp.shared.generated.resources.ic_play
import oboeruapp.shared.generated.resources.ic_question
import oboeruapp.shared.generated.resources.ic_timer
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ReadingPassageScreen(
    passageId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onOpenNextPassage: (String) -> Unit = {},
    viewModel: ReadingPassageViewModel = koinViewModel(
        key = "reading_passage_$passageId",
        parameters = { parametersOf(passageId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speechPlayer: JapaneseSpeechPlayer = koinInject()
    val isSpeaking by speechPlayer.isSpeaking.collectAsStateWithLifecycle()
    var activeAudioKey by remember(passageId) { mutableStateOf<String?>(null) }
    var wasSpeaking by remember(passageId) { mutableStateOf(false) }

    DisposableEffect(speechPlayer) {
        onDispose {
            speechPlayer.stop()
        }
    }

    LaunchedEffect(activeAudioKey, isSpeaking) {
        if (wasSpeaking && !isSpeaking) {
            activeAudioKey = null
        } else if (activeAudioKey != null && !isSpeaking) {
            delay(1_200)
            if (!speechPlayer.isSpeaking.value) {
                activeAudioKey = null
            }
        }
        wasSpeaking = isSpeaking
    }

    LaunchedEffect(passageId, uiState.phase, uiState.currentQuestionIndex) {
        speechPlayer.stop()
        activeAudioKey = null
        wasSpeaking = false
    }

    ReadingPassageScreenContent(
        uiState = uiState,
        activeAudioKey = activeAudioKey,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = {
            speechPlayer.stop()
            activeAudioKey = null
            if (uiState.phase == ReadingPhase.QUIZ) {
                viewModel.onBackToReader()
            } else {
                onBackClick()
            }
        },
        onExitToList = {
            speechPlayer.stop()
            activeAudioKey = null
            onBackClick()
        },
        onToggleFurigana = viewModel::onToggleFurigana,
        onToggleTranslation = viewModel::onToggleTranslation,
        onTogglePassageReference = viewModel::onTogglePassageReferenceInQuiz,
        onTogglePlayAudio = { key, text, slow ->
            if (activeAudioKey == key) {
                speechPlayer.stop()
                activeAudioKey = null
            } else {
                activeAudioKey = key
                speechPlayer.speak(text = text, slow = slow)
            }
        },
        onStartQuiz = {
            speechPlayer.stop()
            activeAudioKey = null
            viewModel.onStartQuiz()
        },
        onSelectOption = viewModel::onSelectOption,
        onNextQuestion = {
            speechPlayer.stop()
            activeAudioKey = null
            viewModel.onNextQuestion()
        },
        onRetryQuiz = {
            speechPlayer.stop()
            activeAudioKey = null
            viewModel.onRetryQuiz()
        },
        onBackToReader = {
            speechPlayer.stop()
            activeAudioKey = null
            viewModel.onBackToReader()
        },
        onToggleManualCompleted = viewModel::onToggleManualCompleted,
        onOpenNextPassage = { nextId ->
            speechPlayer.stop()
            activeAudioKey = null
            onOpenNextPassage(nextId)
        },
    )
}

@Composable
private fun ReadingPassageScreenContent(
    uiState: ReadingPassageUiState,
    activeAudioKey: String? = null,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onExitToList: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onToggleTranslation: () -> Unit = {},
    onTogglePassageReference: () -> Unit = {},
    onTogglePlayAudio: (key: String, text: String, slow: Boolean) -> Unit = { _, _, _ -> },
    onStartQuiz: () -> Unit = {},
    onSelectOption: (Int) -> Unit = {},
    onNextQuestion: () -> Unit = {},
    onRetryQuiz: () -> Unit = {},
    onBackToReader: () -> Unit = {},
    onToggleManualCompleted: () -> Unit = {},
    onOpenNextPassage: (String) -> Unit = {},
) {
    val colors = OboeruTheme.colors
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

    val listState = rememberLazyListState()
    LaunchedEffect(uiState.phase, uiState.currentQuestionIndex) {
        listState.scrollToItem(0)
    }

    val topTitle = when (uiState.phase) {
        ReadingPhase.READ -> uiState.unitNumber?.let { "Unit $it · Reading" } ?: "Reading"
        ReadingPhase.QUIZ -> "Quiz"
        ReadingPhase.SUMMARY -> "Quiz Results"
    }

    val passageWithProgress = uiState.passageWithProgress
    val showStickyReaderFooter = passageWithProgress != null && uiState.phase == ReadingPhase.READ
    val showStickyQuizFooter = passageWithProgress != null &&
        uiState.phase == ReadingPhase.QUIZ &&
        uiState.isCurrentQuestionAnswered

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = effectiveTopPadding + 8.dp,
                end = 16.dp,
                bottom = if (showStickyReaderFooter || showStickyQuizFooter) 20.dp else effectiveBottomPadding + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "top_bar") {
                JlptTopBar(
                    title = topTitle,
                    showFurigana = uiState.showFurigana,
                    onBackClick = onBackClick,
                    onToggleFurigana = onToggleFurigana,
                )
            }

            if (!uiState.isLoading && passageWithProgress == null) {
                item(key = "missing_passage") {
                    MissingPassageCard(onBackClick = onExitToList)
                }
            } else if (passageWithProgress != null) {
                val passage = passageWithProgress.passage
                when (uiState.phase) {
                    ReadingPhase.READ -> {
                        item(key = "reader_header") {
                            ReadingPassageHeroCard(
                                passage = passage,
                                isCompleted = uiState.isCompleted,
                                showFurigana = uiState.showFurigana,
                                activeAudioKey = activeAudioKey,
                                onListenAll = {
                                    val fullText = passage.paragraphs.joinToString(" ") { it.jp }
                                    if (fullText.isNotBlank()) onTogglePlayAudio(AUDIO_KEY_ALL, fullText, false)
                                },
                                onListenSlow = {
                                    val fullText = passage.paragraphs.joinToString(" ") { it.jp }
                                    if (fullText.isNotBlank()) onTogglePlayAudio(AUDIO_KEY_SLOW, fullText, true)
                                },
                            )
                        }

                        item(key = "passage_body") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PassageSectionHeaderRow(
                                    showTranslation = uiState.showTranslation,
                                    onToggleTranslation = onToggleTranslation,
                                )
                                ReadingPassageBodyCard(
                                    paragraphs = passage.paragraphs,
                                    showFurigana = uiState.showFurigana,
                                    showTranslation = uiState.showTranslation,
                                    activeAudioKey = activeAudioKey,
                                    onToggleParagraphAudio = { idx, jp ->
                                        onTogglePlayAudio("para_$idx", jp, false)
                                    },
                                )
                            }
                        }

                        if (passage.keyVocabulary.isNotEmpty()) {
                            item(key = "key_vocabulary") {
                                ReadingKeyWordsSection(
                                    keyWords = passage.keyVocabulary,
                                    showFurigana = uiState.showFurigana,
                                    onWordClick = { idx, word ->
                                        onTogglePlayAudio("keyword_$idx", word, false)
                                    },
                                )
                            }
                        }
                    }

                    ReadingPhase.QUIZ -> {
                        item(key = "quiz_progress") {
                            val animatedProgress by animateFloatAsState(
                                targetValue = uiState.quizProgressFraction,
                                label = "reading_quiz_progress",
                            )
                            JlptSessionProgressHeader(
                                modeLabel = "QUIZ · ${passage.category.uppercase()}",
                                counterText = "${uiState.currentQuestionIndex + 1} / ${uiState.questions.size}",
                                badgeAccent = colors.amber,
                                animatedProgress = animatedProgress,
                            )
                        }

                        item(key = "collapsible_passage_ref") {
                            CollapsiblePassageReferenceCard(
                                passage = passage,
                                expanded = uiState.showPassageReferenceInQuiz,
                                showFurigana = uiState.showFurigana,
                                activeAudioKey = activeAudioKey,
                                onToggle = onTogglePassageReference,
                                onToggleParagraphAudio = { idx, jp ->
                                    onTogglePlayAudio("ref_para_$idx", jp, false)
                                },
                            )
                        }

                        val activeQuestion = uiState.currentQuestion
                        if (activeQuestion != null) {
                            item(key = "question_prompt_${activeQuestion.id}") {
                                val questionAudioKey = "question_${activeQuestion.id}"
                                ReadingQuestionPromptCard(
                                    questionNumber = uiState.currentQuestionIndex + 1,
                                    question = activeQuestion,
                                    showFurigana = uiState.showFurigana,
                                    showRomaji = uiState.isCurrentQuestionAnswered,
                                    isPlayingAudio = activeAudioKey == questionAudioKey,
                                    onToggleQuestionAudio = {
                                        onTogglePlayAudio(questionAudioKey, activeQuestion.promptJp, false)
                                    },
                                )
                            }

                            itemsIndexed(
                                items = activeQuestion.options,
                                key = { idx, _ -> "${activeQuestion.id}_opt_$idx" },
                            ) { optionIndex, option ->
                                ReadingQuizOptionCard(
                                    optionIndex = optionIndex,
                                    option = option,
                                    showFurigana = uiState.showFurigana,
                                    selectedOptionIndex = uiState.currentSelectedOption,
                                    correctOptionIndex = activeQuestion.correctIndex,
                                    onClick = { onSelectOption(optionIndex) },
                                )
                            }

                            if (uiState.isCurrentQuestionAnswered) {
                                item(key = "question_feedback_${activeQuestion.id}") {
                                    val isCorrect = uiState.currentSelectedOption == activeQuestion.correctIndex
                                    ReadingQuestionFeedbackCard(
                                        isCorrect = isCorrect,
                                        explanation = activeQuestion.explanation,
                                    )
                                }
                            }
                        }
                    }

                    ReadingPhase.SUMMARY -> {
                        val summary = uiState.quizSummary
                        if (summary != null) {
                            item(key = "summary_hero") {
                                ReadingQuizSummaryCard(
                                    summary = summary,
                                    isPassageCompleted = uiState.isCompleted,
                                )
                            }

                            item(key = "summary_breakdown_header") {
                                Text(
                                    text = "ANSWER BREAKDOWN",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp, start = 2.dp),
                                )
                            }

                            itemsIndexed(
                                items = summary.outcomes,
                                key = { _, outcome -> "outcome_${outcome.question.id}" },
                            ) { index, outcome ->
                                ReadingOutcomeBreakdownCard(
                                    index = index + 1,
                                    outcome = outcome,
                                    showFurigana = uiState.showFurigana,
                                )
                            }

                            item(key = "summary_actions") {
                                ReadingSummaryActions(
                                    isCompleted = uiState.isCompleted,
                                    nextPassageId = uiState.nextPassageId,
                                    onOpenNextPassage = onOpenNextPassage,
                                    onRetryQuiz = onRetryQuiz,
                                    onBackToReader = onBackToReader,
                                    onToggleManualCompleted = onToggleManualCompleted,
                                    onExitToList = onExitToList,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showStickyReaderFooter && passageWithProgress != null) {
            HorizontalDivider(color = colors.divider)
            ReaderBottomActions(
                questionCount = passageWithProgress.passage.questions.size,
                isCompleted = uiState.isCompleted,
                onStartQuiz = onStartQuiz,
                onToggleManualCompleted = onToggleManualCompleted,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(
                        start = 16.dp,
                        top = 12.dp,
                        end = 16.dp,
                        bottom = effectiveBottomPadding + 14.dp,
                    ),
            )
        } else if (showStickyQuizFooter) {
            HorizontalDivider(color = colors.divider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(
                        start = 16.dp,
                        top = 12.dp,
                        end = 16.dp,
                        bottom = effectiveBottomPadding + 14.dp,
                    ),
            ) {
                ReadingPrimaryActionButton(
                    label = if (uiState.isLastQuestion) "View Summary" else "Continue",
                    onClick = onNextQuestion,
                )
            }
        }
    }
}

private const val AUDIO_KEY_ALL = "all"
private const val AUDIO_KEY_SLOW = "slow"

@Composable
private fun ReadingAudioToggleIconButton(
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    size: Dp = 34.dp,
    iconSize: Dp = 16.dp,
    playContentDescription: String,
) {
    val colors = OboeruTheme.colors
    if (isPlaying) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.softRed.copy(alpha = if (colors.isDark) 0.20f else 0.13f))
                .border(1.dp, colors.softRed.copy(alpha = 0.45f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size((iconSize.value * 0.62f).dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(colors.softRed),
            )
        }
    } else {
        AudioIconButton(
            onClick = onClick,
            accentColor = accentColor,
            size = size,
            iconSize = iconSize,
            contentDescription = playContentDescription,
        )
    }
}

@Composable
private fun ReadingAudioStopPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.softRed.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
            .border(1.dp, colors.softRed.copy(alpha = 0.42f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.softRed),
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.softRed,
            maxLines = 1,
        )
    }
}

@Composable
private fun ReadingPassageHeroCard(
    passage: ReadingPassage,
    isCompleted: Boolean,
    showFurigana: Boolean,
    activeAudioKey: String?,
    onListenAll: () -> Unit,
    onListenSlow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = if (isCompleted) colors.emerald else colors.amber
    val gradientStart = if (isCompleted) colors.bannerSuccessStart else colors.bannerWarningStart
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(gradientStart, colors.bannerEnd)))
            .border(1.dp, accent.copy(alpha = 0.25f), shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = passage.category,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_timer),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${passage.readingTimeLabel} · ${passage.questionCountLabel}",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isCompleted) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.emerald.copy(alpha = 0.16f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_check),
                        contentDescription = null,
                        tint = colors.emerald,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Read",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.emerald,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        FuriganaWordText(
            word = passage.title,
            reading = passage.titleReading,
            showFurigana = showFurigana,
            wordFontSize = 22.sp,
            readingFontSize = 11.5.sp,
            maxLines = 2,
        )

        Spacer(Modifier.height(3.dp))

        Text(
            text = passage.titleEn,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isPlayingAll = activeAudioKey == AUDIO_KEY_ALL
            val isPlayingSlow = activeAudioKey == AUDIO_KEY_SLOW

            if (isPlayingAll) {
                ReadingAudioStopPillButton(
                    label = "Stop",
                    onClick = onListenAll,
                )
            } else {
                AudioPillButton(
                    label = "Listen All",
                    onClick = onListenAll,
                    accentColor = accent,
                )
            }

            if (isPlayingSlow) {
                ReadingAudioStopPillButton(
                    label = "Stop",
                    onClick = onListenSlow,
                )
            } else {
                AudioPillButton(
                    label = "Slow",
                    onClick = onListenSlow,
                    accentColor = accent,
                    neutralStyle = true,
                )
            }
        }
    }
}

@Composable
private fun PassageSectionHeaderRow(
    showTranslation: Boolean,
    onToggleTranslation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = colors.amber

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "PASSAGE",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (showTranslation) {
                        accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
                    } else {
                        colors.subtleFill
                    },
                )
                .border(
                    width = 1.dp,
                    color = if (showTranslation) accent.copy(alpha = 0.42f) else colors.cardBorder,
                    shape = CircleShape,
                )
                .clickable(onClick = onToggleTranslation)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_language),
                contentDescription = null,
                tint = if (showTranslation) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (showTranslation) "Romaji & EN · ON" else "Romaji & EN",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (showTranslation) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReadingPassageBodyCard(
    paragraphs: List<ReadingParagraph>,
    showFurigana: Boolean,
    showTranslation: Boolean,
    activeAudioKey: String?,
    onToggleParagraphAudio: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        paragraphs.forEachIndexed { index, paragraph ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = colors.cardBorderSubtle,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (shouldDisplayFurigana(paragraph.jp, paragraph.reading, showFurigana)) {
                        Text(
                            text = paragraph.reading,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                    }

                    Text(
                        text = paragraph.jp,
                        fontSize = 18.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Spacer(Modifier.width(10.dp))

                ReadingAudioToggleIconButton(
                    isPlaying = activeAudioKey == "para_$index",
                    accentColor = colors.amber,
                    onClick = { onToggleParagraphAudio(index, paragraph.jp) },
                    size = 34.dp,
                    iconSize = 16.dp,
                    playContentDescription = "Listen to paragraph ${index + 1}",
                )
            }

            AnimatedVisibility(visible = showTranslation) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.subtleFill)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = paragraph.romaji,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.amber,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = paragraph.en,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingKeyWordsSection(
    keyWords: List<ReadingKeyWord>,
    showFurigana: Boolean,
    onWordClick: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "KEY WORDS",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Tap any word to listen",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            keyWords.forEachIndexed { idx, keyWord ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        .clickable { onWordClick(idx, keyWord.word) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    FuriganaWordText(
                        word = keyWord.word,
                        reading = keyWord.reading,
                        showFurigana = showFurigana,
                        wordFontSize = 15.sp,
                        readingFontSize = 10.5.sp,
                        wordColor = MaterialTheme.colorScheme.onSurface,
                        readingColor = colors.amber,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${keyWord.romaji} · ${keyWord.meaning}",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderBottomActions(
    questionCount: Int,
    isCompleted: Boolean,
    onStartQuiz: () -> Unit,
    onToggleManualCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (questionCount > 0) {
            val quizLabel = if (questionCount == 1) {
                "Take Comprehension Quiz (1 question)"
            } else {
                "Take Comprehension Quiz ($questionCount questions)"
            }
            ReadingPrimaryActionButton(
                label = quizLabel,
                showPlayIcon = true,
                onClick = onStartQuiz,
            )
        }

        val toggleAccent = if (isCompleted) colors.emerald else MaterialTheme.colorScheme.onSurface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(
                    if (isCompleted) colors.emerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                )
                .border(
                    width = 1.dp,
                    color = if (isCompleted) colors.emerald.copy(alpha = 0.35f) else colors.cardBorderStrong,
                    shape = CircleShape,
                )
                .clickable(onClick = onToggleManualCompleted)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_check),
                contentDescription = null,
                tint = toggleAccent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isCompleted) "Marked as Read · Tap to Undo" else "Mark as Read Without Quiz",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = toggleAccent,
            )
        }
    }
}

@Composable
private fun CollapsiblePassageReferenceCard(
    passage: ReadingPassage,
    expanded: Boolean,
    showFurigana: Boolean,
    activeAudioKey: String?,
    onToggle: () -> Unit,
    onToggleParagraphAudio: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.amber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_book),
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = passage.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Re-read passage reference",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleFill)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = if (expanded) "Hide" else "Show",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.amber,
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider(color = colors.cardBorderSubtle)
                passage.paragraphs.forEachIndexed { idx, para ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (shouldDisplayFurigana(para.jp, para.reading, showFurigana)) {
                                Text(
                                    text = para.reading,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                            }
                            Text(
                                text = para.jp,
                                fontSize = 14.5.sp,
                                lineHeight = 23.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        ReadingAudioToggleIconButton(
                            isPlaying = activeAudioKey == "ref_para_$idx",
                            accentColor = colors.amber,
                            onClick = { onToggleParagraphAudio(idx, para.jp) },
                            size = 30.dp,
                            iconSize = 14.dp,
                            playContentDescription = "Listen to paragraph ${idx + 1}",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingQuestionPromptCard(
    questionNumber: Int,
    question: ReadingQuestion,
    showFurigana: Boolean,
    showRomaji: Boolean,
    isPlayingAudio: Boolean,
    onToggleQuestionAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.amber.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_question),
                    contentDescription = null,
                    tint = colors.amber,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Question $questionNumber",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.amber,
                )
            }

            ReadingAudioToggleIconButton(
                isPlaying = isPlayingAudio,
                accentColor = colors.amber,
                onClick = onToggleQuestionAudio,
                size = 34.dp,
                iconSize = 16.dp,
                playContentDescription = "Listen to question",
            )
        }

        Spacer(Modifier.height(14.dp))

        if (shouldDisplayFurigana(question.promptJp, question.promptReading, showFurigana)) {
            Text(
                text = question.promptReading,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
        }

        Text(
            text = question.promptJp,
            fontSize = 18.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (showRomaji) {
            val romaji = question.resolvedPromptRomaji
            if (romaji.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = romaji,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.amber,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = question.promptEn,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReadingQuizOptionCard(
    optionIndex: Int,
    option: ReadingQuestionOption,
    showFurigana: Boolean,
    selectedOptionIndex: Int?,
    correctOptionIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val isAnswered = selectedOptionIndex != null
    val isSelected = selectedOptionIndex == optionIndex
    val isCorrectOption = optionIndex == correctOptionIndex
    val letter = when (optionIndex) {
        0 -> "A"
        1 -> "B"
        2 -> "C"
        else -> "D"
    }

    val containerBg = when {
        isAnswered && isCorrectOption -> colors.emerald.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
        isAnswered && isSelected && !isCorrectOption -> colors.softRed.copy(alpha = if (colors.isDark) 0.18f else 0.11f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isAnswered && isCorrectOption -> colors.emerald.copy(alpha = 0.55f)
        isAnswered && isSelected && !isCorrectOption -> colors.softRed.copy(alpha = 0.55f)
        else -> colors.cardBorder
    }
    val badgeBg = when {
        isAnswered && isCorrectOption -> colors.emerald
        isAnswered && isSelected && !isCorrectOption -> colors.softRed
        else -> colors.subtleFill
    }
    val badgeTextColor = when {
        isAnswered && (isCorrectOption || isSelected) -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerBg)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = !isAnswered, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            if (isAnswered && isCorrectOption) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = "Correct",
                    tint = badgeTextColor,
                    modifier = Modifier.size(15.dp),
                )
            } else if (isAnswered && isSelected) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_close),
                    contentDescription = "Incorrect",
                    tint = badgeTextColor,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                Text(
                    text = letter,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor,
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (shouldDisplayFurigana(option.jp, option.reading, showFurigana)) {
                Text(
                    text = option.reading,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = option.jp,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (isAnswered) {
                val romaji = option.resolvedRomaji
                if (romaji.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = romaji,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.amber,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = option.en,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReadingQuestionFeedbackCard(
    isCorrect: Boolean,
    explanation: String,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = if (isCorrect) colors.emerald else colors.softRed
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = if (colors.isDark) 0.15f else 0.09f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(16.dp),
    ) {
        Text(
            text = if (isCorrect) "Correct!" else "Not quite — check the passage",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = explanation,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ReadingQuizSummaryCard(
    summary: ReadingQuizSummary,
    isPassageCompleted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = if (summary.passed || isPassageCompleted) colors.emerald else colors.amber
    val gradientStart = if (summary.passed || isPassageCompleted) colors.bannerSuccessStart else colors.bannerWarningStart
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(gradientStart, colors.bannerEnd)))
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(if (summary.passed) Res.drawable.ic_check else Res.drawable.ic_book),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "${summary.accuracyPercent}%",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = if (summary.passed) "Passage Completed!" else "Good Effort!",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = if (summary.passed) {
                "You answered ${summary.correctCount} of ${summary.totalQuestions} questions correctly."
            } else {
                "You got ${summary.correctCount} of ${summary.totalQuestions} right. Score ${ReadingQuizEvaluator.PASS_THRESHOLD_PERCENT}%+ to master this passage, or re-read and try again."
            },
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ReadingOutcomeBreakdownCard(
    index: Int,
    outcome: ReadingQuestionOutcome,
    showFurigana: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = if (outcome.isCorrect) colors.emerald else colors.softRed
    val shape = RoundedCornerShape(18.dp)
    val correctOption = outcome.question.options.getOrNull(outcome.question.correctIndex)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, accent.copy(alpha = 0.30f), shape)
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(if (outcome.isCorrect) Res.drawable.ic_check else Res.drawable.ic_close),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = "Q$index · ${outcome.question.promptEn}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }

        if (correctOption != null) {
            Spacer(Modifier.height(8.dp))
            val readingPart = if (shouldDisplayFurigana(correctOption.jp, correctOption.reading, showFurigana)) {
                " (${correctOption.reading})"
            } else {
                ""
            }
            Text(
                text = "Answer: ${correctOption.jp}$readingPart",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.emerald,
            )
            val answerRomaji = correctOption.resolvedRomaji
            if (answerRomaji.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$answerRomaji · ${correctOption.en}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.amber,
                )
            } else {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = correctOption.en,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val promptRomaji = outcome.question.resolvedPromptRomaji
        if (promptRomaji.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${outcome.question.promptJp} ($promptRomaji)",
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = outcome.question.explanation,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReadingSummaryActions(
    isCompleted: Boolean,
    nextPassageId: String?,
    onOpenNextPassage: (String) -> Unit,
    onRetryQuiz: () -> Unit,
    onBackToReader: () -> Unit,
    onToggleManualCompleted: () -> Unit,
    onExitToList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (nextPassageId != null) {
            ReadingPrimaryActionButton(
                label = "Next Passage →",
                onClick = { onOpenNextPassage(nextPassageId) },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReadingSecondaryButton(
                label = "Try Again",
                onClick = onRetryQuiz,
                modifier = Modifier.weight(1f),
            )
            ReadingSecondaryButton(
                label = "Re-read Passage",
                onClick = onBackToReader,
                modifier = Modifier.weight(1f),
            )
        }

        if (!isCompleted) {
            ReadingSecondaryButton(
                label = "Mark as Read Anyway",
                onClick = onToggleManualCompleted,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ReadingSecondaryButton(
            label = "Back to Reading Units",
            onClick = onExitToList,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ReadingPrimaryActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPlayIcon: Boolean = false,
) {
    val colors = OboeruTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.ctaBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showPlayIcon) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_play),
                contentDescription = null,
                tint = colors.ctaContent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.ctaContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReadingSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorderStrong, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MissingPassageCard(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Passage not found",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "This reading passage could not be loaded. Please return to the units list.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        ReadingSecondaryButton(
            label = "Back to Reading Units",
            onClick = onBackClick,
        )
    }
}

@Preview
@Composable
private fun ReadingPassageReaderPreview() {
    val samplePassage = ReadingPassage(
        id = "n5_reading_001",
        level = JlptLevel.N5,
        unitId = "n5_reading_u01",
        title = "机の上のメモ",
        titleReading = "つくえのうえのメモ",
        titleEn = "A Note on the Desk",
        category = "Memo",
        readingTimeSec = 60,
        paragraphs = listOf(
            ReadingParagraph(
                jp = "けんじさんへ",
                reading = "けんじさんへ",
                romaji = "Kenji-san e",
                en = "To Kenji,",
            ),
            ReadingParagraph(
                jp = "今日は五時に帰ります。冷蔵庫の中にケーキがありますから、よかったら食べてください。",
                reading = "きょうはごじにかえります。れいぞうこのなかにケーキがありますから、よかったらたべてください。",
                romaji = "Kyou wa goji ni kaerimasu. Reizouko no naka ni keeki ga arimasu kara, yokattara tabete kudasai.",
                en = "I will come home at 5 o'clock today. There is cake in the refrigerator, so please eat some if you'd like.",
            ),
        ),
        keyVocabulary = listOf(
            ReadingKeyWord("机", "つくえ", "tsukue", "desk"),
            ReadingKeyWord("冷蔵庫", "れいぞうこ", "reizouko", "refrigerator"),
        ),
        questions = listOf(
            ReadingQuestion(
                id = "q1",
                promptJp = "ケーキはどこにありますか。",
                promptReading = "ケーキはどこにありますか。",
                promptEn = "Where is the cake?",
                options = listOf(
                    ReadingQuestionOption("机の上", "つくえのうえ", "On the desk"),
                    ReadingQuestionOption("冷蔵庫の中", "れいぞうこのなか", "Inside the refrigerator"),
                    ReadingQuestionOption("駅の前", "えきのまえ", "In front of the station"),
                    ReadingQuestionOption("テーブルの下", "テーブルのした", "Under the table"),
                ),
                correctIndex = 1,
                explanation = "Yuka writes that the cake is inside the refrigerator.",
            ),
        ),
        sortOrder = 0,
    )

    OboeruTheme {
        ReadingPassageScreenContent(
            uiState = ReadingPassageUiState(
                isLoading = false,
                passageWithProgress = ReadingPassageWithProgress(
                    passage = samplePassage,
                    status = ProgressStatus.NEW,
                ),
                unitNumber = 1,
                unitTitle = "Notes & Short Messages",
                showFurigana = true,
                showTranslation = true,
                phase = ReadingPhase.READ,
            ),
        )
    }
}

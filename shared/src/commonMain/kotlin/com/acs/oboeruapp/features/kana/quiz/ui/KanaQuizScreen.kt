package com.acs.oboeruapp.features.kana.quiz.ui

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.audio.JapaneseSpeechPlayer
import com.acs.oboeruapp.core.designsystem.components.AudioHeroButton
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItem
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.kana.quiz.KanaQuizGenerator
import com.acs.oboeruapp.features.kana.quiz.KanaQuizViewModel
import com.acs.oboeruapp.features.kana.quiz.QuizDirection
import com.acs.oboeruapp.features.kana.quiz.QuizFilter
import com.acs.oboeruapp.features.kana.quiz.QuizOption
import com.acs.oboeruapp.features.kana.quiz.QuizQuestion
import com.acs.oboeruapp.features.kana.quiz.QuizSessionMode
import com.acs.oboeruapp.features.kana.quiz.ui.components.QuizOptionGrid
import com.acs.oboeruapp.features.kana.quiz.ui.components.QuizSummaryView
import com.acs.oboeruapp.features.profile.ui.components.ProfileTopBar
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun KanaQuizScreen(
    script: KanaScript = KanaScript.HIRAGANA,
    blockId: String? = null,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: KanaQuizViewModel = koinViewModel(
        key = "kana_quiz_${script.name}_${blockId ?: "standalone"}",
        parameters = { parametersOf(script, blockId) },
    ),
    speechPlayer: JapaneseSpeechPlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSpeaking by speechPlayer.isSpeaking.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.questionTransitionKey, uiState.direction, uiState.isSessionComplete) {
        speechPlayer.stop()
        val question = uiState.currentQuestion
        if (
            !uiState.isSessionComplete &&
            question != null &&
            question.direction == QuizDirection.AUDIO_TO_KANA
        ) {
            // Let the 240ms card slide transition settle before auto-playing the prompt
            delay(350L)
            speechPlayer.speak(question.target.item.character, slow = false)
        }
    }

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    KanaQuizScreenContent(
        uiState = uiState,
        isSpeaking = isSpeaking,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onDirectionSelected = viewModel::onDirectionSelected,
        onFilterSelected = viewModel::onFilterSelected,
        onOptionSelected = viewModel::onOptionSelected,
        onNextQuestion = viewModel::onNextQuestion,
        onPracticeMissed = viewModel::onPracticeMissed,
        onRestartSession = viewModel::onRestartSession,
        onPlayAudio = { text -> speechPlayer.speak(text) },
    )
}

@Composable
private fun KanaQuizScreenContent(
    uiState: KanaQuizUiState,
    isSpeaking: Boolean = false,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onDirectionSelected: (QuizDirection) -> Unit = {},
    onFilterSelected: (QuizFilter) -> Unit = {},
    onOptionSelected: (QuizOption) -> Unit = {},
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
    val scriptName = if (uiState.script == KanaScript.HIRAGANA) "Hiragana" else "Katakana"
    val scriptAccent = if (uiState.script == KanaScript.HIRAGANA) {
        colors.sky
    } else {
        colors.violet
    }

    val isFreePractice = uiState.sessionMode == QuizSessionMode.FREE_PRACTICE
    val badgeAccent = if (isFreePractice || uiState.isSessionComplete) {
        colors.emerald
    } else {
        scriptAccent
    }
    val modeLabel = when (uiState.sessionMode) {
        QuizSessionMode.DAILY_GOAL -> tr("DAILY GOAL", "TARGET HARIAN")
        QuizSessionMode.FREE_PRACTICE -> tr("FREE PRACTICE", "LATIHAN BEBAS")
        QuizSessionMode.MISSED_REVIEW -> tr("MISSED REVIEW", "ULAS YANG SALAH")
        QuizSessionMode.STANDALONE -> tr("QUIZ SESSION", "SESI KUIS")
    }
    val counterText = when {
        uiState.isLoading -> null
        isFreePractice -> tr("${uiState.completedCount} today", "${uiState.completedCount} hari ini")
        uiState.totalCount > 0 -> "${uiState.completedCount} / ${uiState.totalCount}"
        else -> null
    }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        label = "quiz_session_progress",
    )

    if (uiState.isSessionComplete) {
        val answered = uiState.sessionAnsweredCount
        val completionTitle = when {
            uiState.tracksFullDailyGoal -> tr("Daily Goal Complete!", "Target Harian Tercapai!")
            uiState.sessionMode == QuizSessionMode.MISSED_REVIEW -> tr("Review Complete!", "Ulasan Selesai!")
            else -> tr("Quiz Complete!", "Kuis Selesai!")
        }
        val completionSubtitle = if (uiState.tracksFullDailyGoal) {
            tr(
                "You reached your daily goal with ${uiState.correctCount} / $answered correct",
                "Kamu mencapai target harian dengan ${uiState.correctCount} / $answered benar",
            )
        } else {
            tr(
                "You answered ${uiState.correctCount} of $answered $scriptName questions correctly",
                "Kamu menjawab ${uiState.correctCount} dari $answered soal $scriptName dengan benar",
            )
        }
        val restartButtonText = if (uiState.tracksFullDailyGoal || isFreePractice) {
            tr("Free Practice", "Latihan Bebas")
        } else {
            tr("Play Again", "Main Lagi")
        }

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
            ProfileTopBar(
                title = tr("$scriptName Quiz", "Kuis $scriptName"),
                onBackClick = onBackClick,
            )

            Spacer(Modifier.height(12.dp))

            QuizProgressHeader(
                modeLabel = modeLabel,
                counterText = counterText,
                badgeAccent = badgeAccent,
                animatedProgress = animatedProgress,
            )

            Spacer(Modifier.height(14.dp))

            QuizSummaryView(
                title = completionTitle,
                subtitle = completionSubtitle,
                correctCount = uiState.correctCount,
                wrongCount = uiState.wrongCount,
                accuracyPercent = uiState.accuracyPercent,
                accentColor = scriptAccent,
                missedItems = uiState.missedItems,
                restartButtonText = restartButtonText,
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
        val isCompactHeight = maxHeight < 680.dp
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
            ProfileTopBar(
                title = tr("$scriptName Quiz", "Kuis $scriptName"),
                onBackClick = onBackClick,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(12.dp))

            QuizProgressHeader(
                modeLabel = modeLabel,
                counterText = counterText,
                badgeAccent = badgeAccent,
                animatedProgress = animatedProgress,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(14.dp))

            val directionOptions = listOf(
                QuizDirection.KANA_TO_ROMAJI to tr("To Romaji", "Ke Romaji"),
                QuizDirection.ROMAJI_TO_KANA to tr("To Kana", "Ke Kana"),
                QuizDirection.AUDIO_TO_KANA to tr("Listen", "Dengarkan"),
            )
            OboeruSegmentedSwitcher(
                options = directionOptions,
                selectedOption = uiState.direction,
                onOptionSelected = onDirectionSelected,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(10.dp))

            QuizFilterRow(
                selectedFilter = uiState.selectedFilter,
                onSelectFilter = onFilterSelected,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(14.dp))

            when {
                uiState.isLoading -> {
                    if (!isCompactHeight) {
                        Spacer(Modifier.weight(1f))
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
                        label = "quiz_question_transition",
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
                            QuizPromptCard(
                                question = displayedQuestion,
                                selectedOptionId = displayedSelectedId,
                                accentColor = scriptAccent,
                                isSpeaking = isSpeaking && transitionKey == uiState.questionTransitionKey,
                                onPlayAudio = onPlayAudio,
                                modifier = if (isCompactHeight) {
                                    Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 228.dp)
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                },
                            )

                            Spacer(Modifier.height(14.dp))

                            QuizOptionGrid(
                                options = displayedQuestion.options,
                                direction = displayedQuestion.direction,
                                selectedOptionId = displayedSelectedId,
                                onOptionClick = { option ->
                                    if (transitionKey == uiState.questionTransitionKey) {
                                        onOptionSelected(option)
                                    }
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Fixed-height bottom action slot (zero vertical layout jump)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(54.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.hasAnsweredCurrent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(CircleShape)
                                    .background(colors.ctaBackground)
                                    .clickable(onClick = onNextQuestion),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (uiState.isLastQuestion) {
                                        tr("View Summary", "Lihat Ringkasan")
                                    } else {
                                        tr("Continue", "Lanjut")
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ctaContent,
                                )
                            }
                        } else {
                            Text(
                                text = tr("Select the matching answer above", "Pilih jawaban yang tepat di atas"),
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
private fun QuizProgressHeader(
    modeLabel: String,
    counterText: String?,
    badgeAccent: Color,
    animatedProgress: Float,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (counterText != null) {
                Text(
                    text = modeLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = counterText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeAccent,
                )
            }
        }

        Spacer(Modifier.height(7.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(OboeruTheme.colors.progressTrack),
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(badgeAccent),
                )
            }
        }
    }
}

@Composable
private fun QuizPromptCard(
    question: QuizQuestion,
    selectedOptionId: String?,
    accentColor: Color,
    isSpeaking: Boolean,
    onPlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = question.target.item
    val scriptLabel = if (item.script == KanaScript.HIRAGANA) "Hiragana" else "Katakana"
    val categoryLabel = when (item.category) {
        KanaCategory.BASIC -> tr("Basic", "Dasar")
        KanaCategory.DAKUTEN -> "Dakuten"
        KanaCategory.YOON -> "Yoon"
    }
    val hasAnswered = selectedOptionId != null
    val isListeningMode = question.direction == QuizDirection.AUDIO_TO_KANA
    val isCorrect = selectedOptionId?.let { id ->
        question.options.firstOrNull { it.itemId == id }?.isCorrect
    }
    val emerald = colors.emerald
    val softRed = colors.softRed
    val cardShape = RoundedCornerShape(26.dp)

    val borderColor = when {
        !hasAnswered -> colors.cardBorder
        isCorrect == true -> emerald.copy(alpha = 0.45f)
        else -> softRed.copy(alpha = 0.45f)
    }

    val promptInstruction = when (question.direction) {
        QuizDirection.KANA_TO_ROMAJI -> tr("Pick the romaji", "Pilih romaji")
        QuizDirection.ROMAJI_TO_KANA -> tr("Pick the kana", "Pilih kana")
        QuizDirection.AUDIO_TO_KANA -> tr("Listen & pick kana", "Dengarkan & pilih kana")
    }

    val promptFontSize = when {
        question.direction == QuizDirection.ROMAJI_TO_KANA -> 42.sp
        question.prompt.length > 1 -> 56.sp
        else -> 70.sp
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$scriptLabel · $categoryLabel",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!isListeningMode && hasAnswered) {
                AudioIconButton(
                    onClick = { onPlayAudio(item.character) },
                    accentColor = accentColor,
                    size = 32.dp,
                    iconSize = 16.dp,
                    contentDescription = tr("Play pronunciation", "Putar pelafalan"),
                )
            } else {
                Text(
                    text = promptInstruction,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = accentColor.copy(alpha = 0.9f),
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (isListeningMode) {
                AudioHeroButton(
                    isSpeaking = isSpeaking,
                    accentColor = accentColor,
                    onClick = { onPlayAudio(item.character) },
                )
            } else {
                Text(
                    text = question.prompt,
                    fontSize = promptFontSize,
                    fontWeight = FontWeight.Bold,
                    color = if (question.direction == QuizDirection.ROMAJI_TO_KANA) {
                        accentColor
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }

        // Min-height feedback area prevents layout jump while expanding safely for CJK glyphs / large fonts
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (hasAnswered) {
                val feedbackColor = if (isCorrect == true) emerald else softRed
                val correctAnswer = KanaQuizGenerator.optionLabelFor(question.target, question.direction)
                val primaryFeedback = when {
                    isListeningMode && isCorrect == true -> tr(
                        "Correct · ${item.character} (${item.romaji})",
                        "Benar · ${item.character} (${item.romaji})",
                    )
                    isListeningMode -> tr(
                        "Correct answer: ${item.character} (${item.romaji})",
                        "Jawaban benar: ${item.character} (${item.romaji})",
                    )
                    isCorrect == true -> tr("Correct!", "Benar!")
                    else -> tr("Correct answer: $correctAnswer", "Jawaban benar: $correctAnswer")
                }
                val exampleSnippet = if (!item.exampleWord.isNullOrBlank()) {
                    if (!item.exampleMeaning.isNullOrBlank()) {
                        "${item.exampleWord} · ${item.exampleMeaning}"
                    } else {
                        item.exampleWord
                    }
                } else {
                    null
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = primaryFeedback,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = feedbackColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (exampleSnippet != null) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = exampleSnippet,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else if (isListeningMode) {
                Text(
                    text = tr("Tap the speaker to replay", "Ketuk speaker untuk mengulang"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
        }
    }
}

@Composable
private fun QuizFilterRow(
    selectedFilter: QuizFilter,
    onSelectFilter: (QuizFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val filters = remember { QuizFilter.entries }
    val containerColor = if (colors.isDark) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        filters.forEach { filter ->
            val isSelected = filter == selectedFilter
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (isSelected) colors.switcherActivePill else Color.Transparent,
                    )
                    .clickable { onSelectFilter(filter) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val filterLabel = when (filter) {
                    QuizFilter.ALL_MIX -> tr("All Mix", "Campur")
                    QuizFilter.BASIC -> tr("Basic", "Dasar")
                    QuizFilter.DAKUTEN -> "Dakuten"
                    QuizFilter.YOON -> "Yoon"
                }
                Text(
                    text = filterLabel,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview
@Composable
private fun KanaQuizScreenPreview() {
    val sampleTarget = KanaItemWithProgress(
        item = KanaItem(
            id = "hiragana_nu",
            script = KanaScript.HIRAGANA,
            category = KanaCategory.BASIC,
            groupKey = "na",
            character = "ぬ",
            romaji = "nu",
            exampleWord = "いぬ (inu)",
            exampleMeaning = "Dog",
            rowIndex = 4,
            colIndex = 2,
            sortOrder = 22,
        ),
        status = ProgressStatus.LEARNING,
    )
    val sampleQuestion = QuizQuestion(
        target = sampleTarget,
        prompt = "ぬ",
        direction = QuizDirection.KANA_TO_ROMAJI,
        options = listOf(
            QuizOption("hiragana_me", "me", isCorrect = false),
            QuizOption("hiragana_nu", "nu", isCorrect = true),
            QuizOption("hiragana_ne", "ne", isCorrect = false),
            QuizOption("hiragana_re", "re", isCorrect = false),
        ),
    )

    OboeruTheme {
        KanaQuizScreenContent(
            uiState = KanaQuizUiState(
                isLoading = false,
                script = KanaScript.HIRAGANA,
                sessionMode = QuizSessionMode.DAILY_GOAL,
                currentQuestion = sampleQuestion,
                selectedOptionId = "hiragana_me",
                completedCount = 4,
                totalCount = 10,
            ),
        )
    }
}

@Preview
@Composable
private fun KanaQuizListeningPreview() {
    val sampleTarget = KanaItemWithProgress(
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
    )
    val sampleQuestion = QuizQuestion(
        target = sampleTarget,
        prompt = "シ",
        direction = QuizDirection.AUDIO_TO_KANA,
        options = listOf(
            QuizOption("katakana_shi", "シ", isCorrect = true),
            QuizOption("katakana_tsu", "ツ", isCorrect = false),
            QuizOption("katakana_so", "ソ", isCorrect = false),
            QuizOption("katakana_n", "ン", isCorrect = false),
        ),
    )

    OboeruTheme {
        KanaQuizScreenContent(
            uiState = KanaQuizUiState(
                isLoading = false,
                script = KanaScript.KATAKANA,
                direction = QuizDirection.AUDIO_TO_KANA,
                sessionMode = QuizSessionMode.DAILY_GOAL,
                currentQuestion = sampleQuestion,
                completedCount = 3,
                totalCount = 10,
            ),
            isSpeaking = true,
        )
    }
}

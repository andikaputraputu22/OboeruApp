package com.acs.oboeruapp.features.jlpt.vocab.quiz.ui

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
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.ui.components.JlptSessionProgressHeader
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizGenerator
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizOption
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizQuestion
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizViewModel
import com.acs.oboeruapp.features.jlpt.vocab.quiz.ui.components.VocabQuizOptionList
import com.acs.oboeruapp.features.jlpt.vocab.quiz.ui.components.VocabQuizSummaryView
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun VocabQuizScreen(
    unitId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: VocabQuizViewModel = koinViewModel(
        key = "vocab_quiz_$unitId",
        parameters = { parametersOf(unitId) },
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
            question.direction == VocabQuizDirection.AUDIO_TO_MEANING
        ) {
            // Wait for the 240ms slide transition to settle before auto-playing the prompt
            delay(350L)
            val spoken = question.target.item.reading.ifBlank { question.target.item.word }
            speechPlayer.speak(spoken, slow = false)
        }
    }

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    VocabQuizScreenContent(
        uiState = uiState,
        isSpeaking = isSpeaking,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onToggleFurigana = viewModel::onToggleFurigana,
        onDirectionSelected = viewModel::onDirectionSelected,
        onOptionSelected = viewModel::onOptionSelected,
        onNextQuestion = viewModel::onNextQuestion,
        onPracticeMissed = viewModel::onPracticeMissed,
        onRestartSession = viewModel::onRestartSession,
        onPlayAudio = { text -> speechPlayer.speak(text) },
    )
}

@Composable
private fun VocabQuizScreenContent(
    uiState: VocabQuizUiState,
    isSpeaking: Boolean = false,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onDirectionSelected: (VocabQuizDirection) -> Unit = {},
    onOptionSelected: (VocabQuizOption) -> Unit = {},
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
    val accentColor = colors.sky
    val progressAccent = if (uiState.isSessionComplete) colors.emerald else accentColor
    val topBarTitle = uiState.unit?.let {
        tr("Unit ${it.unitNumber} Quiz", "Kuis Unit ${it.unitNumber}")
    } ?: tr("Vocab Quiz", "Kuis Kosakata")
    val modeLabel = when {
        uiState.isMissedReviewMode -> tr("MISSED REVIEW", "ULAS YANG SALAH")
        uiState.unit != null -> "${uiState.unit.level.displayLabel} · ${uiState.unit.title.uppercase()}"
        else -> tr("VOCABULARY QUIZ", "KUIS KOSAKATA")
    }
    val counterText = when {
        uiState.isLoading -> null
        uiState.totalCount > 0 -> "${uiState.completedCount} / ${uiState.totalCount}"
        else -> null
    }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        label = "vocab_quiz_progress",
    )

    if (uiState.isSessionComplete) {
        val completionTitle = if (uiState.isMissedReviewMode) {
            tr("Review Complete!", "Ulasan Selesai!")
        } else {
            tr("Quiz Complete!", "Kuis Selesai!")
        }
        val unitName = uiState.unit?.title ?: tr("vocabulary", "kosakata")
        val completionSubtitle = tr(
            "You answered ${uiState.correctCount} of ${uiState.completedCount} $unitName questions correctly",
            "Kamu menjawab ${uiState.correctCount} dari ${uiState.completedCount} soal $unitName dengan benar",
        )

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
                badgeAccent = progressAccent,
                animatedProgress = animatedProgress,
            )

            Spacer(Modifier.height(14.dp))

            VocabQuizSummaryView(
                title = completionTitle,
                subtitle = completionSubtitle,
                correctCount = uiState.correctCount,
                wrongCount = uiState.wrongCount,
                accuracyPercent = uiState.accuracyPercent,
                accentColor = accentColor,
                showFurigana = uiState.showFurigana,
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
        val isCompactHeight = maxHeight < 780.dp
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
                badgeAccent = progressAccent,
                animatedProgress = animatedProgress,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(12.dp))

            val directionOptions = listOf(
                VocabQuizDirection.JP_TO_MEANING to tr("JP → Meaning", "JP → Arti"),
                VocabQuizDirection.MEANING_TO_JP to tr("Meaning → JP", "Arti → JP"),
                VocabQuizDirection.AUDIO_TO_MEANING to tr("Listen", "Dengarkan"),
            )
            OboeruSegmentedSwitcher(
                options = directionOptions,
                selectedOption = uiState.direction,
                onOptionSelected = onDirectionSelected,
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
                            text = tr(
                                "No vocabulary words available in this unit yet.",
                                "Belum ada kosakata di unit ini.",
                            ),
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
                        label = "vocab_quiz_question_transition",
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
                            VocabQuizPromptCard(
                                question = displayedQuestion,
                                selectedOptionId = displayedSelectedId,
                                showFurigana = uiState.showFurigana,
                                accentColor = accentColor,
                                isSpeaking = isSpeaking && transitionKey == uiState.questionTransitionKey,
                                onPlayAudio = onPlayAudio,
                                modifier = if (isCompactHeight) {
                                    Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 236.dp)
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                },
                            )

                            Spacer(Modifier.height(12.dp))

                            VocabQuizOptionList(
                                options = displayedQuestion.options,
                                direction = displayedQuestion.direction,
                                showFurigana = uiState.showFurigana,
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

                    // Fixed-height bottom CTA slot prevents vertical layout jumps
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
private fun VocabQuizPromptCard(
    question: VocabQuizQuestion,
    selectedOptionId: String?,
    showFurigana: Boolean,
    accentColor: Color,
    isSpeaking: Boolean,
    onPlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = question.target.item
    val spokenWord = item.reading.ifBlank { item.word }
    val hasAnswered = selectedOptionId != null
    val isListeningMode = question.direction == VocabQuizDirection.AUDIO_TO_MEANING
    val isCorrect = selectedOptionId?.let { id ->
        question.options.firstOrNull { it.itemId == id }?.isCorrect
    }
    val emerald = colors.emerald
    val softRed = colors.softRed
    val cardShape = RoundedCornerShape(24.dp)

    val borderColor = when {
        !hasAnswered -> colors.cardBorder
        isCorrect == true -> emerald.copy(alpha = 0.45f)
        else -> softRed.copy(alpha = 0.45f)
    }

    val promptInstruction = when (question.direction) {
        VocabQuizDirection.JP_TO_MEANING -> tr("Pick the meaning", "Pilih artinya")
        VocabQuizDirection.MEANING_TO_JP -> tr("Pick the Japanese word", "Pilih kata Jepangnya")
        VocabQuizDirection.AUDIO_TO_MEANING -> tr("Listen & pick meaning", "Dengarkan & pilih arti")
    }

    val wordFontSize = when {
        item.word.length >= 8 -> 26.sp
        item.word.length >= 5 -> 32.sp
        else -> 38.sp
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
                .defaultMinSize(minHeight = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.partOfSpeech,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isListeningMode && hasAnswered) {
                AudioIconButton(
                    onClick = { onPlayAudio(spokenWord) },
                    accentColor = accentColor,
                    size = 32.dp,
                    iconSize = 16.dp,
                    contentDescription = tr("Play word pronunciation", "Putar pelafalan kata"),
                )
            } else {
                Text(
                    text = promptInstruction,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = accentColor.copy(alpha = 0.90f),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            when (question.direction) {
                VocabQuizDirection.JP_TO_MEANING -> {
                    FuriganaWordText(
                        word = item.word,
                        reading = item.reading,
                        showFurigana = showFurigana,
                        wordFontSize = wordFontSize,
                        readingFontSize = 14.sp,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        maxLines = 2,
                    )
                }

                VocabQuizDirection.MEANING_TO_JP -> {
                    Text(
                        text = item.meaning,
                        fontSize = if (item.meaning.length > 26) 20.sp else 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                VocabQuizDirection.AUDIO_TO_MEANING -> {
                    AudioHeroButton(
                        isSpeaking = isSpeaking,
                        accentColor = accentColor,
                        onClick = { onPlayAudio(spokenWord) },
                    )
                }
            }
        }

        // Fixed min-height feedback zone prevents abrupt layout jumps while expanding cleanly when needed
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (hasAnswered) {
                val feedbackColor = if (isCorrect == true) emerald else softRed
                val correctAnswer = VocabQuizGenerator.correctLabelFor(question.target, question.direction)
                val readingSummary = if (item.reading.isNotBlank() && item.reading != item.word) {
                    "${item.word} (${item.reading} · ${item.romaji})"
                } else {
                    "${item.word} (${item.romaji})"
                }
                val primaryFeedback = when {
                    isCorrect == true -> tr("Correct · $readingSummary", "Benar · $readingSummary")
                    question.direction == VocabQuizDirection.MEANING_TO_JP -> tr("Correct: $readingSummary", "Benar: $readingSummary")
                    else -> tr("Correct: $correctAnswer · $readingSummary", "Benar: $correctAnswer · $readingSummary")
                }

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

                    if (!item.exampleJp.isNullOrBlank()) {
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
                                    text = item.exampleJp,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!item.exampleRomaji.isNullOrBlank()) {
                                    Text(
                                        text = item.exampleRomaji,
                                        fontSize = 11.sp,
                                        lineHeight = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (!item.exampleEn.isNullOrBlank()) {
                                    Text(
                                        text = item.exampleEn,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            AudioIconButton(
                                onClick = { onPlayAudio(item.exampleJp) },
                                accentColor = accentColor,
                                size = 30.dp,
                                iconSize = 15.dp,
                                contentDescription = tr("Play example sentence", "Putar contoh kalimat"),
                            )
                        }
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

@Preview
@Composable
private fun VocabQuizScreenPreview() {
    val sampleUnit = CurriculumUnit(
        id = "n5_vocab_u02",
        level = JlptLevel.N5,
        moduleType = JlptModuleType.VOCABULARY,
        unitNumber = 2,
        title = "People & Family",
        subtitle = "Pronouns, friends & family members",
        itemCount = 20,
        isFree = false,
        sortOrder = 1,
    )
    val sampleTarget = VocabItemWithProgress(
        item = VocabItem(
            id = "n5_vocab_024",
            level = JlptLevel.N5,
            unitId = "n5_vocab_u02",
            word = "友達",
            reading = "ともだち",
            romaji = "tomodachi",
            meaning = "Friend",
            partOfSpeech = "Noun",
            exampleJp = "友達と映画を見ます。",
            exampleReading = "ともだちとえいがをみます。",
            exampleRomaji = "Tomodachi to eiga o mimasu.",
            exampleEn = "I watch a movie with a friend.",
            sortOrder = 3,
        ),
        status = ProgressStatus.LEARNING,
    )
    val sampleQuestion = VocabQuizQuestion(
        target = sampleTarget,
        direction = VocabQuizDirection.JP_TO_MEANING,
        options = listOf(
            VocabQuizOption("n5_vocab_021", "I / me", isCorrect = false),
            VocabQuizOption("n5_vocab_024", "Friend", isCorrect = true),
            VocabQuizOption("n5_vocab_025", "Teacher / instructor", isCorrect = false),
            VocabQuizOption("n5_vocab_026", "Student", isCorrect = false),
        ),
    )

    OboeruTheme {
        VocabQuizScreenContent(
            uiState = VocabQuizUiState(
                isLoading = false,
                unit = sampleUnit,
                showFurigana = true,
                currentQuestion = sampleQuestion,
                selectedOptionId = "n5_vocab_024",
                completedCount = 4,
                totalCount = 10,
                correctCount = 3,
            ),
        )
    }
}

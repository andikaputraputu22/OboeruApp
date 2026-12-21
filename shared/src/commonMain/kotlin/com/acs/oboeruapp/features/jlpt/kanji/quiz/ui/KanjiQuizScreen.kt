package com.acs.oboeruapp.features.jlpt.kanji.quiz.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizGenerator
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizOption
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizQuestion
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizViewModel
import com.acs.oboeruapp.features.jlpt.kanji.quiz.ui.components.KanjiQuizOptionList
import com.acs.oboeruapp.features.jlpt.kanji.quiz.ui.components.KanjiQuizSummaryView
import com.acs.oboeruapp.features.jlpt.ui.components.JlptSessionProgressHeader
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun KanjiQuizScreen(
    unitId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: KanjiQuizViewModel = koinViewModel(
        key = "kanji_quiz_$unitId",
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

    KanjiQuizScreenContent(
        uiState = uiState,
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
private fun KanjiQuizScreenContent(
    uiState: KanjiQuizUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onDirectionSelected: (KanjiQuizDirection) -> Unit = {},
    onOptionSelected: (KanjiQuizOption) -> Unit = {},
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
    val accentColor = colors.violet
    val progressAccent = if (uiState.isSessionComplete) colors.emerald else accentColor
    val topBarTitle = uiState.unit?.let {
        tr("Unit ${it.unitNumber} Quiz", "Kuis Unit ${it.unitNumber}")
    } ?: tr("Kanji Quiz", "Kuis Kanji")
    val modeLabel = when {
        uiState.isMissedReviewMode -> tr("MISSED REVIEW", "ULAS YANG SALAH")
        uiState.unit != null -> "${uiState.unit.level.displayLabel} · ${uiState.unit.title.uppercase()}"
        else -> tr("KANJI QUIZ", "KUIS KANJI")
    }
    val counterText = when {
        uiState.isLoading -> null
        uiState.totalCount > 0 -> "${uiState.completedCount} / ${uiState.totalCount}"
        else -> null
    }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        label = "kanji_quiz_progress",
    )

    if (uiState.isSessionComplete) {
        val completionTitle = if (uiState.isMissedReviewMode) {
            tr("Review Complete!", "Ulasan Selesai!")
        } else {
            tr("Quiz Complete!", "Kuis Selesai!")
        }
        val unitName = uiState.unit?.title ?: "Kanji"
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

            KanjiQuizSummaryView(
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
                KanjiQuizDirection.KANJI_TO_MEANING to tr("Meaning", "Arti"),
                KanjiQuizDirection.KANJI_TO_READING to tr("Reading", "Cara Baca"),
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
                            text = tr("No Kanji available in this unit yet.", "Belum ada Kanji di unit ini."),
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
                        label = "kanji_quiz_question_transition",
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
                            KanjiQuizPromptCard(
                                question = displayedQuestion,
                                selectedOptionId = displayedSelectedId,
                                showFurigana = uiState.showFurigana,
                                accentColor = accentColor,
                                onPlayAudio = onPlayAudio,
                                modifier = if (isCompactHeight) {
                                    Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 242.dp)
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                },
                            )

                            Spacer(Modifier.height(12.dp))

                            KanjiQuizOptionList(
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
private fun KanjiQuizPromptCard(
    question: KanjiQuizQuestion,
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

    val strokeLabel = if (item.strokeCount == 1) {
        tr("1 stroke", "1 goresan")
    } else {
        tr("${item.strokeCount} strokes", "${item.strokeCount} goresan")
    }
    val promptInstruction = when (question.direction) {
        KanjiQuizDirection.KANJI_TO_MEANING -> tr("Pick the meaning", "Pilih artinya")
        KanjiQuizDirection.KANJI_TO_READING -> tr("Pick the reading", "Pilih cara bacanya")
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
                .defaultMinSize(minHeight = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strokeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = promptInstruction,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor.copy(alpha = 0.90f),
            )
        }

        val boxShape = RoundedCornerShape(20.dp)
        val guideColor = colors.cardBorderStrong
        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

        Box(
            modifier = Modifier
                .padding(vertical = 8.dp)
                .size(100.dp)
                .clip(boxShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, accentColor.copy(alpha = 0.28f), boxShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = guideColor,
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 1f,
                    pathEffect = dashEffect,
                )
                drawLine(
                    color = guideColor,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1f,
                    pathEffect = dashEffect,
                )
            }

            Text(
                text = item.character,
                fontSize = 58.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (hasAnswered) {
                val feedbackColor = if (isCorrect == true) emerald else softRed
                val correctAnswer = KanjiQuizGenerator.correctLabelFor(question.target, question.direction)
                val primaryRomaji = remember(item.primaryReading) {
                    KanaRomajiConverter.toRomaji(item.primaryReading)
                }
                val readingSummary = buildList {
                    item.kunyomi.firstOrNull()?.let { add(it) }
                    item.onyomi.firstOrNull()?.let { add(it) }
                }.joinToString(" · ")
                val readingSuffix = if (readingSummary.isNotBlank()) " ($readingSummary)" else ""
                val romajiSuffix = if (primaryRomaji.isNotBlank()) " ($primaryRomaji)" else ""

                val primaryFeedback = when {
                    isCorrect == true && question.direction == KanjiQuizDirection.KANJI_TO_MEANING ->
                        tr("Correct · ${item.meaning}$readingSuffix", "Benar · ${item.meaning}$readingSuffix")

                    isCorrect == true ->
                        tr(
                            "Correct · ${item.primaryReading}$romajiSuffix · ${item.meaning}",
                            "Benar · ${item.primaryReading}$romajiSuffix · ${item.meaning}",
                        )

                    question.direction == KanjiQuizDirection.KANJI_TO_MEANING ->
                        tr("Correct: $correctAnswer$readingSuffix", "Benar: $correctAnswer$readingSuffix")

                    else ->
                        tr(
                            "Correct: $correctAnswer$romajiSuffix · ${item.meaning}",
                            "Benar: $correctAnswer$romajiSuffix · ${item.meaning}",
                        )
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

                    if (firstExample != null) {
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
                                FuriganaWordText(
                                    word = firstExample.word,
                                    reading = firstExample.reading,
                                    showFurigana = showFurigana,
                                    wordFontSize = 13.sp,
                                    readingFontSize = 9.5.sp,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${firstExample.meaning} · ${firstExample.romaji}",
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            AudioIconButton(
                                onClick = { onPlayAudio(firstExample.reading.ifBlank { firstExample.word }) },
                                accentColor = accentColor,
                                size = 30.dp,
                                iconSize = 15.dp,
                                contentDescription = tr(
                                    "Play example word ${firstExample.word}",
                                    "Putar contoh kata ${firstExample.word}",
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun KanjiQuizScreenPreview() {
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
    val sampleTarget = KanjiItemWithProgress(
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
            examples = listOf(KanjiExample("毎日", "まいにち", "mainichi", "Every day")),
            sortOrder = 0,
        ),
        status = ProgressStatus.LEARNING,
    )
    val sampleQuestion = KanjiQuizQuestion(
        target = sampleTarget,
        direction = KanjiQuizDirection.KANJI_TO_MEANING,
        options = listOf(
            KanjiQuizOption("n5_kanji_011", "Day / Sun", isCorrect = true),
            KanjiQuizOption("n5_kanji_012", "Month / Moon", isCorrect = false),
            KanjiQuizOption("n5_kanji_013", "Fire", isCorrect = false),
            KanjiQuizOption("n5_kanji_014", "Water", isCorrect = false),
        ),
    )

    OboeruTheme {
        KanjiQuizScreenContent(
            uiState = KanjiQuizUiState(
                isLoading = false,
                unit = sampleUnit,
                showFurigana = true,
                currentQuestion = sampleQuestion,
                selectedOptionId = "n5_kanji_011",
                completedCount = 3,
                totalCount = 10,
                correctCount = 2,
            ),
        )
    }
}

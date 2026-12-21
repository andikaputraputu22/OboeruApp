package com.acs.oboeruapp.features.jlpt.matome.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.audio.JapaneseSpeechPlayer
import com.acs.oboeruapp.core.designsystem.components.AudioHeroButton
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.AudioPillButton
import com.acs.oboeruapp.core.designsystem.components.FuriganaSentenceText
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.shouldDisplayFurigana
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizGenerator
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.matome.MatomeViewModel
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeMissedItem
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeQuestion
import com.acs.oboeruapp.features.jlpt.ui.components.JlptSessionProgressHeader
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.myjapanese.ui.components.jlptModuleAccent
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_star
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun MatomeSessionScreen(
    checkpointId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: MatomeViewModel = koinViewModel(
        key = "matome_checkpoint_$checkpointId",
        parameters = { parametersOf(checkpointId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speechPlayer: JapaneseSpeechPlayer = koinInject()
    val isSpeaking by speechPlayer.isSpeaking.collectAsStateWithLifecycle()

    DisposableEffect(speechPlayer) {
        onDispose {
            speechPlayer.stop()
        }
    }

    val currentQuestion = uiState.currentQuestion
    LaunchedEffect(currentQuestion?.id, uiState.isSessionComplete) {
        speechPlayer.stop()
        if (!uiState.isSessionComplete && currentQuestion is MatomeQuestion.Vocab) {
            if (currentQuestion.question.direction == VocabQuizDirection.AUDIO_TO_MEANING) {
                speechPlayer.speak(text = currentQuestion.question.target.item.word, slow = false)
            }
        }
    }

    MatomeSessionScreenContent(
        uiState = uiState,
        isSpeaking = isSpeaking,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = {
            speechPlayer.stop()
            onBackClick()
        },
        onToggleFurigana = viewModel::onToggleFurigana,
        onPlayAudio = { text, slow ->
            speechPlayer.speak(text = text, slow = slow)
        },
        onSelectOption = viewModel::onSelectOption,
        onNextQuestion = {
            speechPlayer.stop()
            viewModel.onNextQuestion()
        },
        onPracticeMissed = {
            speechPlayer.stop()
            viewModel.onPracticeMissed()
        },
        onRetryCheckpoint = {
            speechPlayer.stop()
            viewModel.onRetryCheckpoint()
        },
    )
}

@Composable
private fun MatomeSessionScreenContent(
    uiState: MatomeSessionUiState,
    isSpeaking: Boolean = false,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onPlayAudio: (String, Boolean) -> Unit = { _, _ -> },
    onSelectOption: (String) -> Unit = {},
    onNextQuestion: () -> Unit = {},
    onPracticeMissed: () -> Unit = {},
    onRetryCheckpoint: () -> Unit = {},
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

    val moduleType = uiState.checkpointSpec?.moduleType ?: JlptModuleType.VOCABULARY
    val moduleAccent = jlptModuleAccent(moduleType)
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.currentIndex, uiState.isSessionComplete) {
        listState.scrollToItem(0)
    }

    val topTitle = when {
        uiState.isSessionComplete -> tr("Matome Results", "Hasil Matome")
        uiState.isPracticeMissedSession -> tr("Practice Missed", "Latih yang Salah")
        else -> uiState.checkpointSpec?.shortTitle ?: "Matome"
    }

    val showStickyQuizFooter = !uiState.isLoading &&
        !uiState.isSessionComplete &&
        uiState.hasAnsweredCurrent
    val showStickySummaryFooter = !uiState.isLoading &&
        !uiState.isEmptyCheckpoint &&
        uiState.isSessionComplete
    val centerSummaryHero = showStickySummaryFooter && uiState.missedItems.isEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        JlptTopBar(
            title = topTitle,
            showFurigana = uiState.showFurigana,
            onBackClick = onBackClick,
            onToggleFurigana = onToggleFurigana,
            modifier = Modifier.padding(
                start = 16.dp,
                top = effectiveTopPadding + 8.dp,
                end = 16.dp,
                bottom = 8.dp,
            ),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 6.dp,
                end = 16.dp,
                bottom = if (showStickyQuizFooter || showStickySummaryFooter) 20.dp else effectiveBottomPadding + 28.dp,
            ),
            verticalArrangement = if (centerSummaryHero) {
                Arrangement.Center
            } else {
                Arrangement.spacedBy(12.dp)
            },
        ) {
            if (uiState.isEmptyCheckpoint) {
                item(key = "empty_checkpoint") {
                    MatomeEmptyCard(onBackClick = onBackClick)
                }
            } else if (uiState.isSessionComplete) {
                item(key = "summary_hero") {
                    MatomeSummaryHeroCard(
                        uiState = uiState,
                    )
                }

                if (uiState.missedItems.isNotEmpty()) {
                    item(key = "missed_header") {
                        Text(
                            text = tr("REVIEW MISSED (${uiState.missedItems.size})", "ULAS YANG SALAH (${uiState.missedItems.size})"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                        )
                    }

                    itemsIndexed(
                        items = uiState.missedItems,
                        key = { idx, item -> "missed_${idx}_${item.question.id}" },
                    ) { _, missed ->
                        MatomeMissedItemCard(item = missed)
                    }
                }
            } else {
                val activeQuestion = uiState.currentQuestion
                if (activeQuestion != null) {
                    item(key = "progress_header") {
                        val animatedProgress by animateFloatAsState(
                            targetValue = uiState.progressFraction,
                            label = "matome_quiz_progress",
                        )
                        val language = LocalAppLanguage.current
                        val rangeTag = uiState.checkpointSpec?.localizedUnitRangeLabel(language)?.uppercase()
                        val badge = activeQuestion.localizedModeBadge(language)
                        val modeLabel = if (rangeTag != null && !uiState.isPracticeMissedSession) {
                            "$badge · $rangeTag"
                        } else {
                            badge
                        }
                        JlptSessionProgressHeader(
                            modeLabel = modeLabel,
                            counterText = "${uiState.currentIndex + 1} / ${uiState.totalQuestions}",
                            badgeAccent = moduleAccent,
                            animatedProgress = animatedProgress,
                        )
                    }

                    item(key = "prompt_${activeQuestion.id}") {
                        MatomeQuestionPromptCard(
                            question = activeQuestion,
                            hasAnswered = uiState.hasAnsweredCurrent,
                            showFurigana = uiState.showFurigana,
                            isSpeaking = isSpeaking,
                            accentColor = moduleAccent,
                            onPlayAudio = onPlayAudio,
                        )
                    }

                    val optionSpecs = buildOptionSpecs(activeQuestion)
                    itemsIndexed(
                        items = optionSpecs,
                        key = { idx, opt -> "${activeQuestion.id}_opt_${idx}_${opt.id}" },
                    ) { idx, option ->
                        MatomeOptionRowCard(
                            optionIndex = idx,
                            option = option,
                            showFurigana = uiState.showFurigana,
                            selectedOptionId = uiState.selectedOptionId,
                            onClick = { onSelectOption(option.id) },
                        )
                    }
                }
            }
        }

        if (showStickyQuizFooter) {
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
                MatomePrimaryPillButton(
                    label = if (uiState.isLastQuestion) {
                        tr("View Summary", "Lihat Ringkasan")
                    } else {
                        tr("Continue", "Lanjut")
                    },
                    onClick = onNextQuestion,
                )
            }
        } else if (showStickySummaryFooter) {
            HorizontalDivider(color = colors.divider)
            MatomeSummaryActions(
                missedCount = uiState.missedItems.size,
                onPracticeMissed = onPracticeMissed,
                onRetryCheckpoint = onRetryCheckpoint,
                onBackClick = onBackClick,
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
        }
    }
}

private data class MatomeOptionDisplay(
    val id: String,
    val primaryLabel: String,
    val reading: String? = null,
    val secondaryLabel: String? = null,
    val isCorrect: Boolean,
)

private fun buildOptionSpecs(question: MatomeQuestion): List<MatomeOptionDisplay> = when (question) {
    is MatomeQuestion.Vocab -> question.question.options.map { opt ->
        MatomeOptionDisplay(
            id = opt.itemId,
            primaryLabel = opt.primaryLabel,
            reading = opt.reading,
            isCorrect = opt.isCorrect,
        )
    }

    is MatomeQuestion.Kanji -> question.question.options.map { opt ->
        MatomeOptionDisplay(
            id = opt.itemId,
            primaryLabel = opt.primaryLabel,
            secondaryLabel = opt.secondaryLabel,
            isCorrect = opt.isCorrect,
        )
    }

    is MatomeQuestion.Grammar -> question.question.options.map { opt ->
        MatomeOptionDisplay(
            id = opt.optionId,
            primaryLabel = opt.label,
            isCorrect = opt.isCorrect,
        )
    }
}

@Composable
private fun MatomeQuestionPromptCard(
    question: MatomeQuestion,
    hasAnswered: Boolean,
    showFurigana: Boolean,
    isSpeaking: Boolean,
    accentColor: Color,
    onPlayAudio: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (question) {
            is MatomeQuestion.Vocab -> {
                val item = question.question.target.item
                when (question.question.direction) {
                    VocabQuizDirection.JP_TO_MEANING -> {
                        FuriganaWordText(
                            word = item.word,
                            reading = item.reading,
                            showFurigana = showFurigana,
                            wordFontSize = 30.sp,
                            readingFontSize = 13.sp,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(10.dp))
                        AudioPillButton(
                            label = tr("Listen", "Dengarkan"),
                            onClick = { onPlayAudio(item.word, false) },
                            accentColor = accentColor,
                        )
                        if (hasAnswered) {
                            Spacer(Modifier.height(14.dp))
                            PostAnswerBox(
                                primaryLine = "${item.romaji} · ${item.meaning}",
                                secondaryLine = item.exampleJp?.let { jp ->
                                    val exRomaji = item.exampleRomaji?.takeIf { it.isNotBlank() }
                                    val exEn = item.exampleEn?.takeIf { it.isNotBlank() }
                                    listOfNotNull(jp, exRomaji, exEn).joinToString("\n")
                                },
                                accentColor = accentColor,
                            )
                        }
                    }

                    VocabQuizDirection.MEANING_TO_JP -> {
                        Text(
                            text = item.partOfSpeech.uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = accentColor,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.meaning,
                            fontSize = 24.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (hasAnswered) {
                            Spacer(Modifier.height(14.dp))
                            val readingPart = if (shouldDisplayFurigana(item.word, item.reading, true)) {
                                " (${item.reading})"
                            } else {
                                ""
                            }
                            PostAnswerBox(
                                primaryLine = "${item.word}$readingPart · ${item.romaji}",
                                secondaryLine = item.exampleJp?.let { jp ->
                                    listOfNotNull(
                                        jp,
                                        item.exampleRomaji?.takeIf { it.isNotBlank() },
                                        item.exampleEn?.takeIf { it.isNotBlank() },
                                    ).joinToString("\n")
                                },
                                accentColor = accentColor,
                                onPlayAudio = { onPlayAudio(item.word, false) },
                            )
                        }
                    }

                    VocabQuizDirection.AUDIO_TO_MEANING -> {
                        AudioHeroButton(
                            isSpeaking = isSpeaking,
                            accentColor = accentColor,
                            onClick = { onPlayAudio(item.word, false) },
                        )
                        Spacer(Modifier.height(10.dp))
                        AudioPillButton(
                            label = tr("Slow", "Pelan"),
                            onClick = { onPlayAudio(item.word, true) },
                            accentColor = accentColor,
                            neutralStyle = true,
                        )
                        if (hasAnswered) {
                            Spacer(Modifier.height(14.dp))
                            val readingPart = if (shouldDisplayFurigana(item.word, item.reading, true)) {
                                " (${item.reading})"
                            } else {
                                ""
                            }
                            PostAnswerBox(
                                primaryLine = "${item.word}$readingPart · ${item.romaji}",
                                secondaryLine = item.meaning,
                                accentColor = accentColor,
                            )
                        }
                    }
                }
            }

            is MatomeQuestion.Kanji -> {
                val item = question.question.target.item
                val promptHint = when (question.question.direction) {
                    KanjiQuizDirection.KANJI_TO_MEANING -> tr("Choose the English meaning", "Pilih artinya")
                    KanjiQuizDirection.KANJI_TO_READING -> tr("Choose the Japanese reading", "Pilih cara bacanya")
                }
                Text(
                    text = promptHint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = item.character,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (hasAnswered) {
                    Spacer(Modifier.height(14.dp))
                    val primaryRomaji = KanaRomajiConverter.toRomaji(item.primaryReading)
                    val romajiSuffix = if (primaryRomaji.isNotBlank()) " ($primaryRomaji)" else ""
                    val spoken = item.primarySpokenReading
                    PostAnswerBox(
                        primaryLine = "${item.meaning} · ${item.primaryReading}$romajiSuffix",
                        secondaryLine = item.examples.firstOrNull()?.let { ex ->
                            "${ex.word} (${ex.reading}) — ${ex.meaning}"
                        },
                        accentColor = accentColor,
                        onPlayAudio = spoken.takeIf { it.isNotBlank() }?.let { text ->
                            { onPlayAudio(text, false) }
                        },
                    )
                }
            }

            is MatomeQuestion.Grammar -> {
                val gq = question.question
                val item = gq.target.item
                when (gq.mode) {
                    GrammarQuizMode.FILL_BLANK -> {
                        val prompt = gq.clozePrompt
                        if (prompt != null) {
                            val displayJp = if (hasAnswered) {
                                GrammarQuizGenerator.filledSentenceJp(prompt)
                            } else {
                                prompt.sentenceJp
                            }
                            val displayReading = if (hasAnswered) {
                                GrammarQuizGenerator.filledSentenceReading(prompt)
                            } else {
                                prompt.sentenceReading
                            }
                            FuriganaSentenceText(
                                text = displayJp,
                                reading = displayReading,
                                showFurigana = showFurigana,
                                fontSize = 19.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                furiganaFontSize = 10.sp,
                                horizontalArrangement = Arrangement.Center,
                                verticalSpacing = 4.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = prompt.sentenceEn,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            if (hasAnswered) {
                                Spacer(Modifier.height(14.dp))
                                PostAnswerBox(
                                    primaryLine = GrammarQuizGenerator.filledSentenceRomaji(prompt),
                                    secondaryLine = "${item.pattern} · ${item.shortMeaning}",
                                    accentColor = accentColor,
                                    onPlayAudio = {
                                        onPlayAudio(GrammarQuizGenerator.filledSentenceJp(prompt), false)
                                    },
                                )
                            }
                        }
                    }

                    GrammarQuizMode.MEANING_TO_PATTERN -> {
                        Text(
                            text = tr("Pick the matching pattern", "Pilih pola yang sesuai"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = item.shortMeaning,
                            fontSize = 21.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (item.title.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.title,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (hasAnswered) {
                            Spacer(Modifier.height(14.dp))
                            val firstEx = item.examples.firstOrNull()
                            PostAnswerBox(
                                primaryLine = "${item.pattern} · ${item.formation}",
                                secondaryLine = firstEx?.let { ex ->
                                    listOfNotNull(
                                        ex.jp,
                                        ex.romaji.takeIf { it.isNotBlank() },
                                        ex.en.takeIf { it.isNotBlank() },
                                    ).joinToString("\n")
                                },
                                accentColor = accentColor,
                                onPlayAudio = firstEx?.let { ex ->
                                    { onPlayAudio(ex.jp, false) }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostAnswerBox(
    primaryLine: String,
    secondaryLine: String?,
    accentColor: Color,
    onPlayAudio: (() -> Unit)? = null,
) {
    val colors = OboeruTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.subtleFill)
            .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = primaryLine,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
            )
            if (!secondaryLine.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = secondaryLine,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onPlayAudio != null) {
            Spacer(Modifier.width(8.dp))
            AudioIconButton(
                onClick = onPlayAudio,
                accentColor = accentColor,
                size = 32.dp,
                iconSize = 15.dp,
            )
        }
    }
}

@Composable
private fun MatomeOptionRowCard(
    optionIndex: Int,
    option: MatomeOptionDisplay,
    showFurigana: Boolean,
    selectedOptionId: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val isAnswered = selectedOptionId != null
    val isSelected = selectedOptionId == option.id
    val letter = when (optionIndex) {
        0 -> "A"
        1 -> "B"
        2 -> "C"
        else -> "D"
    }

    val containerBg = when {
        isAnswered && option.isCorrect -> colors.emerald.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
        isAnswered && isSelected && !option.isCorrect -> colors.softRed.copy(alpha = if (colors.isDark) 0.18f else 0.11f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isAnswered && option.isCorrect -> colors.emerald.copy(alpha = 0.55f)
        isAnswered && isSelected && !option.isCorrect -> colors.softRed.copy(alpha = 0.55f)
        else -> colors.cardBorder
    }
    val badgeBg = when {
        isAnswered && option.isCorrect -> colors.emerald
        isAnswered && isSelected && !option.isCorrect -> colors.softRed
        else -> colors.subtleFill
    }
    val badgeText = when {
        isAnswered && (option.isCorrect || isSelected) -> MaterialTheme.colorScheme.surface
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
            if (isAnswered && option.isCorrect) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = "Correct",
                    tint = badgeText,
                    modifier = Modifier.size(15.dp),
                )
            } else if (isAnswered && isSelected) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_close),
                    contentDescription = "Incorrect",
                    tint = badgeText,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                Text(
                    text = letter,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeText,
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            FuriganaSentenceText(
                text = option.primaryLabel,
                reading = option.reading.orEmpty(),
                showFurigana = showFurigana,
                fontSize = 15.5.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                furiganaFontSize = 9.5.sp,
                verticalSpacing = 3.dp,
            )
            val secondary = option.secondaryLabel
            if (!secondary.isNullOrBlank()) {
                Text(
                    text = secondary,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MatomeSummaryHeroCard(
    uiState: MatomeSessionUiState,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val passed = uiState.passed
    val heroAccent = if (passed) colors.emerald else colors.amber
    val shape = RoundedCornerShape(24.dp)
    val spec = uiState.checkpointSpec

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(heroAccent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(if (passed) Res.drawable.ic_check else Res.drawable.ic_star),
                contentDescription = null,
                tint = heroAccent,
                modifier = Modifier.size(24.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        if (uiState.isNewBest && !uiState.isPracticeMissedSession) {
            Text(
                text = tr("New best score", "Skor terbaik baru"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.amber,
            )
            Spacer(Modifier.height(4.dp))
        }

        Text(
            text = when {
                uiState.isPracticeMissedSession -> tr("Practice Complete!", "Latihan Selesai!")
                passed -> tr("Checkpoint Passed!", "Pos Lulus!")
                else -> tr("Keep Practicing!", "Terus Berlatih!")
            },
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(6.dp))

        val subtitle = when {
            uiState.isPracticeMissedSession ->
                tr(
                    "Missed items review · ${spec?.unitRangeLabel ?: "Matome"}",
                    "Ulas item salah · ${spec?.unitRangeLabel ?: "Matome"}",
                )

            passed ->
                "${spec?.shortTitle ?: "Matome"} · ${spec?.unitRangeLabel ?: ""}"

            else ->
                tr(
                    "Score ${uiState.passThresholdPercent}%+ to pass ${spec?.shortTitle ?: "this checkpoint"}",
                    "Raih ${uiState.passThresholdPercent}%+ untuk lulus ${spec?.shortTitle ?: "pos ini"}",
                )
        }
        Text(
            text = subtitle,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(heroAccent.copy(alpha = 0.14f))
                .border(1.dp, heroAccent.copy(alpha = 0.28f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 5.dp),
        ) {
            Text(
                text = tr("${uiState.accuracyPercent}% accuracy", "${uiState.accuracyPercent}% akurasi"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = heroAccent,
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MatomeStatTile(
                label = tr("Correct", "Benar"),
                value = uiState.correctCount.toString(),
                accentColor = colors.emerald,
                modifier = Modifier.weight(1f),
            )
            MatomeStatTile(
                label = tr("Missed", "Salah"),
                value = uiState.wrongCount.toString(),
                accentColor = colors.softRed,
                modifier = Modifier.weight(1f),
            )
        }

        val savedBest = uiState.savedBestResult
        if (savedBest != null && !uiState.isPracticeMissedSession) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = tr(
                    "All-time best: ${savedBest.bestPercent}% (${savedBest.bestScore}/${savedBest.totalQuestions}) · ${savedBest.attemptCount} ${if (savedBest.attemptCount == 1) "attempt" else "attempts"}",
                    "Rekor terbaik: ${savedBest.bestPercent}% (${savedBest.bestScore}/${savedBest.totalQuestions}) · ${savedBest.attemptCount} percobaan",
                ),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun MatomeStatTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.subtleFill)
            .border(1.dp, colors.cardBorderSubtle, shape)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MatomeMissedItemCard(
    item: MatomeMissedItem,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = item.promptSummary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = tr("Answer: ${item.correctLabel}", "Jawaban: ${item.correctLabel}"),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.emerald,
        )
        if (!item.romajiHint.isNullOrBlank()) {
            Text(
                text = item.romajiHint,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.amber,
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = tr("You picked: ${item.chosenLabel}", "Pilihanmu: ${item.chosenLabel}"),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.softRed.copy(alpha = 0.90f),
        )
    }
}

@Composable
private fun MatomeSummaryActions(
    missedCount: Int,
    onPracticeMissed: () -> Unit,
    onRetryCheckpoint: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (missedCount > 0) {
            MatomePrimaryPillButton(
                label = tr("Practice Missed ($missedCount)", "Latih yang Salah ($missedCount)"),
                onClick = onPracticeMissed,
            )
            MatomeSecondaryPillButton(
                label = tr("New Mixed Set", "Set Campuran Baru"),
                onClick = onRetryCheckpoint,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Back to Units", "Kembali ke Unit"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            MatomePrimaryPillButton(
                label = tr("New Mixed Set", "Set Campuran Baru"),
                onClick = onRetryCheckpoint,
            )
            MatomeSecondaryPillButton(
                label = tr("Back to Units", "Kembali ke Unit"),
                onClick = onBackClick,
            )
        }
    }
}

@Composable
private fun MatomePrimaryPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.ctaBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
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
private fun MatomeSecondaryPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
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
private fun MatomeEmptyCard(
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
            text = tr("Checkpoint unavailable", "Pos tidak tersedia"),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                "Could not load questions for this Matome checkpoint. Please return to Units.",
                "Gagal memuat soal untuk pos Matome ini. Silakan kembali ke daftar Unit.",
            ),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        MatomeSecondaryPillButton(
            label = tr("Back to Units", "Kembali ke Unit"),
            onClick = onBackClick,
        )
    }
}

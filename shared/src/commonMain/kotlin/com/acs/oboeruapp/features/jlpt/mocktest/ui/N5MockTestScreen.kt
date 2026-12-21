package com.acs.oboeruapp.features.jlpt.mocktest.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.grammar.quiz.GrammarQuizMode
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizDirection
import com.acs.oboeruapp.features.jlpt.mocktest.N5MockTestViewModel
import com.acs.oboeruapp.features.jlpt.mocktest.domain.N5MockTestScorer
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestMode
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestQuestion
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestReport
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestReviewItem
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSection
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSkill
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.MockTestSkillScore
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_back
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_grammar
import oboeruapp.shared.generated.resources.ic_kanji
import oboeruapp.shared.generated.resources.ic_star
import oboeruapp.shared.generated.resources.ic_timer
import oboeruapp.shared.generated.resources.ic_vocabulary
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun N5MockTestScreen(
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    viewModel: N5MockTestViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speechPlayer: JapaneseSpeechPlayer = koinInject()
    val isSpeaking by speechPlayer.isSpeaking.collectAsStateWithLifecycle()
    var showLeaveExamDialog by remember { mutableStateOf(false) }

    DisposableEffect(speechPlayer) {
        onDispose {
            speechPlayer.stop()
        }
    }

    val currentQuestion = uiState.currentQuestion
    LaunchedEffect(currentQuestion?.id, uiState.phase) {
        speechPlayer.stop()
        if (uiState.phase == MockTestPhase.IN_PROGRESS && currentQuestion is MockTestQuestion.Vocab) {
            if (currentQuestion.question.direction == VocabQuizDirection.AUDIO_TO_MEANING) {
                speechPlayer.speak(text = currentQuestion.question.target.item.word, slow = false)
            }
        }
    }

    val handleBackNavigation = {
        val isMidExam = uiState.phase == MockTestPhase.IN_PROGRESS ||
            uiState.phase == MockTestPhase.SECTION_INTRO
        if (isMidExam && uiState.questions.isNotEmpty()) {
            showLeaveExamDialog = true
        } else {
            speechPlayer.stop()
            onBackClick()
        }
    }

    N5MockTestScreenContent(
        uiState = uiState,
        isSpeaking = isSpeaking,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = handleBackNavigation,
        onSelectMode = viewModel::onSelectMode,
        onStartExam = {
            speechPlayer.stop()
            viewModel.onStartExam()
        },
        onBeginCurrentSection = {
            speechPlayer.stop()
            viewModel.onBeginCurrentSection()
        },
        onSelectOption = viewModel::onSelectOption,
        onPreviousQuestion = {
            speechPlayer.stop()
            viewModel.onPreviousQuestion()
        },
        onNextOrSubmit = {
            speechPlayer.stop()
            viewModel.onNextOrSubmit()
        },
        onTogglePassageExpanded = viewModel::onTogglePassageExpanded,
        onPlayAudio = { text ->
            speechPlayer.speak(text = text, slow = false)
        },
        onToggleReviewExpanded = viewModel::onToggleReviewExpanded,
        onSelectReviewFilter = viewModel::onSelectReviewFilter,
        onRetakeMockTest = {
            speechPlayer.stop()
            viewModel.onRetakeMockTest()
        },
        onFinishAndExit = {
            speechPlayer.stop()
            onBackClick()
        },
    )

    if (showLeaveExamDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveExamDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = tr("Leave Mock Exam?", "Keluar dari Ujian?"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = tr(
                        "Your current exam answers will not be saved if you exit now.",
                        "Jawaban ujianmu saat ini tidak akan tersimpan jika keluar sekarang.",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveExamDialog = false
                        speechPlayer.stop()
                        onBackClick()
                    },
                ) {
                    Text(
                        text = tr("Leave Exam", "Keluar Ujian"),
                        fontWeight = FontWeight.SemiBold,
                        color = OboeruTheme.colors.softRed,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveExamDialog = false }) {
                    Text(
                        text = tr("Stay", "Lanjutkan"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
        )
    }
}

@Composable
private fun N5MockTestScreenContent(
    uiState: N5MockTestUiState,
    isSpeaking: Boolean,
    topBarPadding: Dp,
    bottomBarPadding: Dp,
    onBackClick: () -> Unit,
    onSelectMode: (MockTestMode) -> Unit,
    onStartExam: () -> Unit,
    onBeginCurrentSection: () -> Unit,
    onSelectOption: (String) -> Unit,
    onPreviousQuestion: () -> Unit,
    onNextOrSubmit: () -> Unit,
    onTogglePassageExpanded: () -> Unit,
    onPlayAudio: (String) -> Unit,
    onToggleReviewExpanded: () -> Unit,
    onSelectReviewFilter: (MockTestReviewFilter) -> Unit,
    onRetakeMockTest: () -> Unit,
    onFinishAndExit: () -> Unit,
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
    LaunchedEffect(uiState.phase, uiState.currentIndex) {
        listState.scrollToItem(0)
    }

    val topTitle = when (uiState.phase) {
        MockTestPhase.SETUP -> tr("N5 Mini Mock", "Ujian Mini N5")
        MockTestPhase.SECTION_INTRO -> uiState.currentSection?.let {
            tr("Section ${it.sectionNumber}", "Bagian ${it.sectionNumber}")
        } ?: tr("Mock Exam", "Simulasi Ujian")
        MockTestPhase.IN_PROGRESS -> tr("N5 Mock Exam", "Ujian Simulasi N5")
        MockTestPhase.REPORT -> tr("Exam Report", "Laporan Ujian")
    }

    val showStickyFooter = !uiState.isLoading && !uiState.isEmptyExam

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (uiState.isLoading) {
            MockTestHeaderRow(
                title = topTitle,
                onBackClick = onBackClick,
                modifier = Modifier.padding(
                    start = 16.dp,
                    top = effectiveTopPadding + 8.dp,
                    end = 16.dp,
                    bottom = 8.dp,
                ),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tr("Preparing your N5 Mini Mock...", "Menyiapkan Ujian Mini N5..."),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = effectiveTopPadding + 8.dp,
                    end = 16.dp,
                    bottom = if (showStickyFooter) 20.dp else effectiveBottomPadding + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "top_bar") {
                    MockTestHeaderRow(
                        title = topTitle,
                        onBackClick = onBackClick,
                    )
                }

                if (uiState.isEmptyExam) {
                    item(key = "empty_exam") {
                        MockTestEmptyCard(onBackClick = onFinishAndExit)
                    }
                } else {
                    when (uiState.phase) {
                        MockTestPhase.SETUP -> {
                            item(key = "setup_hero") {
                                MockTestSetupHeroCard(uiState = uiState)
                            }
                            item(key = "setup_mode") {
                                MockTestModeSelectorCard(
                                    selectedMode = uiState.selectedMode,
                                    onSelectMode = onSelectMode,
                                )
                            }
                            item(key = "setup_blueprint") {
                                MockTestBlueprintCard()
                            }
                        }

                        MockTestPhase.SECTION_INTRO -> {
                            val section = uiState.currentSection
                            if (section != null) {
                                item(key = "section_intro_${section.name}") {
                                    MockTestSectionIntroCard(
                                        section = section,
                                        questionCount = uiState.currentSectionQuestionCount,
                                        rangeLabel = uiState.currentSectionRangeLabel,
                                        selectedMode = uiState.selectedMode,
                                        remainingSec = uiState.remainingSec,
                                        modifier = Modifier.padding(top = 24.dp),
                                    )
                                }
                            }
                        }

                        MockTestPhase.IN_PROGRESS -> {
                            val activeQuestion = uiState.currentQuestion
                            if (activeQuestion != null) {
                                item(key = "exam_progress_header") {
                                    MockTestProgressHeader(
                                        question = activeQuestion,
                                        currentIndex = uiState.currentIndex,
                                        totalQuestions = uiState.totalQuestions,
                                        progressFraction = uiState.progressFraction,
                                        selectedMode = uiState.selectedMode,
                                        remainingSec = uiState.remainingSec,
                                        isLowTime = uiState.isLowTime,
                                    )
                                }

                                if (activeQuestion is MockTestQuestion.Reading) {
                                    item(key = "reading_passage_${activeQuestion.passage.id}") {
                                        MockTestPassageReferenceCard(
                                            passage = activeQuestion.passage,
                                            passageIndex = activeQuestion.passageIndex,
                                            isExpanded = uiState.isPassageExpanded,
                                            showFurigana = uiState.showFurigana,
                                            onToggleExpanded = onTogglePassageExpanded,
                                            onPlayAudio = onPlayAudio,
                                        )
                                    }
                                }

                                item(key = "prompt_${activeQuestion.id}") {
                                    MockTestQuestionPromptCard(
                                        question = activeQuestion,
                                        showFurigana = uiState.showFurigana,
                                        isSpeaking = isSpeaking,
                                        onPlayAudio = onPlayAudio,
                                    )
                                }

                                val optionSpecs = buildMockOptionSpecs(activeQuestion)
                                itemsIndexed(
                                    items = optionSpecs,
                                    key = { idx, opt -> "${activeQuestion.id}_opt_${idx}_${opt.id}" },
                                ) { idx, option ->
                                    val sectionAccent = mockSkillAccent(activeQuestion.skill)
                                    MockTestOptionRowCard(
                                        optionIndex = idx,
                                        option = option,
                                        showFurigana = uiState.showFurigana,
                                        isSelected = uiState.currentSelectedOptionId == option.id,
                                        accentColor = sectionAccent,
                                        onClick = { onSelectOption(option.id) },
                                    )
                                }
                            }
                        }

                        MockTestPhase.REPORT -> {
                            val report = uiState.report
                            if (report != null) {
                                item(key = "report_hero") {
                                    MockTestReportHeroCard(
                                        report = report,
                                        bestPercent = uiState.savedBestResult?.bestPercent,
                                    )
                                }

                                item(key = "report_skill_breakdown") {
                                    MockTestSkillBreakdownCard(skillScores = report.skillScores)
                                }

                                item(key = "report_review_header") {
                                    MockTestReviewToggleCard(
                                        report = report,
                                        isExpanded = uiState.isReviewExpanded,
                                        selectedFilter = uiState.reviewFilter,
                                        onToggleExpanded = onToggleReviewExpanded,
                                        onSelectFilter = onSelectReviewFilter,
                                    )
                                }

                                if (uiState.isReviewExpanded) {
                                    val itemsToReview = uiState.filteredReviewItems
                                    if (itemsToReview.isEmpty()) {
                                        item(key = "review_empty_missed") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
                                                    .padding(18.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = tr(
                                                        "Zero missed questions — spotless exam!",
                                                        "Tidak ada jawaban salah — nilai sempurna!",
                                                    ),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.emerald,
                                                )
                                            }
                                        }
                                    } else {
                                        itemsIndexed(
                                            items = itemsToReview,
                                            key = { idx, item -> "rev_${idx}_${item.question.id}" },
                                        ) { _, reviewItem ->
                                            MockTestReviewAnswerCard(item = reviewItem)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showStickyFooter) {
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
                when (uiState.phase) {
                    MockTestPhase.SETUP -> {
                        MockTestPrimaryPillButton(
                            label = tr("Start Mock Test", "Mulai Simulasi Ujian"),
                            onClick = onStartExam,
                        )
                    }

                    MockTestPhase.SECTION_INTRO -> {
                        val secNum = uiState.currentSection?.sectionNumber ?: 1
                        MockTestPrimaryPillButton(
                            label = tr("Begin Section $secNum", "Mulai Bagian $secNum"),
                            onClick = onBeginCurrentSection,
                        )
                    }

                    MockTestPhase.IN_PROGRESS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (uiState.currentIndex > 0) {
                                MockTestSecondaryPillButton(
                                    label = tr("Previous", "Sebelumnya"),
                                    onClick = onPreviousQuestion,
                                    modifier = Modifier.weight(0.36f),
                                )
                            }
                            MockTestPrimaryPillButton(
                                label = if (uiState.isLastQuestion) {
                                    tr("Submit Exam", "Kumpulkan Ujian")
                                } else {
                                    tr("Next", "Berikutnya")
                                },
                                enabled = uiState.hasSelectedCurrent,
                                onClick = onNextOrSubmit,
                                modifier = Modifier.weight(if (uiState.currentIndex > 0) 0.64f else 1f),
                            )
                        }
                    }

                    MockTestPhase.REPORT -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MockTestPrimaryPillButton(
                                label = tr("Retake Mock Test", "Ulangi Simulasi Ujian"),
                                onClick = onRetakeMockTest,
                            )
                            MockTestSecondaryPillButton(
                                label = tr("Back to N5 Hub", "Kembali ke Hub N5"),
                                onClick = onFinishAndExit,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MockTestHeaderRow(
    title: String,
    onBackClick: () -> Unit,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 48.dp),
        )
    }
}

@Composable
private fun MockTestSetupHeroCard(
    uiState: N5MockTestUiState,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val best = uiState.savedBestResult
    val hasPassed = best?.passed == true
    val accent = if (hasPassed) colors.emerald else MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(if (hasPassed) Res.drawable.ic_check else Res.drawable.ic_star),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }

            if (best != null) {
                Text(
                    text = if (hasPassed) {
                        tr("Passed · Best ${best.bestPercent}%", "Lulus · Terbaik ${best.bestPercent}%")
                    } else {
                        tr("Best ${best.bestPercent}%", "Terbaik ${best.bestPercent}%")
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "JLPT N5",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = accent,
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = tr("N5 Mini Mock Test", "Simulasi Ujian Mini N5"),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = tr(
                "Test your readiness across all 4 N5 modules in one realistic exam. Answers are graded together at the end — no spoilers along the way.",
                "Uji kesiapanmu di seluruh 4 modul N5 dalam satu ujian realistis. Jawaban dinilai sekaligus di akhir tanpa bocoran di tengah jalan.",
            ),
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SetupStatChip(
                label = tr("${N5MockTestSpec.TARGET_TOTAL_QUESTIONS} Questions", "${N5MockTestSpec.TARGET_TOTAL_QUESTIONS} Soal"),
                modifier = Modifier.weight(1f),
            )
            SetupStatChip(
                label = tr("Pass ≥ ${N5MockTestSpec.PASS_THRESHOLD_PERCENT}%", "Lulus ≥ ${N5MockTestSpec.PASS_THRESHOLD_PERCENT}%"),
                modifier = Modifier.weight(1f),
            )
            SetupStatChip(
                label = tr("3 Sections", "3 Bagian"),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SetupStatChip(
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.subtleFill)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MockTestModeSelectorCard(
    selectedMode: MockTestMode,
    onSelectMode: (MockTestMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val options = listOf(
        MockTestMode.TIMED to tr("Timed · 15 min", "Berbatas · 15 mnt"),
        MockTestMode.UNTIMED to tr("Untimed", "Tanpa Waktu"),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(16.dp),
    ) {
        Text(
            text = tr("EXAM MODE", "MODE UJIAN"),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))

        OboeruSegmentedSwitcher(
            options = options,
            selectedOption = selectedMode,
            onOptionSelected = onSelectMode,
            containerColor = colors.subtleFill,
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = when (selectedMode) {
                MockTestMode.TIMED -> tr(
                    "15-minute gentle countdown pauses between sections and auto-submits when time runs out.",
                    "Hitung mundur 15 menit yang jeda antar bagian dan otomatis mengumpulkan ujian saat waktu habis.",
                )
                MockTestMode.UNTIMED -> tr(
                    "Practice at your own pace with no countdown pressure — elapsed time is still recorded.",
                    "Berlatih sesuai ritmemu tanpa tekanan batas waktu — durasi pengerjaan tetap dicatat.",
                )
            },
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MockTestBlueprintCard(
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = tr("EXAM BLUEPRINT", "STRUKTUR UJIAN"),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        BlueprintSectionRow(
            icon = Res.drawable.ic_vocabulary,
            accentColor = colors.sky,
            title = tr("Section 1 · Language Knowledge", "Bagian 1 · Pengetahuan Bahasa"),
            detail = tr(
                "${N5MockTestSpec.VOCAB_QUESTION_COUNT} Vocabulary + ${N5MockTestSpec.KANJI_QUESTION_COUNT} Kanji questions",
                "${N5MockTestSpec.VOCAB_QUESTION_COUNT} soal Kosakata + ${N5MockTestSpec.KANJI_QUESTION_COUNT} soal Kanji",
            ),
        )

        HorizontalDivider(color = colors.cardBorderSubtle)

        BlueprintSectionRow(
            icon = Res.drawable.ic_grammar,
            accentColor = colors.emerald,
            title = tr("Section 2 · Grammar", "Bagian 2 · Tata Bahasa"),
            detail = tr(
                "${N5MockTestSpec.GRAMMAR_QUESTION_COUNT} Cloze & pattern questions",
                "${N5MockTestSpec.GRAMMAR_QUESTION_COUNT} soal melengkapi kalimat & pola",
            ),
        )

        HorizontalDivider(color = colors.cardBorderSubtle)

        BlueprintSectionRow(
            icon = Res.drawable.ic_book,
            accentColor = colors.amber,
            title = tr("Section 3 · Reading Comprehension", "Bagian 3 · Pemahaman Bacaan"),
            detail = tr(
                "${N5MockTestSpec.READING_PASSAGE_COUNT} short passages · ${N5MockTestSpec.READING_PASSAGE_COUNT * N5MockTestSpec.READING_QUESTIONS_PER_PASSAGE} questions",
                "${N5MockTestSpec.READING_PASSAGE_COUNT} bacaan pendek · ${N5MockTestSpec.READING_PASSAGE_COUNT * N5MockTestSpec.READING_QUESTIONS_PER_PASSAGE} soal",
            ),
        )
    }
}

@Composable
private fun BlueprintSectionRow(
    icon: DrawableResource,
    accentColor: Color,
    title: String,
    detail: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(icon),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MockTestSectionIntroCard(
    section: MockTestSection,
    questionCount: Int,
    rangeLabel: String,
    selectedMode: MockTestMode,
    remainingSec: Int,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = mockSectionAccent(section)
    val icon = mockSectionIcon(section)
    val shape = RoundedCornerShape(26.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(icon),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                text = tr("SECTION ${section.sectionNumber}", "BAGIAN ${section.sectionNumber}"),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = accent,
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = section.jpTitle,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent,
        )

        Spacer(Modifier.height(4.dp))

        val sectionTitle = when (section) {
            MockTestSection.LANGUAGE_KNOWLEDGE -> tr("Language Knowledge", "Pengetahuan Bahasa")
            MockTestSection.GRAMMAR -> tr("Grammar", "Tata Bahasa")
            MockTestSection.READING -> tr("Reading Comprehension", "Pemahaman Bacaan")
        }
        val sectionSubtitle = when (section) {
            MockTestSection.LANGUAGE_KNOWLEDGE -> tr("Vocabulary & Kanji", "Kosakata & Kanji")
            MockTestSection.GRAMMAR -> tr("Sentence patterns & cloze", "Pola kalimat & isian")
            MockTestSection.READING -> tr("Short passages & comprehension", "Bacaan pendek & pemahaman")
        }

        Text(
            text = sectionTitle,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = sectionSubtitle,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(18.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val qLabel = if (questionCount == 1) {
                tr("1 question", "1 soal")
            } else {
                tr("$questionCount questions", "$questionCount soal")
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleFill)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (rangeLabel.isNotBlank()) "$qLabel · $rangeLabel" else qLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (selectedMode == MockTestMode.TIMED) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.subtleFill)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_timer),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = N5MockTestScorer.formatDuration(remainingSec),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun MockTestProgressHeader(
    question: MockTestQuestion,
    currentIndex: Int,
    totalQuestions: Int,
    progressFraction: Float,
    selectedMode: MockTestMode,
    remainingSec: Int,
    isLowTime: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = mockSkillAccent(question.skill)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        label = "mock_test_progress",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val language = LocalAppLanguage.current
            Text(
                text = "S${question.section.sectionNumber} · ${question.localizedModeBadge(language)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (selectedMode == MockTestMode.TIMED) {
                    val timerColor = if (isLowTime) colors.softRed else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isLowTime) colors.softRed.copy(alpha = 0.14f) else colors.subtleFill,
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_timer),
                            contentDescription = tr("Remaining time", "Sisa waktu"),
                            tint = timerColor,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = N5MockTestScorer.formatDuration(remainingSec),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = timerColor,
                        )
                    }
                }

                Text(
                    text = "${currentIndex + 1} / $totalQuestions",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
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
                        .background(accent),
                )
            }
        }
    }
}

@Composable
private fun MockTestPassageReferenceCard(
    passage: ReadingPassage,
    passageIndex: Int,
    isExpanded: Boolean,
    showFurigana: Boolean,
    onToggleExpanded: () -> Unit,
    onPlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = colors.amber
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, accent.copy(alpha = 0.28f), shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_book),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(
                            "PASSAGE $passageIndex · ${passage.category.uppercase()}",
                            "BACAAN $passageIndex · ${passage.category.uppercase()}",
                        ),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = accent,
                    )
                    Text(
                        text = passage.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleFill)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (isExpanded) tr("Hide", "Sembunyikan") else tr("Show", "Tampilkan"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            ) {
                HorizontalDivider(color = colors.cardBorderSubtle)
                Spacer(Modifier.height(12.dp))

                passage.paragraphs.forEachIndexed { idx, paragraph ->
                    if (idx > 0) {
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FuriganaSentenceText(
                                text = paragraph.jp,
                                reading = paragraph.reading,
                                showFurigana = showFurigana,
                                fontSize = 16.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.Medium,
                                furiganaFontSize = 9.5.sp,
                                verticalSpacing = 5.dp,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        AudioIconButton(
                            onClick = { onPlayAudio(paragraph.jp) },
                            accentColor = accent,
                            size = 32.dp,
                            iconSize = 15.dp,
                            contentDescription = tr("Listen to paragraph ${idx + 1}", "Dengarkan paragraf ${idx + 1}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockTestQuestionPromptCard(
    question: MockTestQuestion,
    showFurigana: Boolean,
    isSpeaking: Boolean,
    onPlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = mockSkillAccent(question.skill)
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
            is MockTestQuestion.Vocab -> {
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
                            onClick = { onPlayAudio(item.word) },
                            accentColor = accent,
                        )
                    }

                    VocabQuizDirection.MEANING_TO_JP -> {
                        Text(
                            text = item.partOfSpeech.uppercase(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = accent,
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
                    }

                    VocabQuizDirection.AUDIO_TO_MEANING -> {
                        AudioHeroButton(
                            isSpeaking = isSpeaking,
                            accentColor = accent,
                            onClick = { onPlayAudio(item.word) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isSpeaking) {
                                tr("Playing audio...", "Memutar audio...")
                            } else {
                                tr("Tap to replay", "Ketuk untuk mengulang")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            is MockTestQuestion.Kanji -> {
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
            }

            is MockTestQuestion.Grammar -> {
                val gq = question.question
                val item = gq.target.item
                when (gq.mode) {
                    GrammarQuizMode.FILL_BLANK -> {
                        val prompt = gq.clozePrompt
                        if (prompt != null) {
                            FuriganaSentenceText(
                                text = prompt.sentenceJp,
                                reading = prompt.sentenceReading,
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
                        }
                    }

                    GrammarQuizMode.MEANING_TO_PATTERN -> {
                        Text(
                            text = tr("Pick the matching grammar pattern", "Pilih pola tata bahasa yang sesuai"),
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
                    }
                }
            }

            is MockTestQuestion.Reading -> {
                val rq = question.question
                Text(
                    text = tr(
                        "QUESTION ${question.questionNumberInPassage} OF ${question.totalQuestionsInPassage}",
                        "SOAL ${question.questionNumberInPassage} DARI ${question.totalQuestionsInPassage}",
                    ),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = accent,
                )
                Spacer(Modifier.height(8.dp))
                FuriganaSentenceText(
                    text = rq.promptJp,
                    reading = rq.promptReading,
                    showFurigana = showFurigana,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    furiganaFontSize = 10.sp,
                    horizontalArrangement = Arrangement.Center,
                    verticalSpacing = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class MockOptionDisplay(
    val id: String,
    val primaryLabel: String,
    val reading: String? = null,
    val secondaryLabel: String? = null,
)

private fun buildMockOptionSpecs(question: MockTestQuestion): List<MockOptionDisplay> = when (question) {
    is MockTestQuestion.Vocab -> question.question.options.map { opt ->
        MockOptionDisplay(
            id = opt.itemId,
            primaryLabel = opt.primaryLabel,
            reading = opt.reading,
        )
    }

    is MockTestQuestion.Kanji -> question.question.options.map { opt ->
        MockOptionDisplay(
            id = opt.itemId,
            primaryLabel = opt.primaryLabel,
            secondaryLabel = opt.secondaryLabel,
        )
    }

    is MockTestQuestion.Grammar -> question.question.options.map { opt ->
        MockOptionDisplay(
            id = opt.optionId,
            primaryLabel = opt.label,
        )
    }

    is MockTestQuestion.Reading -> question.question.options.mapIndexed { idx, opt ->
        MockOptionDisplay(
            id = N5MockTestScorer.readingOptionId(question.id, idx),
            primaryLabel = opt.jp,
            reading = opt.reading,
        )
    }
}

@Composable
private fun MockTestOptionRowCard(
    optionIndex: Int,
    option: MockOptionDisplay,
    showFurigana: Boolean,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val letter = ('A' + optionIndex).toString()

    val backgroundColor = if (isSelected) {
        accentColor.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isSelected) accentColor else colors.cardBorder
    val borderWidth = if (isSelected) 1.5.dp else 1.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (isSelected) accentColor else colors.subtleFill),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = tr("Selected", "Dipilih"),
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
            } else {
                Text(
                    text = letter,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            FuriganaSentenceText(
                text = option.primaryLabel,
                reading = option.reading.orEmpty(),
                showFurigana = showFurigana,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                furiganaFontSize = 9.5.sp,
                verticalSpacing = 3.dp,
            )
            if (!option.secondaryLabel.isNullOrBlank()) {
                Text(
                    text = option.secondaryLabel,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MockTestReportHeroCard(
    report: MockTestReport,
    bestPercent: Int?,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accent = if (report.passed) colors.emerald else colors.amber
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
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(if (report.passed) Res.drawable.ic_check else Res.drawable.ic_star),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (report.passed) tr("Passed", "Lulus") else tr("Keep practicing", "Terus berlatih"),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
            )

            if (report.isNewBest) {
                Text(
                    text = tr("· New best", "· Rekor baru"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (report.timedOut) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr(
                    "Time's up — exam auto-submitted",
                    "Waktu habis — ujian dikumpulkan otomatis",
                ),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.softRed,
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "${report.overallPercent}%",
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 46.sp,
        )

        Text(
            text = tr(
                "${report.totalCorrect} of ${report.totalQuestions} correct · Pass ≥ ${report.passThresholdPercent}%",
                "${report.totalCorrect} dari ${report.totalQuestions} benar · Lulus ≥ ${report.passThresholdPercent}%",
            ),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReportMetricTile(
                label = tr("Correct", "Benar"),
                value = "${report.totalCorrect}",
                valueColor = colors.emerald,
                modifier = Modifier.weight(1f),
            )
            ReportMetricTile(
                label = tr("Missed", "Salah"),
                value = "${report.missedCount}",
                valueColor = if (report.missedCount == 0) colors.emerald else colors.softRed,
                modifier = Modifier.weight(1f),
            )
            ReportMetricTile(
                label = tr("Time", "Waktu"),
                value = N5MockTestScorer.formatDuration(report.elapsedSec),
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }

        if (bestPercent != null && bestPercent > 0) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr("All-time best: $bestPercent%", "Rekor terbaik: $bestPercent%"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReportMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.subtleFill)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MockTestSkillBreakdownCard(
    skillScores: List<MockTestSkillScore>,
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = tr("SECTION SCORES", "SKOR PER BAGIAN"),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        skillScores.forEach { score ->
            val accent = mockSkillAccent(score.skill)
            val animatedFraction by animateFloatAsState(
                targetValue = score.progressFraction,
                label = "skill_bar_${score.skill.name}",
            )
            val pctColor = when {
                score.totalCount == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                score.percent >= N5MockTestSpec.PASS_THRESHOLD_PERCENT -> colors.emerald
                score.percent >= 50 -> colors.amber
                else -> colors.softRed
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = vectorResource(mockSkillIcon(score.skill)),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        val skillLabel = when (score.skill) {
                            MockTestSkill.VOCAB -> tr("Vocabulary", "Kosakata")
                            MockTestSkill.KANJI -> "Kanji"
                            MockTestSkill.GRAMMAR -> tr("Grammar", "Tata Bahasa")
                            MockTestSkill.READING -> tr("Reading", "Membaca")
                        }
                        Text(
                            text = skillLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = score.skill.jpLabel,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${score.correctCount}/${score.totalCount}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${score.percent}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = pctColor,
                        )
                    }
                }

                Spacer(Modifier.height(7.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.progressTrack),
                ) {
                    if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockTestReviewToggleCard(
    report: MockTestReport,
    isExpanded: Boolean,
    selectedFilter: MockTestReviewFilter,
    onToggleExpanded: () -> Unit,
    onSelectFilter: (MockTestReviewFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Review Answers", "Ulas Jawaban"),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tr(
                        "${report.totalCorrect} correct · ${report.missedCount} missed",
                        "${report.totalCorrect} benar · ${report.missedCount} salah",
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleFill)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (isExpanded) tr("Hide", "Sembunyikan") else tr("Show All", "Lihat Semua"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            val filterItems = listOf(
                MockTestReviewFilter.ALL to tr("All (${report.totalQuestions})", "Semua (${report.totalQuestions})"),
                MockTestReviewFilter.MISSED to tr("Missed (${report.missedCount})", "Salah (${report.missedCount})"),
            )
            OboeruSegmentedSwitcher(
                options = filterItems,
                selectedOption = selectedFilter,
                onOptionSelected = onSelectFilter,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun MockTestReviewAnswerCard(
    item: MockTestReviewItem,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val statusColor = if (item.isCorrect) colors.emerald else colors.softRed
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val language = LocalAppLanguage.current
            Text(
                text = "Q${item.questionNumber} · ${item.question.localizedModeBadge(language)}",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = mockSkillAccent(item.question.skill),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Spacer(Modifier.width(8.dp))

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = vectorResource(if (item.isCorrect) Res.drawable.ic_check else Res.drawable.ic_close),
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = when {
                        item.isCorrect -> tr("Correct", "Benar")
                        item.chosenLabel == null -> tr("Unanswered", "Tidak dijawab")
                        else -> tr("Missed", "Salah")
                    },
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = item.promptSummary,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (!item.romajiHint.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = item.romajiHint,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))

        if (!item.isCorrect && item.chosenLabel != null) {
            val chosenSuffix = item.chosenRomaji?.let { " ($it)" }.orEmpty()
            Text(
                text = tr(
                    "Your answer: ${item.chosenLabel}$chosenSuffix",
                    "Jawabanmu: ${item.chosenLabel}$chosenSuffix",
                ),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = colors.softRed,
            )
            Spacer(Modifier.height(2.dp))
        }

        val correctSuffix = item.correctRomaji?.let { " ($it)" }.orEmpty()
        Text(
            text = tr(
                "Correct answer: ${item.correctLabel}$correctSuffix",
                "Jawaban benar: ${item.correctLabel}$correctSuffix",
            ),
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.emerald,
        )

        if (!item.explanation.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.explanation,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MockTestEmptyCard(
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
            text = tr("Mock Test Unavailable", "Simulasi Ujian Tidak Tersedia"),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                "We couldn't assemble questions right now. Please try again shortly.",
                "Kami belum dapat menyusun soal saat ini. Silakan coba lagi sebentar lagi.",
            ),
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        MockTestPrimaryPillButton(
            label = tr("Back to N5 Hub", "Kembali ke Hub N5"),
            onClick = onBackClick,
        )
    }
}

@Composable
private fun MockTestPrimaryPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(colors.ctaBackground)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.ctaContent,
        )
    }
}

@Composable
private fun MockTestSecondaryPillButton(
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
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun mockSectionAccent(section: MockTestSection): Color {
    val colors = OboeruTheme.colors
    return when (section) {
        MockTestSection.LANGUAGE_KNOWLEDGE -> colors.sky
        MockTestSection.GRAMMAR -> colors.emerald
        MockTestSection.READING -> colors.amber
    }
}

private fun mockSectionIcon(section: MockTestSection): DrawableResource = when (section) {
    MockTestSection.LANGUAGE_KNOWLEDGE -> Res.drawable.ic_vocabulary
    MockTestSection.GRAMMAR -> Res.drawable.ic_grammar
    MockTestSection.READING -> Res.drawable.ic_book
}

@Composable
private fun mockSkillAccent(skill: MockTestSkill): Color {
    val colors = OboeruTheme.colors
    return when (skill) {
        MockTestSkill.VOCAB -> colors.sky
        MockTestSkill.KANJI -> colors.violet
        MockTestSkill.GRAMMAR -> colors.emerald
        MockTestSkill.READING -> colors.amber
    }
}

private fun mockSkillIcon(skill: MockTestSkill): DrawableResource = when (skill) {
    MockTestSkill.VOCAB -> Res.drawable.ic_vocabulary
    MockTestSkill.KANJI -> Res.drawable.ic_kanji
    MockTestSkill.GRAMMAR -> Res.drawable.ic_grammar
    MockTestSkill.READING -> Res.drawable.ic_book
}

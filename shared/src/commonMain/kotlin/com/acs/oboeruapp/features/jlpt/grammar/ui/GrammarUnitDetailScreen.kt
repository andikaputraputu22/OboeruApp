package com.acs.oboeruapp.features.jlpt.grammar.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.modifier.rememberListEntranceTracker
import com.acs.oboeruapp.core.designsystem.modifier.staggeredEntrance
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.grammar.GrammarUnitDetailViewModel
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItem
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import com.acs.oboeruapp.features.jlpt.grammar.ui.components.GrammarLessonBottomSheet
import com.acs.oboeruapp.features.jlpt.ui.components.JlptPracticeActionRow
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GrammarUnitDetailScreen(
    unitId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onStartFlashcards: () -> Unit = {},
    onStartQuiz: () -> Unit = {},
    viewModel: GrammarUnitDetailViewModel = koinViewModel(
        key = "grammar_unit_$unitId",
        parameters = { parametersOf(unitId) },
    ),
    speechPlayer: JapaneseSpeechPlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    GrammarUnitDetailScreenContent(
        uiState = uiState,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onStartFlashcards = {
            speechPlayer.stop()
            onStartFlashcards()
        },
        onStartQuiz = {
            speechPlayer.stop()
            onStartQuiz()
        },
        onToggleFurigana = viewModel::onToggleFurigana,
        onFilterSelected = viewModel::onFilterSelected,
        onItemClick = viewModel::onItemClick,
    )

    uiState.selectedItem?.let { selected ->
        GrammarLessonBottomSheet(
            unitNumber = uiState.unit?.unitNumber,
            lessonNumber = uiState.selectedIndex + 1,
            totalLessons = uiState.totalCount,
            itemWithProgress = selected,
            showFurigana = uiState.showFurigana,
            hasPrevious = uiState.hasPreviousLesson,
            hasNext = uiState.hasNextLesson,
            onDismiss = {
                speechPlayer.stop()
                viewModel.onDismissDetail()
            },
            onPreviousClick = {
                speechPlayer.stop()
                viewModel.onPreviousLesson()
            },
            onNextClick = {
                speechPlayer.stop()
                viewModel.onNextLesson()
            },
            onToggleMastery = { viewModel.onToggleMastery(selected) },
            onPlayExample = { sentence -> speechPlayer.speak(sentence) },
        )
    }
}

@Composable
private fun GrammarUnitDetailScreenContent(
    uiState: GrammarUnitDetailUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onStartFlashcards: () -> Unit = {},
    onStartQuiz: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onFilterSelected: (GrammarListFilter) -> Unit = {},
    onItemClick: (GrammarItemWithProgress) -> Unit = {},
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
    val entranceTracker = rememberListEntranceTracker()
    val unitTitle = uiState.unit?.let { "Unit ${it.unitNumber}" } ?: tr("Grammar", "Tata Bahasa")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = effectiveTopPadding + 8.dp,
            end = 16.dp,
            bottom = effectiveBottomPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top_bar") {
            JlptTopBar(
                title = unitTitle,
                showFurigana = uiState.showFurigana,
                onBackClick = onBackClick,
                onToggleFurigana = onToggleFurigana,
            )
        }

        if (!uiState.isLoading && uiState.unit != null) {
            item(key = "unit_banner") {
                GrammarUnitBanner(
                    unit = uiState.unit,
                    masteredCount = uiState.masteredCount,
                    learningCount = uiState.learningCount,
                    totalCount = uiState.totalCount,
                    progressFraction = uiState.masteryFraction,
                    percent = uiState.masteryPercent,
                    accentColor = accentColor,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (uiState.totalCount > 0) {
                item(key = "study_actions") {
                    JlptPracticeActionRow(
                        flashcardsSubtitle = tr("SRS cards", "Kartu SRS"),
                        quizSubtitle = tr("2 modes", "2 mode"),
                        flashcardsAccent = colors.emerald,
                        quizAccent = colors.teal,
                        onFlashcardsClick = onStartFlashcards,
                        onQuizClick = onStartQuiz,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            item(key = "filter_chips") {
                GrammarFilterChipRow(
                    selectedFilter = uiState.selectedFilter,
                    totalCount = uiState.totalCount,
                    unmasteredCount = uiState.unmasteredCount,
                    masteredCount = uiState.masteredCount,
                    onSelectFilter = onFilterSelected,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }

            if (uiState.filteredItems.isEmpty()) {
                item(key = "empty_filter_${uiState.selectedFilter.name}") {
                    val emptyText = when (uiState.selectedFilter) {
                        GrammarListFilter.UNMASTERED -> tr(
                            "You've mastered every grammar point in this unit!",
                            "Kamu sudah menguasai semua pola tata bahasa di unit ini!",
                        )
                        GrammarListFilter.MASTERED -> tr(
                            "No grammar patterns marked as mastered yet.\nTap any lesson card to read examples and mark it mastered.",
                            "Belum ada pola tata bahasa yang ditandai dikuasai.\nKetuk kartu pelajaran untuk membaca contoh dan menandainya.",
                        )
                        GrammarListFilter.ALL -> tr(
                            "No grammar patterns found in this unit.",
                            "Tidak ada pola tata bahasa di unit ini.",
                        )
                    }
                    Box(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = emptyText,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = uiState.filteredItems,
                    key = { _, it -> it.item.id },
                ) { index, itemWithProgress ->
                    GrammarPatternCard(
                        itemWithProgress = itemWithProgress,
                        accentColor = accentColor,
                        onClick = { onItemClick(itemWithProgress) },
                        modifier = Modifier
                            .animateItem()
                            .staggeredEntrance(entranceTracker, itemWithProgress.item.id, index),
                    )
                }
            }
        }
    }
}

@Composable
private fun GrammarUnitBanner(
    unit: CurriculumUnit,
    masteredCount: Int,
    learningCount: Int,
    totalCount: Int,
    progressFraction: Float,
    percent: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val allMastered = totalCount > 0 && masteredCount >= totalCount
    val shape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        label = "grammar_unit_progress_${unit.id}",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("${unit.level.displayLabel} · Grammar", "${unit.level.displayLabel} · Tata Bahasa"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = accentColor,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = unit.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = unit.subtitle,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$percent%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (allMastered) colors.emerald else MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = "$masteredCount / $totalCount",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (learningCount > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("$learningCount learning", "$learningCount dipelajari"),
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.progressTrack),
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
        }
    }
}

@Composable
private fun GrammarFilterChipRow(
    selectedFilter: GrammarListFilter,
    totalCount: Int,
    unmasteredCount: Int,
    masteredCount: Int,
    onSelectFilter: (GrammarListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        GrammarListFilter.ALL to tr("All ($totalCount)", "Semua ($totalCount)"),
        GrammarListFilter.UNMASTERED to tr("To Learn ($unmasteredCount)", "Dipelajari ($unmasteredCount)"),
        GrammarListFilter.MASTERED to tr("Mastered ($masteredCount)", "Dikuasai ($masteredCount)"),
    )

    OboeruSegmentedSwitcher(
        options = options,
        selectedOption = selectedFilter,
        onOptionSelected = onSelectFilter,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    )
}

@Composable
private fun GrammarPatternCard(
    itemWithProgress: GrammarItemWithProgress,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val shape = RoundedCornerShape(18.dp)

    val (borderColor, statusDotColor) = when (itemWithProgress.status) {
        ProgressStatus.MASTERED -> colors.emerald.copy(alpha = 0.38f) to colors.emerald
        ProgressStatus.LEARNING -> colors.amber.copy(alpha = 0.34f) to colors.amber
        ProgressStatus.NEW -> colors.cardBorder to null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.30f), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 4.dp),
            ) {
                Text(
                    text = item.pattern,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusDotColor),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "${item.title} · ${item.shortMeaning}",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.subtleFill)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = item.formation,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun GrammarUnitDetailPreview() {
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
    val sampleItems = listOf(
        GrammarItemWithProgress(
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
                    GrammarExample("ここに名前を書いてください。", "ここになまえをかいてください。", "Koko ni namae o kaite kudasai.", "Please write your name here.")
                ),
                quizPrompts = emptyList(),
                sortOrder = 0,
            ),
            status = ProgressStatus.MASTERED,
        ),
        GrammarItemWithProgress(
            item = GrammarItem(
                id = "n5_grammar_026",
                level = JlptLevel.N5,
                unitId = "n5_grammar_u05",
                pattern = "〜ています",
                title = "Progressive & State",
                shortMeaning = "Is ~ing / Ongoing state",
                formation = "Verb (て-form) + います",
                explanation = "Describes an ongoing action or state.",
                examples = emptyList(),
                quizPrompts = emptyList(),
                sortOrder = 1,
            ),
            status = ProgressStatus.LEARNING,
        ),
    )

    OboeruTheme {
        GrammarUnitDetailScreenContent(
            uiState = GrammarUnitDetailUiState(
                isLoading = false,
                unit = sampleUnit,
                allItems = sampleItems,
                showFurigana = true,
            ),
        )
    }
}

package com.acs.oboeruapp.features.jlpt.kanji.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.kanji.KanjiUnitDetailViewModel
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItem
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import com.acs.oboeruapp.features.jlpt.kanji.ui.components.KanjiDetailBottomSheet
import com.acs.oboeruapp.features.jlpt.ui.components.JlptPracticeActionRow
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun KanjiUnitDetailScreen(
    unitId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onStartFlashcards: () -> Unit = {},
    onStartQuiz: () -> Unit = {},
    viewModel: KanjiUnitDetailViewModel = koinViewModel(
        key = "kanji_unit_$unitId",
        parameters = { parametersOf(unitId) },
    ),
    speechPlayer: JapaneseSpeechPlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    KanjiUnitDetailScreenContent(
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
        KanjiDetailBottomSheet(
            unitNumber = uiState.unit?.unitNumber,
            itemWithProgress = selected,
            showFurigana = uiState.showFurigana,
            onDismiss = {
                speechPlayer.stop()
                viewModel.onDismissDetail()
            },
            onToggleMastery = { viewModel.onToggleMastery(selected) },
            onPlayExample = { spokenText -> speechPlayer.speak(spokenText) },
        )
    }
}

@Composable
private fun KanjiUnitDetailScreenContent(
    uiState: KanjiUnitDetailUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onStartFlashcards: () -> Unit = {},
    onStartQuiz: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onFilterSelected: (KanjiListFilter) -> Unit = {},
    onItemClick: (KanjiItemWithProgress) -> Unit = {},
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
    val unitTitle = uiState.unit?.let { "Unit ${it.unitNumber}" } ?: "Kanji"
    val kanjiRows = remember(uiState.filteredItems) { uiState.filteredItems.chunked(2) }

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
                KanjiUnitBanner(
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
                        flashcardsSubtitle = "SRS cards",
                        quizSubtitle = "2 modes",
                        flashcardsAccent = colors.violet,
                        quizAccent = colors.sky,
                        onFlashcardsClick = onStartFlashcards,
                        onQuizClick = onStartQuiz,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            item(key = "filter_chips") {
                KanjiFilterChipRow(
                    selectedFilter = uiState.selectedFilter,
                    totalCount = uiState.totalCount,
                    unmasteredCount = uiState.unmasteredCount,
                    masteredCount = uiState.masteredCount,
                    accentColor = accentColor,
                    onSelectFilter = onFilterSelected,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }

            if (kanjiRows.isEmpty()) {
                item(key = "empty_filter_${uiState.selectedFilter.name}") {
                    val emptyText = when (uiState.selectedFilter) {
                        KanjiListFilter.UNMASTERED -> "You've mastered every Kanji in this unit!"
                        KanjiListFilter.MASTERED -> "No Kanji marked as mastered yet.\nTap any Kanji card to study readings and mark it mastered."
                        KanjiListFilter.ALL -> "No Kanji found in this unit."
                    }
                    Box(
                        modifier = Modifier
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
                items(
                    items = kanjiRows,
                    key = { row -> row.joinToString("_") { it.item.id } },
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { itemWithProgress ->
                            KanjiGridCard(
                                itemWithProgress = itemWithProgress,
                                accentColor = accentColor,
                                onClick = { onItemClick(itemWithProgress) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanjiUnitBanner(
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
    val activeColor = if (allMastered) colors.emerald else accentColor
    val gradientStart = if (allMastered) colors.bannerSuccessStart else colors.bannerKatakanaStart
    val shape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        label = "kanji_unit_progress_${unit.id}",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(gradientStart, colors.bannerEnd)))
            .border(1.dp, activeColor.copy(alpha = 0.22f), shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${unit.level.displayLabel} · KANJI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = activeColor.copy(alpha = 0.90f),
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
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(activeColor.copy(alpha = 0.14f))
                        .border(1.dp, activeColor.copy(alpha = 0.28f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "$percent%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeColor,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "$masteredCount / $totalCount",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (learningCount > 0) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.amber),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$learningCount learning",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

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
                        .background(activeColor),
                )
            }
        }
    }
}

@Composable
private fun KanjiFilterChipRow(
    selectedFilter: KanjiListFilter,
    totalCount: Int,
    unmasteredCount: Int,
    masteredCount: Int,
    accentColor: Color,
    onSelectFilter: (KanjiListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val chips = listOf(
        KanjiListFilter.ALL to "All · $totalCount",
        KanjiListFilter.UNMASTERED to "To Learn · $unmasteredCount",
        KanjiListFilter.MASTERED to "Mastered · $masteredCount",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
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
private fun KanjiGridCard(
    itemWithProgress: KanjiItemWithProgress,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val shape = RoundedCornerShape(20.dp)

    val (borderColor, statusDotColor) = when (itemWithProgress.status) {
        ProgressStatus.MASTERED -> colors.emerald.copy(alpha = 0.38f) to colors.emerald
        ProgressStatus.LEARNING -> colors.amber.copy(alpha = 0.34f) to colors.amber
        ProgressStatus.NEW -> colors.cardBorder to null
    }

    val readingPreview = buildList {
        item.kunyomi.firstOrNull()?.let { add(it) }
        item.onyomi.firstOrNull()?.let { add(it) }
    }.joinToString(" · ")

    val strokeBadge = if (item.strokeCount == 1) "1 stroke" else "${item.strokeCount} strokes"

    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strokeBadge,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
            )

            if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusDotColor),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = item.character,
            fontSize = 46.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = item.meaning,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (readingPreview.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = readingPreview,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun KanjiUnitDetailPreview() {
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
    val sampleItems = listOf(
        KanjiItemWithProgress(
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
            status = ProgressStatus.MASTERED,
        ),
        KanjiItemWithProgress(
            item = KanjiItem(
                id = "n5_kanji_012",
                level = JlptLevel.N5,
                unitId = "n5_kanji_u02",
                character = "月",
                meaning = "Month / Moon",
                onyomi = listOf("ゲツ", "ガツ"),
                kunyomi = listOf("つき"),
                strokeCount = 4,
                radicalHint = "Crescent moon pictograph",
                examples = listOf(KanjiExample("月曜日", "げつようび", "getsuyoubi", "Monday")),
                sortOrder = 1,
            ),
            status = ProgressStatus.LEARNING,
        ),
    )

    OboeruTheme {
        KanjiUnitDetailScreenContent(
            uiState = KanjiUnitDetailUiState(
                isLoading = false,
                unit = sampleUnit,
                allItems = sampleItems,
                showFurigana = true,
            ),
        )
    }
}

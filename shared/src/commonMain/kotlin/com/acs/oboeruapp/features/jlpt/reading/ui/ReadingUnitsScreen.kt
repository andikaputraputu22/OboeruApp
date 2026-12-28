package com.acs.oboeruapp.features.jlpt.reading.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.designsystem.components.FuriganaSentenceText
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.modifier.rememberListEntranceTracker
import com.acs.oboeruapp.core.designsystem.modifier.staggeredEntrance
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.reading.ReadingUnitsViewModel
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingKeyWord
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingParagraph
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassage
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingPassageWithProgress
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestion
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingQuestionOption
import com.acs.oboeruapp.features.jlpt.reading.domain.model.ReadingUnitSection
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_lock
import oboeruapp.shared.generated.resources.ic_timer
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingUnitsScreen(
    level: JlptLevel = JlptLevel.N5,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onPassageClick: ((String) -> Unit)? = null,
    viewModel: ReadingUnitsViewModel = koinViewModel(
        key = "reading_units_${level.code}",
        parameters = { parametersOf(level) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ReadingUnitsScreenContent(
        uiState = uiState,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onToggleFurigana = viewModel::onToggleFurigana,
        onFilterSelected = viewModel::onFilterSelected,
        onPassageClick = { passageId ->
            if (onPassageClick != null) {
                onPassageClick(passageId)
            } else {
                viewModel.onPassagePreview(passageId)
            }
        },
    )

    val previewPassage = uiState.previewPassage
    if (previewPassage != null) {
        val previewUnitNumber = uiState.sections
            .firstOrNull { it.unitWithProgress.unit.id == previewPassage.passage.unitId }
            ?.unitWithProgress
            ?.unit
            ?.unitNumber
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, viewModel::onDismissPreview)
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissPreview,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            ReadingPassagePreviewSheetContent(
                unitNumber = previewUnitNumber,
                item = previewPassage,
                showFurigana = uiState.showFurigana,
                onDismiss = dismissAnimated,
            )
        }
    }
}

@Composable
private fun ReadingUnitsScreenContent(
    uiState: ReadingUnitsUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onFilterSelected: (ReadingListFilter) -> Unit = {},
    onPassageClick: (String) -> Unit = {},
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

    val filteredSections = remember(uiState.sections, uiState.selectedFilter) {
        uiState.filteredSections
    }
    val entranceTracker = rememberListEntranceTracker()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = effectiveTopPadding + 8.dp,
            end = 16.dp,
            bottom = effectiveBottomPadding + 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "top_bar") {
            JlptTopBar(
                title = tr("${uiState.level.code} Reading", "Membaca ${uiState.level.code}"),
                showFurigana = uiState.showFurigana,
                onBackClick = onBackClick,
                onToggleFurigana = onToggleFurigana,
            )
        }

        item(key = "reading_hero") {
            ReadingProgressBanner(
                level = uiState.level,
                completedCount = uiState.completedPassages,
                totalCount = uiState.totalPassages,
                totalQuestions = uiState.totalQuestions,
                progressFraction = uiState.progressFraction,
                percent = uiState.masteryPercent,
            )
        }

        item(key = "reading_filter_row") {
            ReadingFilterRow(
                selectedFilter = uiState.selectedFilter,
                totalCount = uiState.totalPassages,
                unreadCount = uiState.unreadPassages,
                completedCount = uiState.completedPassages,
                onFilterSelected = onFilterSelected,
            )
        }

        if (!uiState.isLoading) {
            if (filteredSections.isEmpty()) {
                item(key = "empty_reading_state") {
                    ReadingEmptyStateCard(
                        filter = uiState.selectedFilter,
                        hasAnyPassages = uiState.totalPassages > 0,
                        level = uiState.level,
                        modifier = Modifier.animateItem(),
                    )
                }
            } else {
                var passageSlotOffset = 0
                filteredSections.forEach { section ->
                    val unitWithProgress = section.unitWithProgress
                    item(key = "unit_header_${unitWithProgress.unit.id}") {
                        ReadingUnitHeader(
                            unitWithProgress = unitWithProgress,
                            modifier = Modifier
                                .animateItem()
                                .padding(top = 6.dp),
                        )
                    }

                    val sectionBaseOffset = passageSlotOffset
                    passageSlotOffset += section.passages.size
                    itemsIndexed(
                        items = section.passages,
                        key = { _, it -> it.passage.id },
                    ) { index, passageWithProgress ->
                        ReadingPassageRowCard(
                            item = passageWithProgress,
                            isUnlocked = unitWithProgress.isUnlocked,
                            showFurigana = uiState.showFurigana,
                            onClick = {
                                if (unitWithProgress.isUnlocked) {
                                    onPassageClick(passageWithProgress.passage.id)
                                }
                            },
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(
                                    tracker = entranceTracker,
                                    itemKey = passageWithProgress.passage.id,
                                    index = sectionBaseOffset + index,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingProgressBanner(
    level: JlptLevel,
    completedCount: Int,
    totalCount: Int,
    totalQuestions: Int,
    progressFraction: Float,
    percent: Int,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val allCompleted = totalCount > 0 && completedCount >= totalCount
    val accent = if (allCompleted) colors.emerald else colors.amber
    val shape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        label = "reading_progress_${level.code}",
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
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (allCompleted) {
                        tr("${level.displayLabel} reading complete", "Membaca ${level.displayLabel} tuntas")
                    } else {
                        tr("${level.displayLabel} reading", "Membaca ${level.displayLabel}")
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (allCompleted) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$completedCount",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 26.sp,
                    )
                    Text(
                        text = " / $totalCount",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("passages read", "bacaan dibaca"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$percent%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (allCompleted) colors.emerald else MaterialTheme.colorScheme.onSurface,
                )
                if (totalQuestions > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("$totalQuestions questions", "$totalQuestions soal"),
                        fontSize = 11.sp,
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
                        .background(accent),
                )
            }
        }
    }
}

@Composable
private fun ReadingFilterRow(
    selectedFilter: ReadingListFilter,
    totalCount: Int,
    unreadCount: Int,
    completedCount: Int,
    onFilterSelected: (ReadingListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        ReadingListFilter.ALL to tr("All ($totalCount)", "Semua ($totalCount)"),
        ReadingListFilter.UNREAD to tr("Unread ($unreadCount)", "Belum Dibaca ($unreadCount)"),
        ReadingListFilter.COMPLETED to tr("Completed ($completedCount)", "Selesai ($completedCount)"),
    )

    OboeruSegmentedSwitcher(
        options = options,
        selectedOption = selectedFilter,
        onOptionSelected = onFilterSelected,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    )
}

@Composable
private fun ReadingUnitHeader(
    unitWithProgress: CurriculumUnitWithProgress,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val unit = unitWithProgress.unit
    val accent = if (unitWithProgress.isCompleted) colors.emerald else colors.amber

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Unit ${unit.unitNumber}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )

                Text(
                    text = " · ",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = unit.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (unit.subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = unit.subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        if (!unitWithProgress.isUnlocked) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleFill)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_lock),
                    contentDescription = tr("Pro locked", "Terkunci Pro"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(11.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Pro",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Text(
                text = "${unitWithProgress.masteredCount}/${unitWithProgress.totalCount}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (unitWithProgress.masteredCount > 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReadingPassageRowCard(
    item: ReadingPassageWithProgress,
    isUnlocked: Boolean,
    showFurigana: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val passage = item.passage
    val cardShape = RoundedCornerShape(20.dp)
    val accent = if (item.isCompleted) colors.emerald else colors.amber

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isUnlocked) 1f else 0.62f)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = colors.cardBorder,
                shape = cardShape,
            )
            .clickable(enabled = isUnlocked, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(
                    when {
                        !isUnlocked -> Res.drawable.ic_lock
                        item.isCompleted -> Res.drawable.ic_check
                        else -> Res.drawable.ic_book
                    },
                ),
                contentDescription = null,
                tint = if (isUnlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            FuriganaWordText(
                word = passage.title,
                reading = passage.titleReading,
                showFurigana = showFurigana,
                wordFontSize = 16.sp,
                readingFontSize = 10.5.sp,
                wordColor = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = passage.titleEn,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(4.dp))

            val language = LocalAppLanguage.current
            Text(
                text = "${passage.category} · ${passage.localizedReadingTimeLabel(language)} · ${passage.localizedQuestionCountLabel(language)}",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        Icon(
            imageVector = vectorResource(Res.drawable.ic_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun ReadingPassagePreviewSheetContent(
    unitNumber: Int?,
    item: ReadingPassageWithProgress,
    showFurigana: Boolean,
    onDismiss: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val passage = item.passage
    val accent = if (item.isCompleted) colors.emerald else colors.amber
    val scrollState = rememberScrollState()
    val headerLabel = if (unitNumber != null) {
        "Unit $unitNumber · ${passage.category}"
    } else {
        tr("${passage.level.displayLabel} Reading", "Membaca ${passage.level.displayLabel}")
    }

    LaunchedEffect(passage.id) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Fixed Header matching other JLPT detail bottom sheets
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = headerLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            SheetIconCircleButton(
                icon = Res.drawable.ic_close,
                contentDescription = tr("Close", "Tutup"),
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }

        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 28.dp),
        ) {
            // Hero Passage Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .border(
                        width = 1.dp,
                        color = accent.copy(alpha = if (item.isCompleted) 0.35f else 0.20f),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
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
                            text = if (item.isCompleted) tr("Completed", "Selesai") else passage.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.subtleFill)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_timer),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        val language = LocalAppLanguage.current
                        Text(
                            text = "${passage.localizedReadingTimeLabel(language)} · ${passage.localizedQuestionCountLabel(language)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                FuriganaWordText(
                    word = passage.title,
                    reading = passage.titleReading,
                    showFurigana = showFurigana,
                    wordFontSize = 23.sp,
                    readingFontSize = 12.sp,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    maxLines = 2,
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = passage.titleEn,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            val openingParagraph = passage.paragraphs.firstOrNull()
            if (openingParagraph != null) {
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.subtleFill)
                        .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Text(
                        text = tr("OPENING PREVIEW", "CUPLIKAN PEMBUKA"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    FuriganaSentenceText(
                        text = openingParagraph.jp,
                        reading = openingParagraph.reading,
                        showFurigana = showFurigana,
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        furiganaFontSize = 9.5.sp,
                        verticalSpacing = 4.dp,
                    )
                }
            }

            if (passage.keyVocabulary.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = tr("KEY WORDS", "KOSAKATA KUNCI"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    passage.keyVocabulary.forEach { keyword ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            FuriganaWordText(
                                word = keyword.word,
                                reading = keyword.reading,
                                showFurigana = showFurigana,
                                wordFontSize = 13.sp,
                                readingFontSize = 10.sp,
                                wordColor = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = keyword.meaning,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.amber.copy(alpha = 0.12f))
                    .border(1.dp, colors.amber.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.amber.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_book),
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                val language = LocalAppLanguage.current
                val questionCountText = passage.localizedQuestionCountLabel(language)
                Text(
                    text = tr(
                        "Full interactive reader, audio narration & $questionCountText quiz coming next.",
                        "Pembaca interaktif lengkap, narasi audio & kuis $questionCountText segera hadir.",
                    ),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.amber,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ReadingEmptyStateCard(
    filter: ReadingListFilter,
    hasAnyPassages: Boolean,
    level: JlptLevel,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(22.dp)
    val title = when {
        !hasAnyPassages -> tr("${level.displayLabel} Reading Pack", "Paket Membaca ${level.displayLabel}")
        filter == ReadingListFilter.UNREAD -> tr("All passages read!", "Semua bacaan sudah dibaca!")
        else -> tr("No completed passages yet", "Belum ada bacaan yang selesai")
    }
    val subtitle = when {
        !hasAnyPassages -> tr(
            "Curated short Japanese passages and comprehension questions will appear here once installed.",
            "Bacaan pendek bahasa Jepang dan soal pemahaman akan muncul di sini setelah terpasang.",
        )
        filter == ReadingListFilter.UNREAD -> tr(
            "Great work! You have finished every reading passage in ${level.displayLabel}.",
            "Kerja bagus! Kamu sudah menyelesaikan semua bacaan di ${level.displayLabel}.",
        )
        else -> tr(
            "Open any passage and finish its comprehension quiz to track your reading progress here.",
            "Buka bacaan mana saja dan selesaikan kuis pemahamannya untuk melacak progresmu di sini.",
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(colors.amber.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_book),
                contentDescription = null,
                tint = colors.amber,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun ReadingUnitsScreenPreview() {
    val unit1 = CurriculumUnitWithProgress(
        unit = CurriculumUnit(
            id = "n5_reading_u01",
            level = JlptLevel.N5,
            moduleType = JlptModuleType.READING,
            unitNumber = 1,
            title = "Notes & Short Messages",
            subtitle = "Everyday memos, chats & invites",
            itemCount = 2,
            isFree = true,
            sortOrder = 0,
        ),
        masteredCount = 1,
        actualItemCount = 2,
        isUnlocked = true,
    )
    val samplePassage1 = ReadingPassageWithProgress(
        passage = ReadingPassage(
            id = "n5_reading_001",
            level = JlptLevel.N5,
            unitId = "n5_reading_u01",
            title = "机の上のメモ",
            titleReading = "つくえのうえのメモ",
            titleEn = "A Note on the Desk",
            category = "Memo",
            readingTimeSec = 60,
            paragraphs = listOf(
                ReadingParagraph("けんじさんへ", "けんじさんへ", "Kenji-san e", "To Kenji,"),
            ),
            keyVocabulary = listOf(
                ReadingKeyWord("机", "つくえ", "tsukue", "desk"),
            ),
            questions = listOf(
                ReadingQuestion(
                    id = "q1",
                    promptJp = "ケーキはどこにありますか。",
                    promptReading = "ケーキはどこにありますか。",
                    promptEn = "Where is the cake?",
                    options = listOf(
                        ReadingQuestionOption("机の上", "つくえのうえ", "On the desk"),
                        ReadingQuestionOption("冷蔵庫の中", "れいぞうこのなか", "Inside the fridge"),
                        ReadingQuestionOption("駅の前", "えきのまえ", "In front of the station"),
                        ReadingQuestionOption("テーブルの下", "テーブルのした", "Under the table"),
                    ),
                    correctIndex = 1,
                    explanation = "It is in the refrigerator.",
                ),
            ),
            sortOrder = 0,
        ),
        status = ProgressStatus.MASTERED,
    )
    val samplePassage2 = samplePassage1.copy(
        passage = samplePassage1.passage.copy(
            id = "n5_reading_002",
            title = "映画の約束",
            titleReading = "えいがのやくそく",
            titleEn = "Movie Plans with a Friend",
            category = "Message",
            sortOrder = 1,
        ),
        status = ProgressStatus.NEW,
    )

    OboeruTheme {
        ReadingUnitsScreenContent(
            uiState = ReadingUnitsUiState(
                isLoading = false,
                level = JlptLevel.N5,
                sections = listOf(
                    ReadingUnitSection(
                        unitWithProgress = unit1,
                        passages = listOf(samplePassage1, samplePassage2),
                    ),
                ),
                showFurigana = true,
            ),
        )
    }
}

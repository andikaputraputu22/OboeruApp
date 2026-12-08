package com.acs.oboeruapp.features.jlpt.vocab.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import com.acs.oboeruapp.features.jlpt.vocab.VocabUnitDetailViewModel
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItem
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import com.acs.oboeruapp.features.jlpt.vocab.ui.components.VocabDetailBottomSheet
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_play
import oboeruapp.shared.generated.resources.ic_question
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun VocabUnitDetailScreen(
    unitId: String,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onStartFlashcards: () -> Unit = {},
    onStartQuiz: () -> Unit = {},
    viewModel: VocabUnitDetailViewModel = koinViewModel(
        key = "vocab_unit_$unitId",
        parameters = { parametersOf(unitId) },
    ),
    speechPlayer: JapaneseSpeechPlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(speechPlayer) {
        onDispose { speechPlayer.stop() }
    }

    VocabUnitDetailScreenContent(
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
        onPlayAudio = { text -> speechPlayer.speak(text) },
    )

    uiState.selectedItem?.let { selected ->
        VocabDetailBottomSheet(
            unitNumber = uiState.unit?.unitNumber,
            itemWithProgress = selected,
            showFurigana = uiState.showFurigana,
            onDismiss = {
                speechPlayer.stop()
                viewModel.onDismissDetail()
            },
            onToggleMastery = { viewModel.onToggleMastery(selected) },
            onPlayWord = { speechPlayer.speak(selected.item.reading.ifBlank { selected.item.word }) },
            onPlayExample = { sentence -> speechPlayer.speak(sentence) },
        )
    }
}

@Composable
private fun VocabUnitDetailScreenContent(
    uiState: VocabUnitDetailUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onStartFlashcards: () -> Unit = {},
    onStartQuiz: () -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onFilterSelected: (VocabListFilter) -> Unit = {},
    onItemClick: (VocabItemWithProgress) -> Unit = {},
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
    val unitTitle = uiState.unit?.let { "Unit ${it.unitNumber}" } ?: "Vocabulary"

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
                VocabUnitBanner(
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
                    VocabPracticeActionRow(
                        onFlashcardsClick = onStartFlashcards,
                        onQuizClick = onStartQuiz,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            item(key = "filter_chips") {
                VocabFilterChipRow(
                    selectedFilter = uiState.selectedFilter,
                    totalCount = uiState.totalCount,
                    unmasteredCount = uiState.unmasteredCount,
                    masteredCount = uiState.masteredCount,
                    accentColor = accentColor,
                    onSelectFilter = onFilterSelected,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }

            if (uiState.filteredItems.isEmpty()) {
                item(key = "empty_filter_${uiState.selectedFilter.name}") {
                    val emptyText = when (uiState.selectedFilter) {
                        VocabListFilter.UNMASTERED -> "You've mastered every word in this unit!"
                        VocabListFilter.MASTERED -> "No words marked as mastered yet.\nTap any word to review and mark it mastered."
                        VocabListFilter.ALL -> "No words found in this unit."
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
                    items = uiState.filteredItems,
                    key = { it.item.id },
                ) { itemWithProgress ->
                    VocabWordRowCard(
                        itemWithProgress = itemWithProgress,
                        showFurigana = uiState.showFurigana,
                        accentColor = accentColor,
                        onClick = { onItemClick(itemWithProgress) },
                        onPlayAudio = {
                            val spokenText = itemWithProgress.item.reading.ifBlank { itemWithProgress.item.word }
                            onPlayAudio(spokenText)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VocabUnitBanner(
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
    val gradientStart = if (allMastered) colors.bannerSuccessStart else colors.bannerHiraganaStart
    val shape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        label = "vocab_unit_progress_${unit.id}",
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
                    text = "${unit.level.displayLabel} · VOCABULARY",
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
private fun VocabPracticeActionRow(
    onFlashcardsClick: () -> Unit,
    onQuizClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VocabPracticeActionCard(
            title = "Flashcards",
            subtitle = "SRS cards",
            icon = Res.drawable.ic_play,
            accentColor = colors.sky,
            onClick = onFlashcardsClick,
            modifier = Modifier.weight(1f),
        )
        VocabPracticeActionCard(
            title = "Quiz",
            subtitle = "3 modes",
            icon = Res.drawable.ic_question,
            accentColor = colors.violet,
            onClick = onQuizClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun VocabPracticeActionCard(
    title: String,
    subtitle: String,
    icon: DrawableResource,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = if (colors.isDark) 0.13f else 0.09f))
            .border(1.dp, accentColor.copy(alpha = 0.30f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(icon),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun VocabFilterChipRow(
    selectedFilter: VocabListFilter,
    totalCount: Int,
    unmasteredCount: Int,
    masteredCount: Int,
    accentColor: Color,
    onSelectFilter: (VocabListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val chips = listOf(
        VocabListFilter.ALL to "All · $totalCount",
        VocabListFilter.UNMASTERED to "To Learn · $unmasteredCount",
        VocabListFilter.MASTERED to "Mastered · $masteredCount",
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
private fun VocabWordRowCard(
    itemWithProgress: VocabItemWithProgress,
    showFurigana: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onPlayAudio: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val shape = RoundedCornerShape(18.dp)

    val (borderColor, statusDotColor) = when (itemWithProgress.status) {
        ProgressStatus.MASTERED -> colors.emerald.copy(alpha = 0.36f) to colors.emerald
        ProgressStatus.LEARNING -> colors.amber.copy(alpha = 0.32f) to colors.amber
        ProgressStatus.NEW -> colors.cardBorder to null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FuriganaWordText(
                    word = item.word,
                    reading = item.reading,
                    showFurigana = showFurigana,
                    wordFontSize = 18.sp,
                    readingFontSize = 10.5.sp,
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

            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.meaning,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.subtleFill)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = item.partOfSpeech,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        AudioIconButton(
            onClick = onPlayAudio,
            accentColor = accentColor,
            size = 38.dp,
            iconSize = 18.dp,
            contentDescription = "Listen to ${item.word}",
        )
    }
}

@Preview
@Composable
private fun VocabUnitDetailPreview() {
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
    val sampleItems = listOf(
        VocabItemWithProgress(
            item = VocabItem("n5_vocab_021", JlptLevel.N5, "n5_vocab_u02", "私", "わたし", "watashi", "I / me", "Pronoun", "私は学生です。", "わたしはがくせいです。", "Watashi wa gakusei desu.", "I am a student.", 0),
            status = ProgressStatus.MASTERED,
        ),
        VocabItemWithProgress(
            item = VocabItem("n5_vocab_024", JlptLevel.N5, "n5_vocab_u02", "友達", "ともだち", "tomodachi", "Friend", "Noun", "友達と映画を見ます。", "ともだちとえいがをみます。", "Tomodachi to eiga o mimasu.", "I watch a movie with a friend.", 3),
            status = ProgressStatus.LEARNING,
        ),
        VocabItemWithProgress(
            item = VocabItem("n5_vocab_025", JlptLevel.N5, "n5_vocab_u02", "先生", "せんせい", "sensei", "Teacher / instructor", "Noun", "先生は日本語を教えます。", "せんせいはにほんごをおしえます。", "Sensei wa Nihongo o oshiemasu.", "The teacher teaches Japanese.", 4),
            status = ProgressStatus.NEW,
        ),
    )

    OboeruTheme {
        VocabUnitDetailScreenContent(
            uiState = VocabUnitDetailUiState(
                isLoading = false,
                unit = sampleUnit,
                allItems = sampleItems,
                showFurigana = true,
            ),
        )
    }
}

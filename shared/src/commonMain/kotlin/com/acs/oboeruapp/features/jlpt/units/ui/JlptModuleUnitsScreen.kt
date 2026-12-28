package com.acs.oboeruapp.features.jlpt.units.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.modifier.rememberListEntranceTracker
import com.acs.oboeruapp.core.designsystem.modifier.staggeredEntrance
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizedLabel
import com.acs.oboeruapp.core.i18n.localizedShortLabel
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnit
import com.acs.oboeruapp.features.jlpt.domain.model.CurriculumUnitWithProgress
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeCheckpointWithResult
import com.acs.oboeruapp.features.jlpt.ui.components.JlptTopBar
import com.acs.oboeruapp.features.jlpt.units.JlptModuleUnitsViewModel
import com.acs.oboeruapp.features.myjapanese.ui.components.jlptModuleAccent
import com.acs.oboeruapp.features.myjapanese.ui.components.jlptModuleIcon
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_lock
import oboeruapp.shared.generated.resources.ic_star
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun JlptModuleUnitsScreen(
    level: JlptLevel = JlptLevel.N5,
    initialModule: JlptModuleType = JlptModuleType.VOCABULARY,
    lockToModule: Boolean = false,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onUnitClick: (CurriculumUnitWithProgress) -> Unit = {},
    onCheckpointClick: (MatomeCheckpointWithResult) -> Unit = {},
    viewModel: JlptModuleUnitsViewModel = koinViewModel(
        key = "jlpt_units_${level.code}_${initialModule.name}_$lockToModule",
        parameters = { parametersOf(level, initialModule) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    JlptModuleUnitsScreenContent(
        uiState = uiState,
        lockToModule = lockToModule,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        onBackClick = onBackClick,
        onModuleSelected = viewModel::onModuleSelected,
        onToggleFurigana = viewModel::onToggleFurigana,
        onUnitClick = onUnitClick,
        onCheckpointClick = onCheckpointClick,
    )
}

@Composable
private fun JlptModuleUnitsScreenContent(
    uiState: JlptModuleUnitsUiState,
    lockToModule: Boolean = false,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onBackClick: () -> Unit = {},
    onModuleSelected: (JlptModuleType) -> Unit = {},
    onToggleFurigana: () -> Unit = {},
    onUnitClick: (CurriculumUnitWithProgress) -> Unit = {},
    onCheckpointClick: (MatomeCheckpointWithResult) -> Unit = {},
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

    val language = LocalAppLanguage.current
    val moduleAccent = jlptModuleAccent(uiState.selectedModule)
    val moduleOptions = JlptModuleType.coreModules.map { it to it.localizedShortLabel(language) }
    val unitRows = remember(uiState.units) { uiState.units.chunked(2) }
    val entranceTracker = rememberListEntranceTracker(uiState.selectedModule)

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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "top_bar") {
            val topTitle = if (lockToModule) {
                "${uiState.level.code} ${uiState.selectedModule.localizedLabel(language)}"
            } else {
                uiState.level.displayLabel
            }
            JlptTopBar(
                title = topTitle,
                showFurigana = uiState.showFurigana,
                onBackClick = onBackClick,
                onToggleFurigana = onToggleFurigana,
            )
        }

        if (!lockToModule) {
            item(key = "module_switcher") {
                OboeruSegmentedSwitcher(
                    options = moduleOptions,
                    selectedOption = uiState.selectedModule,
                    onOptionSelected = onModuleSelected,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        item(key = "module_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(
                            "${uiState.selectedModule.localizedLabel(language)} Units",
                            "Unit ${uiState.selectedModule.localizedLabel(language)}",
                        ),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("Choose a unit to start studying", "Pilih unit untuk mulai belajar"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (uiState.totalItems > 0) {
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${uiState.totalMastered} / ${uiState.totalItems}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = moduleAccent,
                    )
                }
            }
        }

        if (!uiState.isLoading) {
            if (unitRows.isEmpty()) {
                item(key = "empty_pack_${uiState.selectedModule.name}") {
                    EmptyModuleUnitsCard(
                        level = uiState.level,
                        moduleType = uiState.selectedModule,
                        accentColor = moduleAccent,
                        modifier = Modifier
                            .animateItem()
                            .padding(top = 6.dp),
                    )
                }
            } else {
                var entranceSlot = 0
                unitRows.forEach { row ->
                    val rowKey = row.joinToString("_") { it.unit.id }
                    val rowSlot = entranceSlot++
                    item(key = rowKey) {
                        Row(
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(entranceTracker, rowKey, rowSlot)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { unitWithProgress ->
                                JlptUnitCard(
                                    item = unitWithProgress,
                                    accentColor = moduleAccent,
                                    onClick = { onUnitClick(unitWithProgress) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (row.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    val lastUnitNumber = row.lastOrNull()?.unit?.unitNumber
                    val checkpoint = lastUnitNumber?.let { uiState.checkpointsByAfterUnit[it] }
                    if (checkpoint != null) {
                        val cpKey = "matome_${checkpoint.spec.id}"
                        val cpSlot = entranceSlot++
                        item(key = cpKey) {
                            MatomeCheckpointCard(
                                checkpoint = checkpoint,
                                moduleAccent = moduleAccent,
                                onClick = {
                                    if (checkpoint.isUnlocked) {
                                        onCheckpointClick(checkpoint)
                                    }
                                },
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(entranceTracker, cpKey, cpSlot),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JlptUnitCard(
    item: CurriculumUnitWithProgress,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(20.dp)
    val effectiveAccent = if (item.isCompleted) colors.emerald else accentColor
    val animatedProgress by animateFloatAsState(
        targetValue = item.progressFraction,
        label = "unit_progress_${item.unit.id}",
    )

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = colors.cardBorder,
                shape = cardShape,
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Unit ${item.unit.unitNumber}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = effectiveAccent,
            )

            if (!item.isUnlocked) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.subtleFill)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_lock),
                        contentDescription = tr("Pro locked", "Terkunci Pro"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Pro",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (item.isCompleted) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.emerald.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_check),
                        contentDescription = tr("Completed", "Selesai"),
                        tint = colors.emerald,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = item.unit.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 20.sp,
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${item.masteredCount} / ${item.totalCount}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (item.masteredCount > 0) effectiveAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${item.masteryPercent}%",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            )
        }

        Spacer(Modifier.height(6.dp))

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
                        .background(effectiveAccent),
                )
            }
        }
    }
}

@Composable
private fun MatomeCheckpointCard(
    checkpoint: MatomeCheckpointWithResult,
    moduleAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val spec = checkpoint.spec
    val result = checkpoint.result
    val effectiveAccent = if (checkpoint.isPassed) colors.emerald else moduleAccent
    val cardShape = RoundedCornerShape(20.dp)

    val subtitleText = when {
        !checkpoint.isUnlocked -> tr(
            "Checkpoint ${spec.checkpointNumber} · ${spec.questionCount} mixed questions",
            "Pos ${spec.checkpointNumber} · ${spec.questionCount} soal campuran",
        )
        checkpoint.isPassed && result != null -> tr(
            "Passed · Best ${result.bestPercent}% (${result.bestScore}/${result.totalQuestions})",
            "Lulus · Terbaik ${result.bestPercent}% (${result.bestScore}/${result.totalQuestions})",
        )
        result != null -> tr(
            "Best ${result.bestPercent}% · Pass ≥ ${spec.passThresholdPercent}%",
            "Terbaik ${result.bestPercent}% · Lulus ≥ ${spec.passThresholdPercent}%",
        )
        else -> tr(
            "${spec.questionCount} mixed questions · Pass ≥ ${spec.passThresholdPercent}%",
            "${spec.questionCount} soal campuran · Lulus ≥ ${spec.passThresholdPercent}%",
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (checkpoint.isUnlocked) 1f else 0.65f)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = colors.cardBorder,
                shape = cardShape,
            )
            .clickable(enabled = checkpoint.isUnlocked, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(effectiveAccent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(
                    when {
                        !checkpoint.isUnlocked -> Res.drawable.ic_lock
                        checkpoint.isPassed -> Res.drawable.ic_check
                        else -> Res.drawable.ic_star
                    },
                ),
                contentDescription = null,
                tint = if (checkpoint.isUnlocked) effectiveAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val language = LocalAppLanguage.current
            Text(
                text = "Matome · ${spec.localizedUnitRangeLabel(language)}",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleText,
                fontSize = 12.sp,
                color = if (checkpoint.isPassed) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        if (!checkpoint.isUnlocked) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleFill)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Pro",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun EmptyModuleUnitsCard(
    level: JlptLevel,
    moduleType: JlptModuleType,
    accentColor: Color,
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
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(jlptModuleIcon(moduleType)),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        val language = LocalAppLanguage.current
        Text(
            text = tr(
                "${level.displayLabel} ${moduleType.localizedLabel(language)} Pack",
                "Paket ${moduleType.localizedLabel(language)} ${level.displayLabel}",
            ),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = tr(
                "Curated bite-sized units for ${level.displayLabel} ${moduleType.localizedLabel(language)} will appear here once the content pack is installed.",
                "Unit ringkas untuk ${moduleType.localizedLabel(language)} ${level.displayLabel} akan muncul di sini setelah paket materi terpasang.",
            ),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun JlptModuleUnitsPreview() {
    val sampleUnits = listOf(
        CurriculumUnitWithProgress(
            unit = CurriculumUnit("n5_v_u1", JlptLevel.N5, JlptModuleType.VOCABULARY, 1, "Greetings & Essentials", "Hello, thanks & basics", 20, true, 0),
            masteredCount = 20,
            isUnlocked = true,
        ),
        CurriculumUnitWithProgress(
            unit = CurriculumUnit("n5_v_u2", JlptLevel.N5, JlptModuleType.VOCABULARY, 2, "People & Family", "Pronouns & relatives", 20, false, 1),
            masteredCount = 8,
            isUnlocked = true,
        ),
        CurriculumUnitWithProgress(
            unit = CurriculumUnit("n5_v_u3", JlptLevel.N5, JlptModuleType.VOCABULARY, 3, "Numbers & Counters", "Counting objects & people", 20, false, 2),
            masteredCount = 0,
            isUnlocked = false,
        ),
    )

    OboeruTheme {
        JlptModuleUnitsScreenContent(
            uiState = JlptModuleUnitsUiState(
                isLoading = false,
                level = JlptLevel.N5,
                selectedModule = JlptModuleType.VOCABULARY,
                units = sampleUnits,
                showFurigana = true,
            ),
        )
    }
}

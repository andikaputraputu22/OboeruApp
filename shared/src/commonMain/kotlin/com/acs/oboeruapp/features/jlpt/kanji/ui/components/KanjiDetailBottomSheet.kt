package com.acs.oboeruapp.features.jlpt.kanji.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.DetailItemAnimatedContent
import com.acs.oboeruapp.core.designsystem.components.DetailItemStepperRow
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanjiDetailBottomSheet(
    unitNumber: Int?,
    itemNumber: Int,
    totalItems: Int,
    itemWithProgress: KanjiItemWithProgress,
    showFurigana: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onDismiss: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleMastery: () -> Unit,
    onPlayExample: (String) -> Unit,
) {
    val colors = OboeruTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val scrollState = rememberScrollState()
    val item = itemWithProgress.item
    val isMastered = itemWithProgress.status == ProgressStatus.MASTERED
    val accentColor = colors.violet

    LaunchedEffect(item.id) {
        scrollState.scrollTo(0)
    }

    val headerLabel = if (unitNumber != null && totalItems > 0) {
        tr(
            "Unit $unitNumber · Kanji $itemNumber of $totalItems",
            "Unit $unitNumber · Kanji $itemNumber dari $totalItems",
        )
    } else if (totalItems > 0) {
        tr(
            "Kanji $itemNumber of $totalItems",
            "Kanji $itemNumber dari $totalItems",
        )
    } else {
        "${item.level.displayLabel} Kanji"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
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
                )

                SheetIconCircleButton(
                    icon = Res.drawable.ic_close,
                    contentDescription = tr("Close", "Tutup"),
                    onClick = dismissAnimated,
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
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DetailItemAnimatedContent(
                    itemKey = item.id,
                    itemOrder = itemNumber,
                    item = itemWithProgress,
                    modifier = Modifier.fillMaxWidth(),
                ) { displayed ->
                    val displayedItem = displayed.item
                    val displayedMastered = displayed.status == ProgressStatus.MASTERED
                    val (statusLabel, statusColor) = when (displayed.status) {
                        ProgressStatus.MASTERED -> tr("Mastered", "Dikuasai") to colors.emerald
                        ProgressStatus.LEARNING -> tr("Learning", "Dipelajari") to colors.amber
                        ProgressStatus.NEW -> tr("New", "Baru") to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val strokeText = if (displayedItem.strokeCount == 1) {
                        tr("1 stroke", "1 goresan")
                    } else {
                        tr("${displayedItem.strokeCount} strokes", "${displayedItem.strokeCount} goresan")
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Hero Kanji Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .border(
                                    width = 1.dp,
                                    color = statusColor.copy(alpha = if (displayedMastered) 0.35f else 0.16f),
                                    shape = RoundedCornerShape(24.dp),
                                )
                                .padding(vertical = 20.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Genkouyoushi-style Kanji square with subtle crosshair guides
                            val boxShape = RoundedCornerShape(20.dp)
                            val guideColor = colors.cardBorderStrong
                            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(boxShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, accentColor.copy(alpha = 0.32f), boxShape),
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
                                    text = displayedItem.character,
                                    fontSize = 60.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = displayedItem.meaning,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = strokeText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(statusColor.copy(alpha = 0.14f))
                                        .border(1.dp, statusColor.copy(alpha = 0.30f), CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(statusColor),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = statusLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusColor,
                                        )
                                    }
                                }
                            }

                            if (!displayedItem.radicalHint.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = tr("Hint · ${displayedItem.radicalHint}", "Petunjuk · ${displayedItem.radicalHint}"),
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // On'yomi & Kun'yomi Readings Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ReadingGroupRow(
                                title = "ON'YOMI",
                                subtitle = tr("Compound reading", "Bacaan majemuk"),
                                readings = displayedItem.onyomi,
                                accentColor = colors.violet,
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.divider),
                            )

                            ReadingGroupRow(
                                title = "KUN'YOMI",
                                subtitle = tr("Native reading", "Bacaan asli Jepang"),
                                readings = displayedItem.kunyomi,
                                accentColor = colors.sky,
                            )
                        }

                        if (displayedItem.examples.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = tr("EXAMPLE WORDS", "CONTOH KATA"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                                )

                                displayedItem.examples.forEachIndexed { index, example ->
                                    if (index > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(colors.divider),
                                        )
                                    }
                                    KanjiExampleWordRow(
                                        example = example,
                                        showFurigana = showFurigana,
                                        accentColor = accentColor,
                                        onPlayAudio = {
                                            val spoken = example.reading.ifBlank { example.word }
                                            onPlayExample(spoken)
                                        },
                                    )
                                }
                            }
                        }

                        if (displayed.correctCount > 0 || displayed.wrongCount > 0) {
                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = tr(
                                    "Practice history · ${displayed.correctCount} correct · ${displayed.wrongCount} missed",
                                    "Riwayat latihan · ${displayed.correctCount} benar · ${displayed.wrongCount} salah",
                                ),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.divider),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (totalItems > 1) {
                    DetailItemStepperRow(
                        hasPrevious = hasPrevious,
                        hasNext = hasNext,
                        onPreviousClick = onPreviousClick,
                        onNextClick = onNextClick,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isMastered) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                colors.ctaBackground
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isMastered) colors.cardBorderStrong else Color.Transparent,
                            shape = CircleShape,
                        )
                        .clickable(onClick = onToggleMastery),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isMastered) {
                            tr("Mark as Needs Practice", "Tandai Perlu Latihan")
                        } else {
                            tr("Mark as Mastered", "Tandai Dikuasai")
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMastered) MaterialTheme.colorScheme.onSurface else colors.ctaContent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingGroupRow(
    title: String,
    subtitle: String,
    readings: List<String>,
    accentColor: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            )
        }

        Spacer(Modifier.height(7.dp))

        if (readings.isEmpty()) {
            Text(
                text = "—",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                readings.forEach { reading ->
                    val romaji = remember(reading) { KanaRomajiConverter.toRomaji(reading) }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.14f))
                            .border(1.dp, accentColor.copy(alpha = 0.30f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = reading,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                        )
                        if (romaji.isNotBlank()) {
                            Text(
                                text = "· $romaji",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanjiExampleWordRow(
    example: KanjiExample,
    showFurigana: Boolean,
    accentColor: Color,
    onPlayAudio: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            FuriganaWordText(
                word = example.word,
                reading = example.reading,
                showFurigana = showFurigana,
                wordFontSize = 16.sp,
                readingFontSize = 10.5.sp,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${example.meaning} · ${example.romaji}",
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(10.dp))

        AudioIconButton(
            onClick = onPlayAudio,
            accentColor = accentColor,
            size = 36.dp,
            iconSize = 17.dp,
            contentDescription = tr("Listen to ${example.word}", "Dengarkan ${example.word}"),
        )
    }
}

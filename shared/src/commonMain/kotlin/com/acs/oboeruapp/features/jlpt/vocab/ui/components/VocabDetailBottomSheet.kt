package com.acs.oboeruapp.features.jlpt.vocab.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.AudioPillButton
import com.acs.oboeruapp.core.designsystem.components.DetailItemAnimatedContent
import com.acs.oboeruapp.core.designsystem.components.DetailItemStepperRow
import com.acs.oboeruapp.core.designsystem.components.FuriganaSentenceText
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabDetailBottomSheet(
    unitNumber: Int?,
    itemNumber: Int,
    totalItems: Int,
    itemWithProgress: VocabItemWithProgress,
    showFurigana: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onDismiss: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleMastery: () -> Unit,
    onPlayWord: () -> Unit,
    onPlayExample: (String) -> Unit,
) {
    val colors = OboeruTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val scrollState = rememberScrollState()
    val item = itemWithProgress.item
    val isMastered = itemWithProgress.status == ProgressStatus.MASTERED
    val accentColor = colors.sky

    LaunchedEffect(item.id) {
        scrollState.scrollTo(0)
    }

    val headerLabel = if (unitNumber != null && totalItems > 0) {
        tr(
            "Unit $unitNumber · Word $itemNumber of $totalItems",
            "Unit $unitNumber · Kata $itemNumber dari $totalItems",
        )
    } else if (totalItems > 0) {
        tr(
            "Word $itemNumber of $totalItems",
            "Kata $itemNumber dari $totalItems",
        )
    } else {
        item.partOfSpeech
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

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Hero Vocabulary Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .border(
                                    width = 1.dp,
                                    color = statusColor.copy(alpha = if (displayedMastered) 0.35f else 0.14f),
                                    shape = RoundedCornerShape(24.dp),
                                )
                                .padding(vertical = 22.dp, horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                FuriganaWordText(
                                    word = displayedItem.word,
                                    reading = displayedItem.reading,
                                    showFurigana = showFurigana,
                                    wordFontSize = if (displayedItem.word.length > 5) 30.sp else 38.sp,
                                    readingFontSize = 14.sp,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    maxLines = 2,
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    text = displayedItem.meaning,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )

                                Spacer(Modifier.height(12.dp))

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(accentColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = displayedItem.romaji,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor,
                                        )
                                    }

                                    if (displayedItem.partOfSpeech.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(colors.subtleFill)
                                                .border(1.dp, colors.cardBorder, CircleShape)
                                                .padding(horizontal = 11.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                text = displayedItem.partOfSpeech,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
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

                                Spacer(Modifier.height(14.dp))

                                AudioPillButton(
                                    label = tr("Listen", "Dengarkan"),
                                    onClick = onPlayWord,
                                    accentColor = accentColor,
                                )
                            }
                        }

                        if (!displayedItem.exampleJp.isNullOrBlank()) {
                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("EXAMPLE SENTENCE", "CONTOH KALIMAT"),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    FuriganaSentenceText(
                                        text = displayedItem.exampleJp,
                                        reading = displayedItem.exampleReading.orEmpty(),
                                        showFurigana = showFurigana,
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        furiganaFontSize = 9.5.sp,
                                        verticalSpacing = 4.dp,
                                    )
                                    if (!displayedItem.exampleRomaji.isNullOrBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = displayedItem.exampleRomaji,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        )
                                    }
                                    if (!displayedItem.exampleEn.isNullOrBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = displayedItem.exampleEn,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                        )
                                    }
                                }

                                Spacer(Modifier.width(12.dp))

                                AudioIconButton(
                                    onClick = { onPlayExample(displayedItem.exampleJp) },
                                    accentColor = accentColor,
                                    size = 40.dp,
                                    iconSize = 19.dp,
                                    contentDescription = tr("Play example sentence", "Putar contoh kalimat"),
                                )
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

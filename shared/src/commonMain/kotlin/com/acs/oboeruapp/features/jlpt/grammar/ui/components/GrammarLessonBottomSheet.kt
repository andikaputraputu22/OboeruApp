package com.acs.oboeruapp.features.jlpt.grammar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.acs.oboeruapp.core.designsystem.components.DetailItemAnimatedContent
import com.acs.oboeruapp.core.designsystem.components.DetailItemStepperRow
import com.acs.oboeruapp.core.designsystem.components.FuriganaSentenceText
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarLessonBottomSheet(
    unitNumber: Int?,
    lessonNumber: Int,
    totalLessons: Int,
    itemWithProgress: GrammarItemWithProgress,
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
    val accentColor = colors.emerald

    LaunchedEffect(item.id) {
        scrollState.scrollTo(0)
    }

    val headerLabel = if (unitNumber != null && totalLessons > 0) {
        tr(
            "Unit $unitNumber · Lesson $lessonNumber of $totalLessons",
            "Unit $unitNumber · Pelajaran $lessonNumber dari $totalLessons",
        )
    } else if (totalLessons > 0) {
        tr(
            "Lesson $lessonNumber of $totalLessons",
            "Pelajaran $lessonNumber dari $totalLessons",
        )
    } else {
        tr("${item.level.displayLabel} Grammar", "Tata Bahasa ${item.level.displayLabel}")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Fixed Header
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

            // Scrollable Lesson Content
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
                    itemOrder = lessonNumber,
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
                        // Hero Grammar Pattern Card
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
                            Text(
                                text = displayedItem.pattern,
                                fontSize = if (displayedItem.pattern.length > 14) 22.sp else 27.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = displayedItem.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = displayedItem.shortMeaning,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(Modifier.height(12.dp))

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

                        // Formation Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(accentColor.copy(alpha = if (colors.isDark) 0.10f else 0.08f))
                                .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = tr("FORMATION", "POLA PEMBENTUKAN"),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = accentColor,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = displayedItem.formation,
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Explanation Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = tr("HOW TO USE", "CARA PENGGUNAAN"),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = displayedItem.explanation,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                            )
                        }

                        if (displayedItem.examples.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = tr("EXAMPLE SENTENCES", "CONTOH KALIMAT"),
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
                                    GrammarExampleSentenceRow(
                                        example = example,
                                        showFurigana = showFurigana,
                                        accentColor = accentColor,
                                        onPlayAudio = { onPlayExample(example.jp) },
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

            // Sticky Footer with Prev/Next Lesson Stepper + Mastery CTA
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
                if (totalLessons > 1) {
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
private fun GrammarExampleSentenceRow(
    example: GrammarExample,
    showFurigana: Boolean,
    accentColor: Color,
    onPlayAudio: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            FuriganaSentenceText(
                text = example.jp,
                reading = example.reading,
                showFurigana = showFurigana,
                fontSize = 15.5.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                furiganaFontSize = 9.5.sp,
                verticalSpacing = 4.dp,
            )
            if (example.romaji.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = example.romaji,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                )
            }
            if (example.en.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = example.en,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        AudioIconButton(
            onClick = onPlayAudio,
            accentColor = accentColor,
            size = 38.dp,
            iconSize = 18.dp,
            contentDescription = tr("Play example sentence", "Putar contoh kalimat"),
        )
    }
}

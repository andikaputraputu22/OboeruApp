package com.acs.oboeruapp.features.kana.chart.ui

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
import com.acs.oboeruapp.core.designsystem.components.AudioPillButton
import com.acs.oboeruapp.core.designsystem.components.DetailItemAnimatedContent
import com.acs.oboeruapp.core.designsystem.components.DetailItemStepperRow
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import com.acs.oboeruapp.features.kana.domain.model.KanaCategory
import com.acs.oboeruapp.features.kana.domain.model.KanaItemWithProgress
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanaDetailBottomSheet(
    itemNumber: Int,
    totalItems: Int,
    itemWithProgress: KanaItemWithProgress,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onDismiss: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleMastery: () -> Unit,
    onPlayCharacter: () -> Unit = {},
    onPlayExample: (String) -> Unit = {},
) {
    val colors = OboeruTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val scrollState = rememberScrollState()
    val item = itemWithProgress.item
    val isMastered = itemWithProgress.status == ProgressStatus.MASTERED
    val scriptAccent = if (item.script == KanaScript.HIRAGANA) colors.sky else colors.violet

    LaunchedEffect(item.id) {
        scrollState.scrollTo(0)
    }

    val categoryLabel = when (item.category) {
        KanaCategory.BASIC -> tr("Basic", "Dasar")
        KanaCategory.DAKUTEN -> "Dakuten"
        KanaCategory.YOON -> "Yoon"
    }

    val scriptLabel = if (item.script == KanaScript.HIRAGANA) "Hiragana" else "Katakana"
    val headerLabel = if (totalItems > 0 && itemNumber > 0) {
        "$scriptLabel · $categoryLabel · $itemNumber/$totalItems"
    } else {
        "$scriptLabel · $categoryLabel"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Centered Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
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

            Spacer(Modifier.height(16.dp))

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
                    // Hero Character Showcase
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
                            .padding(vertical = 24.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = displayedItem.character,
                                fontSize = if (displayedItem.character.length > 1) 56.sp else 68.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 76.sp,
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(scriptAccent.copy(alpha = 0.16f))
                                        .padding(horizontal = 14.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = displayedItem.romaji,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scriptAccent,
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
                                                .background(statusColor)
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
                                onClick = onPlayCharacter,
                                accentColor = scriptAccent,
                            )
                        }
                    }

                    if (!displayedItem.exampleWord.isNullOrBlank()) {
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
                                    text = tr("EXAMPLE WORD", "CONTOH KATA"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = displayedItem.exampleWord,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!displayedItem.exampleMeaning.isNullOrBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = displayedItem.exampleMeaning,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            AudioIconButton(
                                onClick = { onPlayExample(displayedItem.exampleWord) },
                                accentColor = scriptAccent,
                                size = 40.dp,
                                iconSize = 19.dp,
                                contentDescription = tr("Play example word", "Putar contoh kata"),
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

            Spacer(Modifier.height(18.dp))

            if (totalItems > 1) {
                DetailItemStepperRow(
                    hasPrevious = hasPrevious,
                    hasNext = hasNext,
                    onPreviousClick = onPreviousClick,
                    onNextClick = onNextClick,
                )
                Spacer(Modifier.height(10.dp))
            }

            // Toggle Mastery Button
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

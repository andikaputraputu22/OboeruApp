package com.acs.oboeruapp.features.jlpt.grammar.flashcard.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.FuriganaSentenceText
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarExample
import com.acs.oboeruapp.features.jlpt.grammar.domain.model.GrammarItemWithProgress

@Composable
fun GrammarFlipCard(
    itemWithProgress: GrammarItemWithProgress,
    unitNumber: Int?,
    showFurigana: Boolean,
    isFlipped: Boolean,
    accentColor: Color,
    onFlip: () -> Unit,
    onPlayExample: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "grammar_flashcard_flip",
    )
    val density = LocalDensity.current.density
    val cardShape = RoundedCornerShape(28.dp)
    val showingBack = rotation > 90f

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.elevatedCardTop,
                        colors.elevatedCardBottom,
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (showingBack) {
                    accentColor.copy(alpha = 0.30f)
                } else {
                    colors.cardBorder
                },
                shape = cardShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onFlip,
            ),
    ) {
        if (!showingBack) {
            GrammarCardFrontFace(
                itemWithProgress = itemWithProgress,
                unitNumber = unitNumber,
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            GrammarCardBackFace(
                itemWithProgress = itemWithProgress,
                showFurigana = showFurigana,
                accentColor = accentColor,
                onPlayExample = onPlayExample,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f },
            )
        }
    }
}

@Composable
private fun GrammarCardFrontFace(
    itemWithProgress: GrammarItemWithProgress,
    unitNumber: Int?,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val headerLabel = if (unitNumber != null) {
        tr(
            "Unit $unitNumber · ${item.level.displayLabel} Grammar",
            "Unit $unitNumber · Tata Bahasa ${item.level.displayLabel}",
        )
    } else {
        tr("${item.level.displayLabel} Grammar", "Tata Bahasa ${item.level.displayLabel}")
    }
    val (statusLabel, statusColor) = when (itemWithProgress.status) {
        ProgressStatus.MASTERED -> tr("Mastered", "Dikuasai") to colors.emerald
        ProgressStatus.LEARNING -> tr("Learning", "Dipelajari") to colors.amber
        ProgressStatus.NEW -> tr("New", "Baru") to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val patternFontSize = when {
        item.pattern.length > 18 -> 24.sp
        item.pattern.length > 12 -> 28.sp
        else -> 34.sp
    }

    Column(
        modifier = modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = headerLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )

            Spacer(Modifier.width(8.dp))

            GrammarStatusBadge(label = statusLabel, color = statusColor)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(accentColor.copy(alpha = if (colors.isDark) 0.13f else 0.09f))
                    .border(1.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.pattern,
                    fontSize = patternFontSize,
                    lineHeight = patternFontSize * 1.25f,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = tr(
                    "Recall the meaning & how to form it",
                    "Ingat kembali arti & pola pembentukannya",
                ),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        Text(
            text = tr("Tap card to reveal", "Ketuk kartu untuk melihat jawaban"),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun GrammarCardBackFace(
    itemWithProgress: GrammarItemWithProgress,
    showFurigana: Boolean,
    accentColor: Color,
    onPlayExample: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item

    Column(
        modifier = modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("${item.level.displayLabel} Grammar", "Tata Bahasa ${item.level.displayLabel}"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.30f), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 4.dp),
            ) {
                Text(
                    text = item.pattern,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.title,
                fontSize = if (item.title.length > 26) 18.sp else 21.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = item.shortMeaning,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(10.dp))

            // Formation highlight box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = if (colors.isDark) 0.10f else 0.08f))
                    .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = tr("FORMATION", "POLA PEMBENTUKAN"),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = accentColor,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.formation,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = item.explanation,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
            )

            if (item.examples.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.45f else 0.60f))
                        .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = tr("EXAMPLES", "CONTOH"),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    )

                    item.examples.take(2).forEachIndexed { index, example ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.divider),
                            )
                        }
                        GrammarFlashcardExampleRow(
                            example = example,
                            showFurigana = showFurigana,
                            accentColor = accentColor,
                            onPlayAudio = { onPlayExample(example.jp) },
                        )
                    }
                }
            }
        }

        val footerText = if (itemWithProgress.correctCount > 0 || itemWithProgress.wrongCount > 0) {
            tr(
                "History · ${itemWithProgress.correctCount} correct · ${itemWithProgress.wrongCount} missed",
                "Riwayat · ${itemWithProgress.correctCount} benar · ${itemWithProgress.wrongCount} salah",
            )
        } else {
            tr("How well did you remember?", "Seberapa baik kamu mengingatnya?")
        }

        Text(
            text = footerText,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GrammarFlashcardExampleRow(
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
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                furiganaFontSize = 9.sp,
                verticalSpacing = 3.dp,
                maxLines = 2,
            )
            if (example.romaji.isNotBlank()) {
                Text(
                    text = example.romaji,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = example.en,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        AudioIconButton(
            onClick = onPlayAudio,
            accentColor = accentColor,
            size = 32.dp,
            iconSize = 15.dp,
            contentDescription = tr("Play example sentence", "Putar contoh kalimat"),
        )
    }
}

@Composable
private fun GrammarStatusBadge(
    label: String,
    color: Color,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.28f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

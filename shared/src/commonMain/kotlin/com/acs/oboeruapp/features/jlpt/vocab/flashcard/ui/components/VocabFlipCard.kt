package com.acs.oboeruapp.features.jlpt.vocab.flashcard.ui.components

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
import com.acs.oboeruapp.core.designsystem.components.AudioPillButton
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.components.shouldDisplayFurigana
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.features.jlpt.vocab.domain.model.VocabItemWithProgress

@Composable
fun VocabFlipCard(
    itemWithProgress: VocabItemWithProgress,
    unitNumber: Int?,
    showFurigana: Boolean,
    isFlipped: Boolean,
    accentColor: Color,
    onFlip: () -> Unit,
    onPlayWord: () -> Unit,
    onPlayExample: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "vocab_flashcard_flip",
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
            VocabCardFrontFace(
                itemWithProgress = itemWithProgress,
                unitNumber = unitNumber,
                showFurigana = showFurigana,
                accentColor = accentColor,
                onPlayWord = onPlayWord,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            VocabCardBackFace(
                itemWithProgress = itemWithProgress,
                showFurigana = showFurigana,
                accentColor = accentColor,
                onPlayWord = onPlayWord,
                onPlayExample = onPlayExample,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f },
            )
        }
    }
}

@Composable
private fun VocabCardFrontFace(
    itemWithProgress: VocabItemWithProgress,
    unitNumber: Int?,
    showFurigana: Boolean,
    accentColor: Color,
    onPlayWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val headerLabel = if (unitNumber != null) {
        "Unit $unitNumber · ${item.partOfSpeech}"
    } else {
        item.partOfSpeech
    }
    val (statusLabel, statusColor) = when (itemWithProgress.status) {
        ProgressStatus.MASTERED -> "Mastered" to colors.emerald
        ProgressStatus.LEARNING -> "Learning" to colors.amber
        ProgressStatus.NEW -> "New" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val wordFontSize = when {
        item.word.length >= 8 -> 30.sp
        item.word.length >= 5 -> 36.sp
        else -> 44.sp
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

            VocabStatusBadge(label = statusLabel, color = statusColor)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FuriganaWordText(
                word = item.word,
                reading = item.reading,
                showFurigana = showFurigana,
                wordFontSize = wordFontSize,
                readingFontSize = 15.sp,
                horizontalAlignment = Alignment.CenterHorizontally,
                maxLines = 2,
            )

            Spacer(Modifier.height(18.dp))

            AudioPillButton(
                label = "Listen",
                onClick = onPlayWord,
                accentColor = accentColor,
            )
        }

        Text(
            text = "Tap card to reveal",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun VocabCardBackFace(
    itemWithProgress: VocabItemWithProgress,
    showFurigana: Boolean,
    accentColor: Color,
    onPlayWord: () -> Unit,
    onPlayExample: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val hasDistinctReading = item.reading.isNotBlank() && item.reading.trim() != item.word.trim()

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
                text = item.partOfSpeech,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )

            Spacer(Modifier.width(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.30f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = item.word,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                AudioIconButton(
                    onClick = onPlayWord,
                    accentColor = accentColor,
                    size = 32.dp,
                    iconSize = 16.dp,
                    contentDescription = "Play word pronunciation",
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.meaning,
                fontSize = if (item.meaning.length > 26) 22.sp else 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasDistinctReading) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(CircleShape)
                            .background(colors.subtleFill)
                            .border(1.dp, colors.cardBorderSubtle, CircleShape)
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = item.reading,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 11.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = item.romaji,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!item.exampleJp.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.45f else 0.60f))
                        .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EXAMPLE SENTENCE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = item.exampleJp,
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (
                            !item.exampleReading.isNullOrBlank() &&
                            shouldDisplayFurigana(item.exampleJp, item.exampleReading, showFurigana)
                        ) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.exampleReading,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = accentColor.copy(alpha = 0.90f),
                            )
                        }
                        if (!item.exampleRomaji.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.exampleRomaji,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            )
                        }
                        if (!item.exampleEn.isNullOrBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = item.exampleEn,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    AudioIconButton(
                        onClick = { onPlayExample(item.exampleJp) },
                        accentColor = accentColor,
                        size = 36.dp,
                        iconSize = 17.dp,
                        contentDescription = "Play example sentence",
                    )
                }
            }
        }

        val footerText = if (itemWithProgress.correctCount > 0 || itemWithProgress.wrongCount > 0) {
            "History · ${itemWithProgress.correctCount} correct · ${itemWithProgress.wrongCount} missed"
        } else {
            "How well did you remember?"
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
private fun VocabStatusBadge(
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
                .background(color)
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

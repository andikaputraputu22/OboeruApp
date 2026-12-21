package com.acs.oboeruapp.features.jlpt.kanji.flashcard.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.domain.japanese.KanaRomajiConverter
import com.acs.oboeruapp.core.domain.srs.ProgressStatus
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiExample
import com.acs.oboeruapp.features.jlpt.kanji.domain.model.KanjiItemWithProgress

@Composable
fun KanjiFlipCard(
    itemWithProgress: KanjiItemWithProgress,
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
        label = "kanji_flashcard_flip",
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
            KanjiCardFrontFace(
                itemWithProgress = itemWithProgress,
                unitNumber = unitNumber,
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            KanjiCardBackFace(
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
private fun KanjiCardFrontFace(
    itemWithProgress: KanjiItemWithProgress,
    unitNumber: Int?,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val strokeLabel = if (item.strokeCount == 1) {
        tr("1 stroke", "1 goresan")
    } else {
        tr("${item.strokeCount} strokes", "${item.strokeCount} goresan")
    }
    val headerLabel = if (unitNumber != null) {
        "Unit $unitNumber · $strokeLabel"
    } else {
        strokeLabel
    }
    val (statusLabel, statusColor) = when (itemWithProgress.status) {
        ProgressStatus.MASTERED -> tr("Mastered", "Dikuasai") to colors.emerald
        ProgressStatus.LEARNING -> tr("Learning", "Dipelajari") to colors.amber
        ProgressStatus.NEW -> tr("New", "Baru") to MaterialTheme.colorScheme.onSurfaceVariant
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

            KanjiStatusBadge(label = statusLabel, color = statusColor)
        }

        val boxShape = RoundedCornerShape(24.dp)
        val guideColor = colors.cardBorderStrong
        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f) }

        Box(
            modifier = Modifier
                .size(136.dp)
                .clip(boxShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, accentColor.copy(alpha = 0.28f), boxShape),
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
                text = item.character,
                fontSize = 76.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanjiCardBackFace(
    itemWithProgress: KanjiItemWithProgress,
    showFurigana: Boolean,
    accentColor: Color,
    onPlayExample: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val item = itemWithProgress.item
    val strokeLabel = if (item.strokeCount == 1) {
        tr("1 stroke", "1 goresan")
    } else {
        tr("${item.strokeCount} strokes", "${item.strokeCount} goresan")
    }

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
                text = "${item.level.displayLabel} Kanji · $strokeLabel",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.30f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = item.character,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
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
                text = item.meaning,
                fontSize = if (item.meaning.length > 22) 20.sp else 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (!item.radicalHint.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.radicalHint,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(10.dp))

            // Compact On'yomi & Kun'yomi chips with romaji
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.onyomi.isNotEmpty()) {
                    CompactReadingRow(
                        tag = "ON",
                        readings = item.onyomi,
                        accentColor = colors.violet,
                    )
                }
                if (item.kunyomi.isNotEmpty()) {
                    CompactReadingRow(
                        tag = "KUN",
                        readings = item.kunyomi,
                        accentColor = colors.sky,
                    )
                }
            }

            if (item.examples.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.45f else 0.60f))
                        .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = tr("EXAMPLE WORDS", "CONTOH KATA"),
                        fontSize = 10.sp,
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
                        FlashcardExampleRow(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactReadingRow(
    tag: String,
    readings: List<String>,
    accentColor: Color,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tag,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = accentColor,
            )
        }

        readings.forEach { reading ->
            val romaji = remember(reading) { KanaRomajiConverter.toRomaji(reading) }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(1.dp, accentColor.copy(alpha = 0.26f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = reading,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                )
                if (romaji.isNotBlank()) {
                    Text(
                        text = "· $romaji",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardExampleRow(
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
                wordFontSize = 14.5.sp,
                readingFontSize = 10.sp,
                maxLines = 1,
            )
            Text(
                text = "${example.meaning} · ${example.romaji}",
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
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
            contentDescription = tr("Play ${example.word}", "Putar ${example.word}"),
        )
    }
}

@Composable
private fun KanjiStatusBadge(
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

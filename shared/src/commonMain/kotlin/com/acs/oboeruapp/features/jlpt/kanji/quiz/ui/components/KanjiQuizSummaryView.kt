package com.acs.oboeruapp.features.jlpt.kanji.quiz.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.AudioIconButton
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizMissedItem
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_check
import org.jetbrains.compose.resources.vectorResource

@Composable
fun KanjiQuizSummaryView(
    title: String,
    subtitle: String,
    correctCount: Int,
    wrongCount: Int,
    accuracyPercent: Int,
    accentColor: Color,
    missedItems: List<KanjiQuizMissedItem>,
    onPlayAudio: (String) -> Unit,
    onPracticeMissedClick: () -> Unit,
    onRestartClick: () -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val emerald = colors.emerald
    val softRed = colors.softRed
    val amber = colors.amber
    val isStrongScore = accuracyPercent >= 70
    val heroAccent = if (isStrongScore) emerald else amber
    val heroStart = if (isStrongScore) colors.bannerSuccessStart else colors.bannerWarningStart
    val cardShape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(4.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(heroStart, colors.bannerEnd)
                    )
                )
                .border(1.dp, heroAccent.copy(alpha = 0.28f), cardShape)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(heroAccent.copy(alpha = 0.16f))
                    .border(1.dp, heroAccent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = null,
                    tint = heroAccent,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(heroAccent.copy(alpha = 0.14f))
                    .border(1.dp, heroAccent.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = tr("$accuracyPercent% accuracy", "$accuracyPercent% akurasi"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = heroAccent,
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KanjiQuizStatTile(
                    label = tr("Correct", "Benar"),
                    value = correctCount.toString(),
                    accentColor = emerald,
                    modifier = Modifier.weight(1f),
                )
                KanjiQuizStatTile(
                    label = tr("Missed", "Salah"),
                    value = wrongCount.toString(),
                    accentColor = softRed,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (missedItems.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))

            Text(
                text = tr("MISSED KANJI (${missedItems.size})", "KANJI SALAH (${missedItems.size})"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
            )

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                missedItems.forEach { missed ->
                    MissedKanjiRow(
                        missed = missed,
                        accentColor = accentColor,
                        onPlayAudio = onPlayAudio,
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        if (missedItems.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(colors.ctaBackground)
                    .clickable(onClick = onPracticeMissedClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Practice Missed (${missedItems.size})", "Latih yang Salah (${missedItems.size})"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ctaContent,
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .clickable(onClick = onRestartClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Play Again", "Main Lagi"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDoneClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Back to Unit", "Kembali ke Unit"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(colors.ctaBackground)
                    .clickable(onClick = onRestartClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Play Again", "Main Lagi"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ctaContent,
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .clickable(onClick = onDoneClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Back to Unit", "Kembali ke Unit"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun KanjiQuizStatTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.subtleFill)
            .border(1.dp, colors.cardBorderSubtle, shape)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MissedKanjiRow(
    missed: KanjiQuizMissedItem,
    accentColor: Color,
    onPlayAudio: (String) -> Unit,
) {
    val colors = OboeruTheme.colors
    val item = missed.target.item
    val rowShape = RoundedCornerShape(18.dp)
    val readingsText = buildList {
        item.kunyomi.firstOrNull()?.let { add(it) }
        item.onyomi.firstOrNull()?.let { add(it) }
    }.joinToString(" · ")
    val firstExample = item.examples.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, rowShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .border(1.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = item.character,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.meaning,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (readingsText.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = readingsText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = tr("You picked: ${missed.chosenLabel}", "Pilihanmu: ${missed.chosenLabel}"),
                fontSize = 11.5.sp,
                color = colors.softRed.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (firstExample != null) {
            Spacer(Modifier.width(10.dp))
            AudioIconButton(
                onClick = { onPlayAudio(firstExample.reading.ifBlank { firstExample.word }) },
                accentColor = accentColor,
                size = 36.dp,
                iconSize = 17.dp,
                contentDescription = tr(
                    "Listen to example ${firstExample.word}",
                    "Dengarkan contoh ${firstExample.word}",
                ),
            )
        }
    }
}

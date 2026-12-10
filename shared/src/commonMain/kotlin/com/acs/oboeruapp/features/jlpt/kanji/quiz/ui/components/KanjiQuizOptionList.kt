package com.acs.oboeruapp.features.jlpt.kanji.quiz.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.features.jlpt.kanji.quiz.KanjiQuizOption
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import org.jetbrains.compose.resources.vectorResource

private val OptionLabels = listOf("A", "B", "C", "D")

@Composable
fun KanjiQuizOptionList(
    options: List<KanjiQuizOption>,
    selectedOptionId: String?,
    onOptionClick: (KanjiQuizOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, option ->
            KanjiQuizOptionRow(
                letter = OptionLabels.getOrElse(index) { "${index + 1}" },
                option = option,
                selectedOptionId = selectedOptionId,
                onClick = { onOptionClick(option) },
            )
        }
    }
}

@Composable
private fun KanjiQuizOptionRow(
    letter: String,
    option: KanjiQuizOption,
    selectedOptionId: String?,
    onClick: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val hasAnswered = selectedOptionId != null
    val isSelected = selectedOptionId == option.itemId
    val emerald = colors.emerald
    val softRed = colors.softRed
    val shape = RoundedCornerShape(18.dp)

    val style = when {
        !hasAnswered -> KanjiOptionStyle(
            bgColor = MaterialTheme.colorScheme.surface,
            borderColor = colors.cardBorder,
            textColor = MaterialTheme.colorScheme.onSurface,
            secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            badgeBgColor = colors.subtleFill,
            badgeTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            alpha = 1f,
        )

        option.isCorrect -> KanjiOptionStyle(
            bgColor = emerald.copy(alpha = 0.16f),
            borderColor = emerald.copy(alpha = 0.55f),
            textColor = emerald,
            secondaryTextColor = emerald.copy(alpha = 0.80f),
            badgeBgColor = emerald.copy(alpha = 0.20f),
            badgeTextColor = emerald,
            alpha = 1f,
        )

        isSelected -> KanjiOptionStyle(
            bgColor = softRed.copy(alpha = 0.16f),
            borderColor = softRed.copy(alpha = 0.55f),
            textColor = softRed,
            secondaryTextColor = softRed.copy(alpha = 0.80f),
            badgeBgColor = softRed.copy(alpha = 0.20f),
            badgeTextColor = softRed,
            alpha = 1f,
        )

        else -> KanjiOptionStyle(
            bgColor = MaterialTheme.colorScheme.surface,
            borderColor = colors.cardBorderSubtle,
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
            secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            badgeBgColor = colors.subtleFill,
            badgeTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            alpha = 0.42f,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .alpha(style.alpha)
            .clip(shape)
            .background(style.bgColor)
            .border(1.dp, style.borderColor, shape)
            .clickable(enabled = !hasAnswered, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(style.badgeBgColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = letter,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = style.badgeTextColor,
            )
        }

        Spacer(Modifier.width(12.dp))

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = option.primaryLabel,
                fontSize = if (option.secondaryLabel != null) 16.5.sp else 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = style.textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!option.secondaryLabel.isNullOrBlank()) {
                Text(
                    text = "· ${option.secondaryLabel}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = style.secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (hasAnswered && (option.isCorrect || isSelected)) {
            Spacer(Modifier.width(8.dp))
            val iconColor = if (option.isCorrect) emerald else softRed
            val iconRes = if (option.isCorrect) Res.drawable.ic_check else Res.drawable.ic_close
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(iconRes),
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

private data class KanjiOptionStyle(
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color,
    val secondaryTextColor: Color,
    val badgeBgColor: Color,
    val badgeTextColor: Color,
    val alpha: Float,
)

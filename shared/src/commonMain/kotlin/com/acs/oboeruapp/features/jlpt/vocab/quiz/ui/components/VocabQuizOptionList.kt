package com.acs.oboeruapp.features.jlpt.vocab.quiz.ui.components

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
import com.acs.oboeruapp.core.designsystem.components.FuriganaWordText
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizDirection
import com.acs.oboeruapp.features.jlpt.vocab.quiz.VocabQuizOption
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import org.jetbrains.compose.resources.vectorResource

private val OptionLabels = listOf("A", "B", "C", "D")

@Composable
fun VocabQuizOptionList(
    options: List<VocabQuizOption>,
    direction: VocabQuizDirection,
    showFurigana: Boolean,
    selectedOptionId: String?,
    onOptionClick: (VocabQuizOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, option ->
            VocabQuizOptionRow(
                letter = OptionLabels.getOrElse(index) { "${index + 1}" },
                option = option,
                direction = direction,
                showFurigana = showFurigana,
                selectedOptionId = selectedOptionId,
                onClick = { onOptionClick(option) },
            )
        }
    }
}

@Composable
private fun VocabQuizOptionRow(
    letter: String,
    option: VocabQuizOption,
    direction: VocabQuizDirection,
    showFurigana: Boolean,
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
        !hasAnswered -> VocabOptionStyle(
            bgColor = MaterialTheme.colorScheme.surface,
            borderColor = colors.cardBorder,
            textColor = MaterialTheme.colorScheme.onSurface,
            badgeBgColor = colors.subtleFill,
            badgeTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            alpha = 1f,
        )

        option.isCorrect -> VocabOptionStyle(
            bgColor = emerald.copy(alpha = 0.16f),
            borderColor = emerald.copy(alpha = 0.55f),
            textColor = emerald,
            badgeBgColor = emerald.copy(alpha = 0.20f),
            badgeTextColor = emerald,
            alpha = 1f,
        )

        isSelected -> VocabOptionStyle(
            bgColor = softRed.copy(alpha = 0.16f),
            borderColor = softRed.copy(alpha = 0.55f),
            textColor = softRed,
            badgeBgColor = softRed.copy(alpha = 0.20f),
            badgeTextColor = softRed,
            alpha = 1f,
        )

        else -> VocabOptionStyle(
            bgColor = MaterialTheme.colorScheme.surface,
            borderColor = colors.cardBorderSubtle,
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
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

        Box(modifier = Modifier.weight(1f)) {
            if (direction == VocabQuizDirection.MEANING_TO_JP) {
                FuriganaWordText(
                    word = option.primaryLabel,
                    reading = option.reading.orEmpty(),
                    showFurigana = showFurigana,
                    wordFontSize = 18.sp,
                    readingFontSize = 10.5.sp,
                    wordColor = style.textColor,
                    readingColor = if (hasAnswered) style.textColor.copy(alpha = 0.85f) else colors.furigana,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = option.primaryLabel,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = style.textColor,
                    maxLines = 2,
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

private data class VocabOptionStyle(
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color,
    val badgeBgColor: Color,
    val badgeTextColor: Color,
    val alpha: Float,
)

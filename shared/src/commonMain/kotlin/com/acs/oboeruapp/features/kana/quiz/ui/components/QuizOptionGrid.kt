package com.acs.oboeruapp.features.kana.quiz.ui.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.features.kana.quiz.QuizDirection
import com.acs.oboeruapp.features.kana.quiz.QuizOption
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import org.jetbrains.compose.resources.vectorResource

@Composable
fun QuizOptionGrid(
    options: List<QuizOption>,
    direction: QuizDirection,
    selectedOptionId: String?,
    onOptionClick: (QuizOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = options.chunked(2)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowOptions.forEach { option ->
                    QuizOptionTile(
                        option = option,
                        direction = direction,
                        selectedOptionId = selectedOptionId,
                        onClick = { onOptionClick(option) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowOptions.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuizOptionTile(
    option: QuizOption,
    direction: QuizDirection,
    selectedOptionId: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val hasAnswered = selectedOptionId != null
    val isSelected = selectedOptionId == option.itemId
    val emerald = colors.emerald
    val softRed = colors.softRed
    val shape = RoundedCornerShape(20.dp)

    val (bgColor, borderColor, textColor, contentAlpha) = when {
        !hasAnswered -> Quad(
            MaterialTheme.colorScheme.surface,
            colors.cardBorder,
            MaterialTheme.colorScheme.onSurface,
            1f,
        )

        option.isCorrect -> Quad(
            emerald.copy(alpha = 0.16f),
            emerald.copy(alpha = 0.55f),
            emerald,
            1f,
        )

        isSelected -> Quad(
            softRed.copy(alpha = 0.16f),
            softRed.copy(alpha = 0.55f),
            softRed,
            1f,
        )

        else -> Quad(
            MaterialTheme.colorScheme.surface,
            colors.cardBorderSubtle,
            MaterialTheme.colorScheme.onSurfaceVariant,
            0.40f,
        )
    }

    val isKanaOptions = direction == QuizDirection.ROMAJI_TO_KANA ||
        direction == QuizDirection.AUDIO_TO_KANA
    val fontSize = when {
        isKanaOptions && option.label.length > 1 -> 24.sp
        isKanaOptions -> 28.sp
        else -> 20.sp
    }

    Box(
        modifier = modifier
            .height(72.dp)
            .alpha(contentAlpha)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = !hasAnswered, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Text(
            text = option.label,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.Center),
        )

        if (hasAnswered && (option.isCorrect || isSelected)) {
            val badgeColor = if (option.isCorrect) emerald else softRed
            val badgeIcon = if (option.isCorrect) Res.drawable.ic_check else Res.drawable.ic_close
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(badgeIcon),
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

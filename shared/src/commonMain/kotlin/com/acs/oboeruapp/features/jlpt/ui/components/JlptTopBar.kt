package com.acs.oboeruapp.features.jlpt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.FuriganaTogglePill
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_back
import oboeruapp.shared.generated.resources.ic_play
import oboeruapp.shared.generated.resources.ic_question
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun JlptTopBar(
    title: String,
    showFurigana: Boolean,
    onBackClick: () -> Unit,
    onToggleFurigana: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, CircleShape)
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_back),
                contentDescription = tr("Back", "Kembali"),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            ),
        )

        FuriganaTogglePill(
            enabled = showFurigana,
            onToggle = onToggleFurigana,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
fun JlptSessionProgressHeader(
    modeLabel: String,
    counterText: String?,
    badgeAccent: Color,
    animatedProgress: Float,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (counterText != null) {
                Text(
                    text = modeLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = counterText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeAccent,
                )
            }
        }

        Spacer(Modifier.height(7.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(OboeruTheme.colors.progressTrack),
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(badgeAccent),
                )
            }
        }
    }
}

@Composable
fun JlptPracticeActionRow(
    flashcardsSubtitle: String,
    quizSubtitle: String,
    flashcardsAccent: Color,
    quizAccent: Color,
    onFlashcardsClick: () -> Unit,
    onQuizClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        JlptPracticeActionCard(
            title = tr("Flashcards", "Kartu Belajar"),
            subtitle = flashcardsSubtitle,
            icon = Res.drawable.ic_play,
            accentColor = flashcardsAccent,
            onClick = onFlashcardsClick,
            modifier = Modifier.weight(1f),
        )
        JlptPracticeActionCard(
            title = tr("Quiz", "Kuis"),
            subtitle = quizSubtitle,
            icon = Res.drawable.ic_question,
            accentColor = quizAccent,
            onClick = onQuizClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun JlptPracticeActionCard(
    title: String,
    subtitle: String,
    icon: DrawableResource,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = if (colors.isDark) 0.13f else 0.09f))
            .border(1.dp, accentColor.copy(alpha = 0.30f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(icon),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

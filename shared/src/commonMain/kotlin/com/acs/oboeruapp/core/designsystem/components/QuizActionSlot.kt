package com.acs.oboeruapp.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr

/**
 * Fixed-height quiz bottom action slot that smoothly transitions between the subtle prompt hint
 * and the primary Continue / View Summary button with zero vertical layout jump.
 */
@Composable
fun QuizContinueActionSlot(
    hasAnswered: Boolean,
    isLastQuestion: Boolean,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
) {
    val colors = OboeruTheme.colors

    AnimatedContent(
        targetState = hasAnswered,
        transitionSpec = {
            if (targetState) {
                (fadeIn(tween(180)) +
                    slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 3 } +
                    scaleIn(tween(200, easing = FastOutSlowInEasing), initialScale = 0.96f)) togetherWith
                    fadeOut(tween(110))
            } else {
                fadeIn(tween(160)) togetherWith fadeOut(tween(120))
            }
        },
        label = "quiz_continue_cta_transition",
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) { answered ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (answered) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(colors.ctaBackground)
                        .clickable(onClick = onContinueClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isLastQuestion) {
                            tr("View Summary", "Lihat Ringkasan")
                        } else {
                            tr("Continue", "Lanjut")
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ctaContent,
                    )
                }
            } else {
                Text(
                    text = tr("Select the matching answer above", "Pilih jawaban yang tepat di atas"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

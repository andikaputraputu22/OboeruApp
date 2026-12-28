package com.acs.oboeruapp.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr

private data class DetailStepperSlideState(
    val key: Any,
    val order: Int,
)

/**
 * Directional slide + fade transition for stepping between consecutive study detail items
 * inside bottom sheets. Slides from the right when advancing and from the left when stepping back,
 * while in-place updates on the same [itemKey] (e.g. toggling mastery) never re-trigger a slide.
 */
@Composable
fun <T> DetailItemAnimatedContent(
    itemKey: Any,
    itemOrder: Int,
    item: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = DetailStepperSlideState(key = itemKey, order = itemOrder),
        transitionSpec = {
            val forward = targetState.order >= initialState.order
            val enterOffset: (Int) -> Int = { width ->
                val distance = (width / 5).coerceAtLeast(1)
                if (forward) distance else -distance
            }
            val exitOffset: (Int) -> Int = { width ->
                val distance = (width / 5).coerceAtLeast(1)
                if (forward) -distance else distance
            }
            (slideInHorizontally(
                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
                initialOffsetX = enterOffset,
            ) + fadeIn(animationSpec = tween(durationMillis = 180))) togetherWith
                (slideOutHorizontally(
                    animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                    targetOffsetX = exitOffset,
                ) + fadeOut(animationSpec = tween(durationMillis = 130)))
        },
        contentKey = { it.key },
        label = "detail_item_stepper_transition",
        modifier = modifier,
    ) { state ->
        var displayedItem by remember(state.key) { mutableStateOf(item) }
        if (state.key == itemKey) {
            displayedItem = item
        }
        content(displayedItem)
    }
}

/**
 * Shared Previous / Next navigation row used inside study detail bottom sheets
 * (Kana, Vocabulary, Kanji, and Grammar) so learners can browse consecutive items
 * without closing and reopening the sheet.
 */
@Composable
fun DetailItemStepperRow(
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DetailStepperButton(
            label = tr("← Previous", "← Sebelumnya"),
            enabled = hasPrevious,
            onClick = onPreviousClick,
            modifier = Modifier.weight(1f),
        )
        DetailStepperButton(
            label = tr("Next →", "Berikutnya →"),
            enabled = hasNext,
            onClick = onNextClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DetailStepperButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Box(
        modifier = modifier
            .height(40.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(colors.subtleFill)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

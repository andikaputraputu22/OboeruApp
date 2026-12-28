package com.acs.oboeruapp.core.designsystem.modifier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Tracks which list item keys have already played their initial entrance animation
 * so scrolling back up or updating item progress never re-triggers flickering fade-ins.
 */
@Stable
class ListEntranceTracker {
    private val animatedKeys = mutableSetOf<Any>()

    fun claimAnimation(
        itemKey: Any,
        index: Int,
        maxAnimatedIndex: Int = DEFAULT_MAX_ANIMATED_INDEX,
    ): Boolean {
        if (index !in 0 until maxAnimatedIndex) return false
        return animatedKeys.add(itemKey)
    }

    companion object {
        const val DEFAULT_MAX_ANIMATED_INDEX: Int = 6
    }
}

@Composable
fun rememberListEntranceTracker(vararg keys: Any?): ListEntranceTracker =
    remember(*keys) { ListEntranceTracker() }

/**
 * Subtle, GPU-only first-appearance stagger entrance (fade + small upward slide)
 * capped to the initial viewport items ([maxAnimatedIndex]).
 *
 * Reads animation progress strictly inside [graphicsLayer] (draw phase — zero per-frame
 * recomposition) and detaches the layer once finished so scrolling remains 120fps.
 */
fun Modifier.staggeredEntrance(
    tracker: ListEntranceTracker,
    itemKey: Any,
    index: Int,
    maxAnimatedIndex: Int = ListEntranceTracker.DEFAULT_MAX_ANIMATED_INDEX,
    staggerMillis: Int = 30,
    durationMillis: Int = 220,
    slideOffset: Dp = 14.dp,
): Modifier = composed {
    val shouldAnimate = remember(tracker, itemKey) {
        tracker.claimAnimation(
            itemKey = itemKey,
            index = index,
            maxAnimatedIndex = maxAnimatedIndex,
        )
    }
    if (!shouldAnimate) return@composed this

    var isFinished by remember(tracker, itemKey) { mutableStateOf(false) }
    if (isFinished) return@composed this

    val progress = remember(tracker, itemKey) { Animatable(0f) }
    val slideOffsetPx = with(LocalDensity.current) { slideOffset.toPx() }

    LaunchedEffect(tracker, itemKey) {
        try {
            val delayMs = (index.coerceAtLeast(0) * staggerMillis).toLong()
            if (delayMs > 0L) {
                delay(delayMs)
            }
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing,
                ),
            )
        } finally {
            isFinished = true
        }
    }

    this.graphicsLayer {
        val current = progress.value
        alpha = current
        translationY = (1f - current) * slideOffsetPx
    }
}

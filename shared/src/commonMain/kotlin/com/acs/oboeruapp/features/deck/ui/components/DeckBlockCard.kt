package com.acs.oboeruapp.features.deck.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_grammar
import oboeruapp.shared.generated.resources.ic_timer
import oboeruapp.shared.generated.resources.ic_vocabulary
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

private val CompletedGreen = Color(0xFF4ADE80)
private val ReviewOrange = Color(0xFFFB923C)

fun getBlockAccentColor(topic: DeckTopic, activityType: DeckActivityType): Color =
    when {
        activityType == DeckActivityType.REVIEW || topic == DeckTopic.ALL_REVIEW -> ReviewOrange
        topic == DeckTopic.HIRAGANA && activityType == DeckActivityType.CHART -> Color(0xFF38BDF8)
        topic == DeckTopic.HIRAGANA && activityType == DeckActivityType.FLASHCARD -> Color(0xFF818CF8)
        topic == DeckTopic.HIRAGANA && activityType == DeckActivityType.QUIZ -> CompletedGreen
        topic == DeckTopic.KATAKANA && activityType == DeckActivityType.CHART -> Color(0xFF22D3EE)
        topic == DeckTopic.KATAKANA && activityType == DeckActivityType.FLASHCARD -> Color(0xFFA78BFA)
        topic == DeckTopic.KATAKANA && activityType == DeckActivityType.QUIZ -> Color(0xFF2DD4BF)
        else -> Color(0xFF38BDF8)
    }

fun getBlockIcon(activityType: DeckActivityType): DrawableResource =
    when (activityType) {
        DeckActivityType.CHART -> Res.drawable.ic_book
        DeckActivityType.FLASHCARD -> Res.drawable.ic_vocabulary
        DeckActivityType.QUIZ -> Res.drawable.ic_grammar
        DeckActivityType.REVIEW -> Res.drawable.ic_timer
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DeckBlockCard(
    block: UserDeckBlock,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val accentColor = getBlockAccentColor(block.topic, block.activityType)
    val icon = getBlockIcon(block.activityType)
    val cardShape = RoundedCornerShape(22.dp)
    val iconShape = RoundedCornerShape(14.dp)

    val hasDueReviews = block.activityType == DeckActivityType.REVIEW && block.dueCount > 0
    val borderColor = when {
        block.isCompletedToday -> CompletedGreen.copy(alpha = 0.26f)
        hasDueReviews -> ReviewOrange.copy(alpha = 0.28f)
        else -> Color.White.copy(alpha = 0.07f)
    }

    val subtitle = when (block.activityType) {
        DeckActivityType.CHART -> "${block.topic.badgeLabel} · 104 characters"
        DeckActivityType.REVIEW -> {
            if (block.dueCount > 0) "Spaced repetition queue" else "All caught up for now"
        }
        DeckActivityType.FLASHCARD,
        DeckActivityType.QUIZ -> {
            if (!block.isGoalBased) {
                "${block.topic.badgeLabel} · ${block.completedToday} today"
            } else {
                val extraCount = (block.completedToday - block.dailyTarget).coerceAtLeast(0)
                when {
                    extraCount > 0 -> "Goal reached · +$extraCount extra"
                    block.isCompletedToday -> "Daily goal completed"
                    else -> {
                        val remaining = (block.dailyTarget - block.completedToday).coerceAtLeast(0)
                        "${block.topic.badgeLabel} · $remaining left today"
                    }
                }
            }
        }
    }

    val progress = block.progressFraction
    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        label = "deck_block_progress_${block.id}",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = borderColor, shape = cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick?.let { handler ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        handler()
                    }
                },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left tinted squircle icon badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(iconShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.26f), iconShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(icon),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(Modifier.width(14.dp))

            // Middle title + concise subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.displayTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(3.dp))

                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            // Right compact status pill (for goal & review blocks)
            when (block.activityType) {
                DeckActivityType.FLASHCARD,
                DeckActivityType.QUIZ -> {
                    if (block.isGoalBased) {
                        if (block.isCompletedToday) {
                            BlockStatusPill(
                                text = "Done",
                                tint = CompletedGreen,
                                showCheckIcon = true,
                            )
                        } else {
                            val pillTint = if (block.completedToday > 0) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            BlockStatusPill(
                                text = "${block.completedToday}/${block.dailyTarget}",
                                tint = pillTint,
                                useNeutralContainer = block.completedToday == 0,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }

                DeckActivityType.REVIEW -> {
                    if (block.dueCount > 0) {
                        BlockStatusPill(
                            text = "${block.dueCount} due",
                            tint = ReviewOrange,
                        )
                    } else {
                        BlockStatusPill(
                            text = "Clear",
                            tint = CompletedGreen,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                DeckActivityType.CHART -> Unit
            }

            Icon(
                imageVector = vectorResource(Res.drawable.ic_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(15.dp),
            )
        }

        // Bottom slim animated progress bar for daily-goal blocks
        if (progress != null) {
            Spacer(Modifier.height(12.dp))

            val barColor = if (block.isCompletedToday) CompletedGreen else accentColor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                if (animatedProgress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockStatusPill(
    text: String,
    tint: Color,
    showCheckIcon: Boolean = false,
    useNeutralContainer: Boolean = false,
) {
    val backgroundColor = if (useNeutralContainer) {
        Color.White.copy(alpha = 0.06f)
    } else {
        tint.copy(alpha = 0.14f)
    }
    val borderColor = if (useNeutralContainer) {
        Color.White.copy(alpha = 0.10f)
    } else {
        tint.copy(alpha = 0.28f)
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .border(1.dp, borderColor, CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showCheckIcon) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_check),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp),
            )
        }
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
        )
    }
}

@Preview
@Composable
private fun DeckBlockCardPreview() {
    OboeruTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DeckBlockCard(
                block = UserDeckBlock(
                    id = "1",
                    topic = DeckTopic.HIRAGANA,
                    activityType = DeckActivityType.CHART,
                    dailyTarget = 0,
                    sortOrder = 0,
                ),
                onClick = {},
            )
            DeckBlockCard(
                block = UserDeckBlock(
                    id = "2",
                    topic = DeckTopic.HIRAGANA,
                    activityType = DeckActivityType.FLASHCARD,
                    dailyTarget = 15,
                    sortOrder = 1,
                    completedToday = 18,
                ),
                onClick = {},
            )
            DeckBlockCard(
                block = UserDeckBlock(
                    id = "3",
                    topic = DeckTopic.HIRAGANA,
                    activityType = DeckActivityType.QUIZ,
                    dailyTarget = 10,
                    sortOrder = 2,
                    completedToday = 4,
                ),
                onClick = {},
            )
            DeckBlockCard(
                block = UserDeckBlock(
                    id = "4",
                    topic = DeckTopic.ALL_REVIEW,
                    activityType = DeckActivityType.REVIEW,
                    dailyTarget = 0,
                    sortOrder = 3,
                    dueCount = 12,
                ),
                onClick = {},
            )
            DeckBlockCard(
                block = UserDeckBlock(
                    id = "5",
                    topic = DeckTopic.ALL_REVIEW,
                    activityType = DeckActivityType.REVIEW,
                    dailyTarget = 0,
                    sortOrder = 4,
                    dueCount = 0,
                ),
                onClick = {},
            )
        }
    }
}

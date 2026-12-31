package com.acs.oboeruapp.features.deck.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizedDisplayTitle
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.domain.model.BlockIconCatalog
import com.acs.oboeruapp.features.deck.domain.model.BlockIconSpec
import com.acs.oboeruapp.features.deck.domain.model.BlockVectorIcon
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_chart
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_delete
import oboeruapp.shared.generated.resources.ic_drag
import oboeruapp.shared.generated.resources.ic_grammar
import oboeruapp.shared.generated.resources.ic_kanji
import oboeruapp.shared.generated.resources.ic_language
import oboeruapp.shared.generated.resources.ic_palette
import oboeruapp.shared.generated.resources.ic_play
import oboeruapp.shared.generated.resources.ic_question
import oboeruapp.shared.generated.resources.ic_star
import oboeruapp.shared.generated.resources.ic_timer
import oboeruapp.shared.generated.resources.ic_vocabulary
import oboeruapp.shared.generated.resources.ic_volume
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun getBlockAccentColor(topic: DeckTopic, activityType: DeckActivityType): Color {
    val colors = OboeruTheme.colors
    return when {
        activityType == DeckActivityType.REVIEW || topic == DeckTopic.ALL_REVIEW -> colors.orange
        topic == DeckTopic.HIRAGANA && activityType == DeckActivityType.CHART -> colors.sky
        topic == DeckTopic.HIRAGANA && activityType == DeckActivityType.FLASHCARD -> colors.indigo
        topic == DeckTopic.HIRAGANA && activityType == DeckActivityType.QUIZ -> colors.emerald
        topic == DeckTopic.KATAKANA && activityType == DeckActivityType.CHART -> colors.cyan
        topic == DeckTopic.KATAKANA && activityType == DeckActivityType.FLASHCARD -> colors.violet
        topic == DeckTopic.KATAKANA && activityType == DeckActivityType.QUIZ -> colors.teal
        topic == DeckTopic.N5_VOCAB && activityType == DeckActivityType.QUIZ -> colors.indigo
        topic == DeckTopic.N5_VOCAB -> colors.sky
        topic == DeckTopic.N5_KANJI && activityType == DeckActivityType.QUIZ -> colors.indigo
        topic == DeckTopic.N5_KANJI -> colors.violet
        topic == DeckTopic.N5_GRAMMAR && activityType == DeckActivityType.QUIZ -> colors.teal
        topic == DeckTopic.N5_GRAMMAR -> colors.emerald
        topic == DeckTopic.N5_READING -> colors.amber
        else -> colors.sky
    }
}

fun getBlockIcon(activityType: DeckActivityType): DrawableResource =
    when (activityType) {
        DeckActivityType.CHART,
        DeckActivityType.UNITS -> Res.drawable.ic_book
        DeckActivityType.FLASHCARD -> Res.drawable.ic_vocabulary
        DeckActivityType.QUIZ -> Res.drawable.ic_grammar
        DeckActivityType.REVIEW -> Res.drawable.ic_timer
    }

internal fun BlockVectorIcon.toDrawableResource(): DrawableResource =
    when (this) {
        BlockVectorIcon.BOOK -> Res.drawable.ic_book
        BlockVectorIcon.VOCABULARY -> Res.drawable.ic_vocabulary
        BlockVectorIcon.KANJI -> Res.drawable.ic_kanji
        BlockVectorIcon.GRAMMAR -> Res.drawable.ic_grammar
        BlockVectorIcon.TIMER -> Res.drawable.ic_timer
        BlockVectorIcon.STAR -> Res.drawable.ic_star
        BlockVectorIcon.CHART -> Res.drawable.ic_chart
        BlockVectorIcon.LANGUAGE -> Res.drawable.ic_language
        BlockVectorIcon.QUESTION -> Res.drawable.ic_question
        BlockVectorIcon.VOLUME -> Res.drawable.ic_volume
        BlockVectorIcon.PALETTE -> Res.drawable.ic_palette
        BlockVectorIcon.PLAY -> Res.drawable.ic_play
    }

@Composable
internal fun BlockIconBadge(
    activityType: DeckActivityType,
    customIcon: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    containerSize: Dp = 44.dp,
    iconSize: Dp = 21.dp,
    emojiFontSize: TextUnit = 20.sp,
) {
    val parsedIcon = remember(customIcon) { BlockIconCatalog.parse(customIcon) }
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        when (parsedIcon) {
            is BlockIconSpec.Emoji -> {
                Text(
                    text = parsedIcon.glyph,
                    fontSize = emojiFontSize,
                    lineHeight = emojiFontSize,
                )
            }
            is BlockIconSpec.Vector -> {
                Icon(
                    imageVector = vectorResource(parsedIcon.icon.toDrawableResource()),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize),
                )
            }
            null -> {
                Icon(
                    imageVector = vectorResource(getBlockIcon(activityType)),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DeckBlockCard(
    block: UserDeckBlock,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isEditMode: Boolean = false,
    canReorder: Boolean = true,
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    onDeleteClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val colors = OboeruTheme.colors
    val accentColor = getBlockAccentColor(block.topic, block.activityType)
    val cardShape = RoundedCornerShape(22.dp)

    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isHolding by remember { mutableStateOf(false) }
    var isTapAnimating by remember { mutableStateOf(false) }
    val cardScale = remember { Animatable(1f) }

    LaunchedEffect(isPressed, isEditMode, onLongClick != null) {
        if (isPressed && !isEditMode && onLongClick != null) {
            delay(160L)
            isHolding = true
        } else {
            isHolding = false
        }
    }

    LaunchedEffect(isPressed, isHolding, isEditMode, isTapAnimating) {
        if (isTapAnimating) return@LaunchedEffect
        when {
            isEditMode -> cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
            )
            isHolding -> cardScale.animateTo(
                targetValue = 1.035f,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            isPressed -> cardScale.animateTo(
                targetValue = 0.96f,
                animationSpec = tween(durationMillis = 70),
            )
            else -> cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val hasDueReviews = block.activityType == DeckActivityType.REVIEW && block.dueCount > 0
    val borderColor = when {
        isDragging || isHolding -> colors.cardBorderStrong
        block.isCompletedToday -> colors.emerald.copy(alpha = 0.28f)
        hasDueReviews -> colors.orange.copy(alpha = 0.30f)
        else -> colors.cardBorder
    }

    val language = LocalAppLanguage.current
    val subtitle = when (block.activityType) {
        DeckActivityType.CHART -> tr(
            "${block.topic.badgeLabel} · 104 characters",
            "${block.topic.badgeLabel} · 104 karakter",
        )
        DeckActivityType.UNITS -> when {
            block.allUnitsCompleted -> tr("All units mastered", "Semua unit dikuasai")
            block.activeUnitNumber != null && !block.activeUnitTitle.isNullOrBlank() -> tr(
                "Up next: Unit ${block.activeUnitNumber} · ${block.activeUnitTitle}",
                "Berikutnya: Unit ${block.activeUnitNumber} · ${block.activeUnitTitle}",
            )
            block.activeUnitHint != null -> block.activeUnitHint
            else -> when (block.topic) {
                DeckTopic.N5_VOCAB -> tr("JLPT N5 · 12 units · 240 words", "JLPT N5 · 12 unit · 240 kata")
                DeckTopic.N5_KANJI -> tr("JLPT N5 · 8 units · 80 kanji", "JLPT N5 · 8 unit · 80 kanji")
                DeckTopic.N5_GRAMMAR -> tr("JLPT N5 · 8 units · 48 patterns", "JLPT N5 · 8 unit · 48 pola")
                DeckTopic.N5_READING -> tr("JLPT N5 · 4 units · 16 passages", "JLPT N5 · 4 unit · 16 bacaan")
                else -> tr("${block.topic.badgeLabel} · Browse units", "${block.topic.badgeLabel} · Lihat unit")
            }
        }
        DeckActivityType.REVIEW -> {
            if (block.dueCount > 0) {
                tr("Unified SRS queue · Kana & N5", "Antrean SRS terpadu · Kana & N5")
            } else {
                tr("All caught up for now", "Semua ulasan selesai")
            }
        }
        DeckActivityType.FLASHCARD,
        DeckActivityType.QUIZ -> {
            val contextTag = block.activeUnitShortTag ?: block.topic.badgeLabel
            if (!block.isGoalBased) {
                tr("$contextTag · ${block.completedToday} today", "$contextTag · ${block.completedToday} hari ini")
            } else {
                val extraCount = (block.completedToday - block.dailyTarget).coerceAtLeast(0)
                when {
                    extraCount > 0 -> tr(
                        "Goal reached · +$extraCount extra",
                        "Target tercapai · +$extraCount ekstra",
                    )
                    block.isCompletedToday -> tr("Daily goal completed", "Target harian tercapai")
                    else -> {
                        val remaining = (block.dailyTarget - block.completedToday).coerceAtLeast(0)
                        tr("$contextTag · $remaining left today", "$contextTag · sisa $remaining hari ini")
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

    val interactionModifier = if (isEditMode) {
        Modifier
    } else {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (!isTapAnimating) {
                    isTapAnimating = true
                    scope.launch {
                        try {
                            cardScale.animateTo(
                                targetValue = 0.955f,
                                animationSpec = tween(durationMillis = 65),
                            )
                            currentOnClick()
                            cardScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                        } finally {
                            isTapAnimating = false
                        }
                    }
                }
            },
            onLongClick = onLongClick?.let { handler ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    handler()
                }
            },
        )
    }

    Column(
        modifier = modifier
            .then(if (isHolding) Modifier.zIndex(1f) else Modifier)
            .graphicsLayer {
                scaleX = cardScale.value
                scaleY = cardScale.value
            }
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = borderColor, shape = cardShape)
            .then(interactionModifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left tinted circular icon badge (morphs into Delete button in edit mode)
            val showLeadingDelete = isEditMode && onDeleteClick != null
            AnimatedContent(
                targetState = showLeadingDelete,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180)))
                        .togetherWith(
                            fadeOut(tween(130)) + scaleOut(targetScale = 0.85f, animationSpec = tween(130)),
                        )
                },
                label = "deck_leading_badge_${block.id}",
            ) { isDeleteBadge ->
                if (isDeleteBadge) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                colors.softRed.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                            )
                            .clickable(
                                enabled = isEditMode && !isDragging && onDeleteClick != null,
                                onClick = { onDeleteClick?.invoke() },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_delete),
                            contentDescription = tr("Remove block", "Hapus blok"),
                            tint = colors.softRed,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    BlockIconBadge(
                        activityType = block.activityType,
                        customIcon = block.customIcon,
                        accentColor = accentColor,
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            // Middle title + concise subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.localizedDisplayTitle(language),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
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

            if (isEditMode) {
                if (canReorder) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .then(dragHandleModifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_drag),
                            contentDescription = tr("Drag to reorder", "Geser untuk urutkan"),
                            tint = if (isDragging) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(10.dp))
                // Right compact status pill (for goal & review blocks)
                when (block.activityType) {
                    DeckActivityType.FLASHCARD,
                    DeckActivityType.QUIZ -> {
                        if (block.isGoalBased) {
                            if (block.isCompletedToday) {
                                BlockStatusPill(
                                    text = tr("Done", "Selesai"),
                                    tint = colors.emerald,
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
                                text = tr("${block.dueCount} due", "${block.dueCount} jatuh tempo"),
                                tint = colors.orange,
                            )
                        } else {
                            BlockStatusPill(
                                text = tr("Clear", "Aman"),
                                tint = colors.emerald,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }

                    DeckActivityType.CHART,
                    DeckActivityType.UNITS -> Unit
                }

                Icon(
                    imageVector = vectorResource(Res.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        // Bottom slim animated progress bar for daily-goal blocks
        if (progress != null) {
            Spacer(Modifier.height(12.dp))

            val barColor = if (block.isCompletedToday) colors.emerald else accentColor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.progressTrack),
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
    val colors = OboeruTheme.colors
    val backgroundColor = if (useNeutralContainer) {
        colors.subtleFill
    } else {
        tint.copy(alpha = 0.14f)
    }
    val borderColor = if (useNeutralContainer) {
        colors.cardBorderStrong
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

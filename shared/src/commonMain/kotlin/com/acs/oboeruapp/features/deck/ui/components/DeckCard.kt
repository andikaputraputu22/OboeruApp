package com.acs.oboeruapp.features.deck.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.acs.oboeruapp.core.designsystem.modifier.rememberListEntranceTracker
import com.acs.oboeruapp.core.designsystem.modifier.staggeredEntrance
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.domain.model.moveItem
import kotlinx.coroutines.delay

private val BlockCardSpacing = 12.dp
private val BlockCardShape = RoundedCornerShape(22.dp)
private const val PendingOrderTimeoutMillis = 1_500L

@Composable
fun DeckCard(
    blocks: List<UserDeckBlock>,
    onBlockClick: (UserDeckBlock) -> Unit,
    modifier: Modifier = Modifier,
    onBlockLongClick: ((UserDeckBlock) -> Unit)? = null,
    isEditMode: Boolean = false,
    onReorderBlocks: (List<String>) -> Unit = {},
    onDeleteBlock: (UserDeckBlock) -> Unit = {},
    onDragStateChange: (Boolean) -> Unit = {},
) {
    val density = LocalDensity.current
    val spacingPx = remember(density) { with(density) { BlockCardSpacing.toPx() } }
    val haptic = LocalHapticFeedback.current
    val currentOnReorderBlocks by rememberUpdatedState(onReorderBlocks)
    val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)

    var localBlocks by remember { mutableStateOf(blocks) }
    var draggingBlockId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragStartOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingCommittedIds by remember { mutableStateOf<List<String>?>(null) }
    val itemHeights = remember { mutableStateMapOf<String, Int>() }
    val entranceTracker = rememberListEntranceTracker()

    // Keep optimistic order while DB persistence emits, while still applying live field updates.
    LaunchedEffect(blocks, draggingBlockId, pendingCommittedIds) {
        if (draggingBlockId != null) return@LaunchedEffect
        val activeIds = blocks.mapTo(HashSet(blocks.size)) { it.id }
        itemHeights.keys.retainAll(activeIds)
        val pending = pendingCommittedIds
        if (pending != null) {
            val currentIds = blocks.map { it.id }
            if (currentIds != pending) {
                val byId = blocks.associateBy { it.id }
                if (pending.size == blocks.size && pending.all { it in byId }) {
                    localBlocks = pending.mapNotNull { byId[it] }
                    return@LaunchedEffect
                }
            }
            pendingCommittedIds = null
        }
        localBlocks = blocks
    }

    LaunchedEffect(pendingCommittedIds) {
        if (pendingCommittedIds != null) {
            delay(PendingOrderTimeoutMillis)
            pendingCommittedIds = null
        }
    }

    val canReorder = localBlocks.size > 1

    LaunchedEffect(isEditMode, canReorder) {
        if ((!isEditMode || !canReorder) && draggingBlockId != null) {
            draggingBlockId = null
            dragOffsetY = 0f
            dragStartOrder = emptyList()
            currentOnDragStateChange(false)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            currentOnDragStateChange(false)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BlockCardSpacing),
    ) {
        localBlocks.forEachIndexed { index, block ->
            key(block.id) {
                val isDragging = draggingBlockId == block.id
                val isDimmed = draggingBlockId != null && !isDragging
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.02f else 1f,
                    label = "deck_drag_scale_${block.id}",
                )
                val alpha by animateFloatAsState(
                    targetValue = if (isDimmed) 0.72f else 1f,
                    label = "deck_drag_alpha_${block.id}",
                )
                val elevation by animateDpAsState(
                    targetValue = if (isDragging) 10.dp else 0.dp,
                    label = "deck_drag_elevation_${block.id}",
                )

                val dragHandleModifier = if (isEditMode && canReorder) {
                    Modifier.pointerInput(block.id, spacingPx) {
                        fun finishDrag(commit: Boolean) {
                            if (draggingBlockId != block.id) return
                            val finalIds = localBlocks.map { it.id }
                            if (commit && finalIds != dragStartOrder) {
                                pendingCommittedIds = finalIds
                                currentOnReorderBlocks(finalIds)
                            }
                            draggingBlockId = null
                            dragOffsetY = 0f
                            dragStartOrder = emptyList()
                            currentOnDragStateChange(false)
                        }

                        detectDragGestures(
                            onDragStart = {
                                if (draggingBlockId != null) return@detectDragGestures
                                draggingBlockId = block.id
                                dragOffsetY = 0f
                                dragStartOrder = localBlocks.map { it.id }
                                currentOnDragStateChange(true)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragEnd = { finishDrag(commit = true) },
                            onDragCancel = { finishDrag(commit = true) },
                            onDrag = { change, dragAmount ->
                                if (draggingBlockId != block.id) return@detectDragGestures
                                change.consume()
                                dragOffsetY += dragAmount.y

                                var currentIndex = localBlocks.indexOfFirst { it.id == block.id }
                                if (currentIndex < 0) return@detectDragGestures

                                while (dragOffsetY > 0f && currentIndex < localBlocks.lastIndex) {
                                    val nextId = localBlocks[currentIndex + 1].id
                                    val nextHeight = itemHeights[nextId] ?: 0
                                    if (nextHeight <= 0) break
                                    val step = nextHeight + spacingPx
                                    if (dragOffsetY <= step / 2f) break
                                    localBlocks = localBlocks.moveItem(currentIndex, currentIndex + 1)
                                    dragOffsetY -= step
                                    currentIndex += 1
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }

                                while (dragOffsetY < 0f && currentIndex > 0) {
                                    val prevId = localBlocks[currentIndex - 1].id
                                    val prevHeight = itemHeights[prevId] ?: 0
                                    if (prevHeight <= 0) break
                                    val step = prevHeight + spacingPx
                                    if (dragOffsetY >= -step / 2f) break
                                    localBlocks = localBlocks.moveItem(currentIndex, currentIndex - 1)
                                    dragOffsetY += step
                                    currentIndex -= 1
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                }

                DeckBlockCard(
                    block = block,
                    onClick = { onBlockClick(block) },
                    onLongClick = onBlockLongClick?.let { handler -> { handler(block) } },
                    isEditMode = isEditMode,
                    canReorder = canReorder,
                    isDragging = isDragging,
                    dragHandleModifier = dragHandleModifier,
                    onDeleteClick = if (isEditMode) {
                        {
                            if (draggingBlockId == null) {
                                onDeleteBlock(block)
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .staggeredEntrance(
                            tracker = entranceTracker,
                            itemKey = block.id,
                            index = index,
                        )
                        .then(if (isDragging) Modifier.zIndex(1f) else Modifier)
                        .onGloballyPositioned { coordinates ->
                            val measured = coordinates.size.height
                            if (measured > 0 && itemHeights[block.id] != measured) {
                                itemHeights[block.id] = measured
                            }
                        }
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            shadowElevation = elevation.toPx()
                            shape = BlockCardShape
                            clip = false
                        },
                )
            }
        }
    }
}

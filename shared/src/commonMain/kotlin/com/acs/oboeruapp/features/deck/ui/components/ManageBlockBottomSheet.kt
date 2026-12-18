package com.acs.oboeruapp.features.deck.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.features.deck.domain.model.BLOCK_CUSTOM_TITLE_MAX_LENGTH
import com.acs.oboeruapp.features.deck.domain.model.BlockIconCatalog
import com.acs.oboeruapp.features.deck.domain.model.BlockIconSpec
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.domain.model.normalizeCustomBlockTitle
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close
import org.jetbrains.compose.resources.vectorResource

private enum class BlockIconTab {
    ICONS,
    EMOJI,
}

private const val IconGridColumns = 6
private const val EmojiGridRows = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageBlockBottomSheet(
    block: UserDeckBlock,
    onDismiss: () -> Unit,
    onSaveBlock: (blockId: String, dailyTarget: Int, customTitle: String?, customIcon: String?) -> Unit,
    onRemoveBlock: (blockId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = OboeruTheme.colors
    val focusManager = LocalFocusManager.current
    val accentColor = getBlockAccentColor(block.topic, block.activityType)
    val cardBg = MaterialTheme.colorScheme.surfaceVariant.copy(
        alpha = if (colors.isDark) 0.42f else 0.50f,
    )

    var editedTitle by remember(block.id, block.customTitle) {
        mutableStateOf(block.customTitle.orEmpty())
    }
    var selectedIcon by remember(block.id, block.customIcon) {
        mutableStateOf(BlockIconCatalog.normalize(block.customIcon))
    }
    var iconTab by remember(block.id) {
        val initial = if (BlockIconCatalog.parse(block.customIcon) is BlockIconSpec.Emoji) {
            BlockIconTab.EMOJI
        } else {
            BlockIconTab.ICONS
        }
        mutableStateOf(initial)
    }
    var editedTarget by remember(block.id, block.dailyTarget) {
        mutableIntStateOf(block.dailyTarget.coerceAtLeast(5))
    }

    val normalizedTitle = normalizeCustomBlockTitle(editedTitle)
    val normalizedOriginalTitle = normalizeCustomBlockTitle(block.customTitle)
    val normalizedIcon = BlockIconCatalog.normalize(selectedIcon)
    val normalizedOriginalIcon = BlockIconCatalog.normalize(block.customIcon)
    val targetChanged = block.isGoalBased && editedTarget != block.dailyTarget
    val hasChanges = targetChanged ||
        normalizedTitle != normalizedOriginalTitle ||
        normalizedIcon != normalizedOriginalIcon
    val hasDraftCustomization = normalizedTitle != null || normalizedIcon != null

    val previewTitle = normalizedTitle ?: block.defaultDisplayTitle
    val statusSubtitle = when (block.activityType) {
        DeckActivityType.CHART -> "${block.topic.badgeLabel} · Reference table"
        DeckActivityType.UNITS -> "${block.topic.badgeLabel} · Curriculum units"
        DeckActivityType.REVIEW -> if (block.dueCount <= 0) "All caught up" else "${block.dueCount} items due"
        DeckActivityType.FLASHCARD,
        DeckActivityType.QUIZ -> if (block.isGoalBased) {
            "${block.topic.badgeLabel} · ${block.completedToday}/$editedTarget today"
        } else {
            "${block.topic.badgeLabel} · ${block.completedToday} today"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            // Centered Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Manage block",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                SheetIconCircleButton(
                    icon = Res.drawable.ic_close,
                    contentDescription = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Spacer(Modifier.height(16.dp))

            // Live Block Preview Card
            val previewShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(previewShape)
                    .background(cardBg)
                    .border(width = 1.dp, color = colors.cardBorder, shape = previewShape)
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BlockIconBadge(
                    activityType = block.activityType,
                    customIcon = normalizedIcon,
                    accentColor = accentColor,
                    containerSize = 42.dp,
                    iconSize = 20.dp,
                    emojiFontSize = 19.sp,
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = previewTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusSubtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Title Input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Title",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (editedTitle.isNotEmpty()) {
                    Text(
                        text = "${editedTitle.length}/$BLOCK_CUSTOM_TITLE_MAX_LENGTH",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = editedTitle,
                onValueChange = { incoming ->
                    val singleLine = incoming.replace("\r", "").replace("\n", " ")
                    editedTitle = singleLine.take(BLOCK_CUSTOM_TITLE_MAX_LENGTH)
                },
                placeholder = {
                    Text(
                        text = block.defaultDisplayTitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = if (editedTitle.isNotEmpty()) {
                    {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(colors.subtleFill)
                                .clickable { editedTitle = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_close),
                                contentDescription = "Clear title",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedBorderColor = colors.cardBorderStrong,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(20.dp))

            // Icon Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Icon",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (normalizedIcon != null) {
                    Text(
                        text = "Use default",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentColor,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedIcon = null }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            OboeruSegmentedSwitcher(
                options = listOf(
                    BlockIconTab.ICONS to "Icons",
                    BlockIconTab.EMOJI to "Emoji",
                ),
                selectedOption = iconTab,
                onOptionSelected = { iconTab = it },
                containerColor = MaterialTheme.colorScheme.surface,
            )

            Spacer(Modifier.height(12.dp))

            when (iconTab) {
                BlockIconTab.ICONS -> {
                    BlockIconGrid(
                        items = BlockIconCatalog.vectorIcons,
                        columns = IconGridColumns,
                    ) { vectorIcon ->
                        val encoded = BlockIconSpec.Vector(vectorIcon).encode()
                        val isSelected = normalizedIcon == encoded
                        IconPickerCircle(
                            isSelected = isSelected,
                            accentColor = accentColor,
                            onClick = { selectedIcon = if (isSelected) null else encoded },
                        ) {
                            Icon(
                                imageVector = vectorResource(vectorIcon.toDrawableResource()),
                                contentDescription = vectorIcon.contentDescription,
                                tint = if (isSelected) {
                                    accentColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                BlockIconTab.EMOJI -> {
                    val emojiGridState = rememberLazyGridState()
                    val selectedEmoji = (BlockIconCatalog.parse(normalizedIcon) as? BlockIconSpec.Emoji)?.glyph
                    LaunchedEffect(block.id) {
                        val initialIndex = selectedEmoji?.let { BlockIconCatalog.emojis.indexOf(it) } ?: -1
                        if (initialIndex > 0) {
                            emojiGridState.scrollToItem(initialIndex)
                        }
                    }

                    LazyHorizontalGrid(
                        rows = GridCells.Fixed(EmojiGridRows),
                        state = emojiGridState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp * EmojiGridRows + 10.dp * (EmojiGridRows - 1)),
                    ) {
                        items(
                            items = BlockIconCatalog.emojis,
                            key = { it },
                        ) { glyph ->
                            val encoded = BlockIconSpec.Emoji(glyph).encode()
                            val isSelected = normalizedIcon == encoded
                            IconPickerCircle(
                                isSelected = isSelected,
                                accentColor = accentColor,
                                onClick = { selectedIcon = if (isSelected) null else encoded },
                            ) {
                                Text(
                                    text = glyph,
                                    fontSize = 20.sp,
                                    lineHeight = 20.sp,
                                )
                            }
                        }
                    }
                }
            }

            if (block.isGoalBased) {
                Spacer(Modifier.height(20.dp))

                Text(
                    text = "Daily goal (items per day)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp),
                )

                Spacer(Modifier.height(10.dp))

                DailyGoalPresetRow(
                    selectedTarget = editedTarget,
                    accentColor = accentColor,
                    onSelectTarget = { editedTarget = it },
                )
            }

            Spacer(Modifier.height(22.dp))

            // Primary Save Action Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasChanges) {
                            colors.ctaBackground
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
                    .clickable(enabled = hasChanges) {
                        focusManager.clearFocus()
                        onSaveBlock(
                            block.id,
                            if (block.isGoalBased) editedTarget else 0,
                            normalizedTitle,
                            normalizedIcon,
                        )
                        onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Save changes",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasChanges) {
                        colors.ctaContent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            if (hasDraftCustomization) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Reset title & icon",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                editedTitle = ""
                                selectedIcon = null
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(
                color = colors.divider,
                thickness = 1.dp,
            )
            Spacer(Modifier.height(16.dp))

            // Remove Action Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
                        shape = CircleShape,
                    )
                    .clickable {
                        onRemoveBlock(block.id)
                        onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Remove from Home",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Your learning progress stays safe in My Japanese.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun <T> BlockIconGrid(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    itemContent: @Composable (T) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { item ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        itemContent(item)
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun IconPickerCircle(
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = OboeruTheme.colors
    val selectionBorder = if (isSelected) {
        Modifier.border(width = 1.5.dp, color = accentColor, shape = CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (isSelected) accentColor.copy(alpha = 0.18f) else colors.subtleFill)
            .then(selectionBorder)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

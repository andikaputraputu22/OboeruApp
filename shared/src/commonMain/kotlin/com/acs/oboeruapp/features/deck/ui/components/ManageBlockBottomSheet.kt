package com.acs.oboeruapp.features.deck.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismissWithAction
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizedDefaultTitle
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.domain.model.BLOCK_CUSTOM_TITLE_MAX_LENGTH
import com.acs.oboeruapp.features.deck.domain.model.BlockIconCatalog
import com.acs.oboeruapp.features.deck.domain.model.BlockIconSpec
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.domain.model.normalizeCustomBlockTitle
import kotlin.math.roundToInt
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_delete
import org.jetbrains.compose.resources.vectorResource

private enum class BlockIconTab {
    ICONS,
    EMOJI,
}

private const val IconGridColumns = 6
private const val EmojiGridRows = 3
private val IconCircleSize = 44.dp
private val IconGridSpacing = 8.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageBlockBottomSheet(
    block: UserDeckBlock,
    onDismiss: () -> Unit,
    onSaveBlock: (blockId: String, dailyTarget: Int, customTitle: String?, customIcon: String?) -> Unit,
    onRemoveBlock: (blockId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissWithAction = rememberAnimatedSheetDismissWithAction(sheetState, onDismiss)
    val scrollState = rememberScrollState()
    val canScroll by remember {
        derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE }
    }
    val focusManager = LocalFocusManager.current
    val accentColor = getBlockAccentColor(block.topic, block.activityType)
    val cardBg = MaterialTheme.colorScheme.surfaceVariant.copy(
        alpha = if (colors.isDark) 0.42f else 0.50f,
    )

    LaunchedEffect(block.id) {
        scrollState.scrollTo(0)
    }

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

    val language = LocalAppLanguage.current
    val defaultBlockTitle = block.localizedDefaultTitle(language)
    val previewTitle = normalizedTitle ?: defaultBlockTitle
    val statusSubtitle = when (block.activityType) {
        DeckActivityType.CHART -> tr(
            "${block.topic.badgeLabel} · Reference table",
            "${block.topic.badgeLabel} · Tabel referensi",
        )
        DeckActivityType.UNITS -> tr(
            "${block.topic.badgeLabel} · Curriculum units",
            "${block.topic.badgeLabel} · Unit kurikulum",
        )
        DeckActivityType.REVIEW -> if (block.dueCount <= 0) {
            tr("All caught up", "Semua ulasan selesai")
        } else {
            tr("${block.dueCount} items due", "${block.dueCount} item jatuh tempo")
        }
        DeckActivityType.FLASHCARD,
        DeckActivityType.QUIZ -> if (block.isGoalBased) {
            tr(
                "${block.topic.badgeLabel} · ${block.completedToday}/$editedTarget today",
                "${block.topic.badgeLabel} · ${block.completedToday}/$editedTarget hari ini",
            )
        } else {
            tr(
                "${block.topic.badgeLabel} · ${block.completedToday} today",
                "${block.topic.badgeLabel} · ${block.completedToday} hari ini",
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Fixed Header (matches GrammarLessonBottomSheet)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Manage block", "Atur blok"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                SheetIconCircleButton(
                    icon = Res.drawable.ic_close,
                    contentDescription = tr("Close", "Tutup"),
                    onClick = { dismissWithAction(null) },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Spacer(Modifier.height(10.dp))

            // Scrollable Form Content (only enables scrolling when content overflows viewport)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(state = scrollState, enabled = canScroll)
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 20.dp),
            ) {
                // Live Block Preview Card
                val previewShape = RoundedCornerShape(18.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(previewShape)
                        .background(cardBg)
                        .border(width = 1.dp, color = colors.cardBorder, shape = previewShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            fontSize = 15.sp,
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

                    if (hasDraftCustomization) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("Reset", "Reset"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.subtleFill)
                                .clickable {
                                    editedTitle = ""
                                    selectedIcon = null
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Title Input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("Title", "Judul"),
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
                            text = defaultBlockTitle,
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
                                    contentDescription = tr("Clear title", "Hapus judul"),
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

                Spacer(Modifier.height(16.dp))

                // Icon Picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("Icon", "Ikon"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (normalizedIcon != null) {
                        Text(
                            text = tr("Use default", "Gunakan default"),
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
                        BlockIconTab.ICONS to tr("Icons", "Ikon"),
                        BlockIconTab.EMOJI to tr("Emoji", "Emoji"),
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
                        EmojiHorizontalStrip(
                            blockId = block.id,
                            normalizedIcon = normalizedIcon,
                            accentColor = accentColor,
                            onSelectIcon = { selectedIcon = it },
                        )
                    }
                }

                if (block.isGoalBased) {
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = tr("Daily goal (items per day)", "Target harian (item per hari)"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp),
                    )

                    Spacer(Modifier.height(8.dp))

                    DailyGoalPresetRow(
                        selectedTarget = editedTarget,
                        accentColor = accentColor,
                        onSelectTarget = { editedTarget = it },
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Inline Action Row: Save changes + Remove icon button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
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
                                val targetToSave = if (block.isGoalBased) editedTarget else 0
                                dismissWithAction {
                                    onSaveBlock(
                                        block.id,
                                        targetToSave,
                                        normalizedTitle,
                                        normalizedIcon,
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tr("Save changes", "Simpan perubahan"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasChanges) {
                                colors.ctaContent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
                                shape = CircleShape,
                            )
                            .clickable {
                                focusManager.clearFocus()
                                dismissWithAction {
                                    onRemoveBlock(block.id)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_delete),
                            contentDescription = tr("Remove from Home", "Hapus dari Beranda"),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = tr(
                        "Your learning progress stays safe in My Japanese.",
                        "Progres belajarmu tetap aman di Bahasa Jepang.",
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun EmojiHorizontalStrip(
    blockId: String,
    normalizedIcon: String?,
    accentColor: Color,
    onSelectIcon: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = remember { BlockIconCatalog.emojis.chunked(EmojiGridRows) }
    val horizontalScrollState = rememberScrollState()
    val density = LocalDensity.current
    val columnStepPx = remember(density) {
        with(density) { (IconCircleSize + IconGridSpacing).toPx() }
    }

    LaunchedEffect(blockId) {
        val selectedGlyph = (BlockIconCatalog.parse(normalizedIcon) as? BlockIconSpec.Emoji)?.glyph
        val initialIndex = selectedGlyph?.let { BlockIconCatalog.emojis.indexOf(it) } ?: -1
        val columnIndex = if (initialIndex >= 0) initialIndex / EmojiGridRows else -1
        if (columnIndex > 0) {
            horizontalScrollState.scrollTo((columnIndex * columnStepPx).roundToInt())
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(horizontalScrollState)
            .padding(end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(IconGridSpacing),
    ) {
        columns.forEach { columnEmojis ->
            Column(verticalArrangement = Arrangement.spacedBy(IconGridSpacing)) {
                columnEmojis.forEach { glyph ->
                    val encoded = BlockIconSpec.Emoji(glyph).encode()
                    val isSelected = normalizedIcon == encoded
                    IconPickerCircle(
                        isSelected = isSelected,
                        accentColor = accentColor,
                        onClick = { onSelectIcon(if (isSelected) null else encoded) },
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
                horizontalArrangement = Arrangement.spacedBy(IconGridSpacing),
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
            .size(IconCircleSize)
            .clip(CircleShape)
            .background(if (isSelected) accentColor.copy(alpha = 0.18f) else colors.subtleFill)
            .then(selectionBorder)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

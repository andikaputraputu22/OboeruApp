package com.acs.oboeruapp.features.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.domain.model.DailySummary
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import com.acs.oboeruapp.features.deck.ui.components.DeckCard
import com.acs.oboeruapp.features.deck.ui.components.ManageBlockBottomSheet
import com.acs.oboeruapp.features.home.DailySummaryCalculator
import com.acs.oboeruapp.features.home.HomeViewModel
import com.acs.oboeruapp.features.home.ui.components.DailyReminderPromptCard
import com.acs.oboeruapp.features.home.ui.components.DailySummaryBanner
import com.acs.oboeruapp.features.home.ui.components.UserHeader
import com.acs.oboeruapp.features.profile.ui.components.DailyReminderBottomSheet
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_reorder
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = koinViewModel(),
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    onProfileClick: () -> Unit = {},
    onOpenStatistics: () -> Unit = {},
    onBlockClick: (UserDeckBlock) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var managingBlockId by remember { mutableStateOf<String?>(null) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var isReorderMode by remember { mutableStateOf(false) }
    var isDraggingBlock by remember { mutableStateOf(false) }
    val managingBlock = uiState.deckBlocks.firstOrNull { it.id == managingBlockId }

    LaunchedEffect(uiState.deckBlocks.size) {
        if (uiState.deckBlocks.size <= 1) {
            isReorderMode = false
            isDraggingBlock = false
        }
    }

    HomeScreenContent(
        uiState = uiState,
        topBarPadding = topBarPadding,
        bottomBarPadding = bottomBarPadding,
        isReorderMode = isReorderMode,
        isDraggingBlock = isDraggingBlock,
        onToggleReorderMode = {
            val next = !isReorderMode
            isReorderMode = next
            if (next) {
                managingBlockId = null
            } else {
                isDraggingBlock = false
            }
        },
        onReorderBlocks = viewModel::reorderBlocks,
        onDragStateChange = { dragging -> isDraggingBlock = dragging },
        onProfileClick = onProfileClick,
        onOpenStatistics = onOpenStatistics,
        onReminderClick = {
            viewModel.refreshReminderPermission()
            showReminderSheet = true
        },
        onDismissReminderPrompt = viewModel::onDismissReminderPrompt,
        onBlockClick = onBlockClick,
        onBlockLongClick = { block -> managingBlockId = block.id },
    )

    managingBlock?.let { block ->
        ManageBlockBottomSheet(
            block = block,
            onDismiss = { managingBlockId = null },
            onSaveBlock = viewModel::updateBlock,
            onRemoveBlock = viewModel::removeBlock,
        )
    }

    if (showReminderSheet) {
        DailyReminderBottomSheet(
            config = uiState.reminder.config,
            permissionState = uiState.reminder.permissionState,
            isUpdating = uiState.reminder.isUpdating,
            error = uiState.reminder.error,
            deniedAttentionTick = uiState.reminder.deniedAttentionTick,
            onToggleEnabled = viewModel::onToggleReminder,
            onSelectTime = viewModel::onSelectReminderTime,
            onOpenSettings = viewModel::onOpenNotificationSettings,
            onRefreshPermission = viewModel::refreshReminderPermission,
            onDismiss = { showReminderSheet = false },
        )
    }
}

@Composable
private fun HomeScreenContent(
    uiState: HomeUiState,
    topBarPadding: Dp = 0.dp,
    bottomBarPadding: Dp = 0.dp,
    isReorderMode: Boolean = false,
    isDraggingBlock: Boolean = false,
    onToggleReorderMode: () -> Unit = {},
    onReorderBlocks: (List<String>) -> Unit = {},
    onDragStateChange: (Boolean) -> Unit = {},
    onProfileClick: () -> Unit = {},
    onOpenStatistics: () -> Unit = {},
    onReminderClick: () -> Unit = {},
    onDismissReminderPrompt: () -> Unit = {},
    onBlockClick: (UserDeckBlock) -> Unit = {},
    onBlockLongClick: (UserDeckBlock) -> Unit = {},
) {
    val colors = OboeruTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = !isDraggingBlock,
        contentPadding = PaddingValues(
            start = 16.dp,
            top = topBarPadding + 16.dp,
            end = 16.dp,
            bottom = bottomBarPadding + 16.dp,
        )
    ) {
        item(key = "user_header") {
            UserHeader(
                isAuthenticated = uiState.isAuthenticated,
                photoUrl = uiState.photoUrl,
                displayName = uiState.displayName,
                onProfileClick = onProfileClick,
                greeting = uiState.greeting,
                isReminderEnabled = uiState.reminder.config.enabled,
                onNotificationClick = onReminderClick,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }

        if (uiState.dailySummary.totalGoals > 0 || uiState.dailySummary.streakDays > 0) {
            item(key = "daily_summary") {
                val pendingGoalBlocks = remember(uiState.deckBlocks) {
                    DailySummaryCalculator.selectPendingGoalBlocks(uiState.deckBlocks)
                }
                DailySummaryBanner(
                    summary = uiState.dailySummary,
                    pendingGoalBlocks = pendingGoalBlocks,
                    onOpenStatistics = onOpenStatistics,
                    onContinueClick = onBlockClick,
                    modifier = Modifier.padding(bottom = if (uiState.reminder.showHomePrompt) 12.dp else 22.dp),
                )
            }
        }

        if (!uiState.isLoading && uiState.reminder.showHomePrompt) {
            item(key = "daily_reminder_prompt") {
                DailyReminderPromptCard(
                    onSetUpClick = onReminderClick,
                    onDismissClick = onDismissReminderPrompt,
                    modifier = Modifier
                        .animateItem()
                        .padding(bottom = 22.dp),
                )
            }
        }

        if (!uiState.isLoading && uiState.deckBlocks.isEmpty()) {
            item(key = "empty_blocks") {
                Box(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = tr("No learning blocks yet", "Belum ada blok belajar"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "Tap the + button below to add your first Japanese study block.",
                                "Ketuk tombol + di bawah untuk menambah blok belajar pertamamu.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else if (uiState.deckBlocks.isNotEmpty()) {
            item(key = "deck_blocks_header") {
                Row(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .padding(start = 2.dp, end = 2.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("STUDY BLOCKS", "BLOK BELAJAR"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isReorderMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = tr("Drag to reorder", "Geser untuk urutkan"),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.ctaBackground)
                                    .clickable(onClick = onToggleReorderMode)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tr("Done", "Selesai"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ctaContent,
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = tr("Hold to edit", "Tahan untuk edit"),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            )
                            if (uiState.deckBlocks.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(colors.subtleFill)
                                        .clickable(onClick = onToggleReorderMode),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = vectorResource(Res.drawable.ic_reorder),
                                        contentDescription = tr("Reorder blocks", "Urutkan blok"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "deck_blocks") {
                DeckCard(
                    blocks = uiState.deckBlocks,
                    onBlockClick = onBlockClick,
                    onBlockLongClick = onBlockLongClick,
                    isReorderMode = isReorderMode,
                    onReorderBlocks = onReorderBlocks,
                    onDragStateChange = onDragStateChange,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    OboeruTheme {
        HomeScreenContent(
            uiState = HomeUiState(
                isLoading = false,
                isAuthenticated = true,
                displayName = "Oboeru",
                dailySummary = DailySummary(completedGoals = 1, totalGoals = 2, streakDays = 4),
                deckBlocks = listOf(
                    UserDeckBlock(
                        id = "1",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.CHART,
                        dailyTarget = 0,
                        sortOrder = 0,
                    ),
                    UserDeckBlock(
                        id = "2",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.FLASHCARD,
                        dailyTarget = 15,
                        sortOrder = 1,
                        completedToday = 15,
                    ),
                    UserDeckBlock(
                        id = "3",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.QUIZ,
                        dailyTarget = 10,
                        sortOrder = 2,
                        completedToday = 4,
                    ),
                    UserDeckBlock(
                        id = "4",
                        topic = DeckTopic.ALL_REVIEW,
                        activityType = DeckActivityType.REVIEW,
                        dailyTarget = 0,
                        sortOrder = 3,
                        dueCount = 12,
                    ),
                ),
            ),
        )
    }
}

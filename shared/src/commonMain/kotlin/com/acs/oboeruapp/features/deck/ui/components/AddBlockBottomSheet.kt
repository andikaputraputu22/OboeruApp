package com.acs.oboeruapp.features.deck.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.OboeruSegmentedSwitcher
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismissWithAction
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizedDescription
import com.acs.oboeruapp.core.i18n.localizedDisplayTitle
import com.acs.oboeruapp.core.i18n.localizedLabel
import com.acs.oboeruapp.core.i18n.localizedTitle
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ActiveBlockKey
import com.acs.oboeruapp.features.deck.domain.model.AddBlockScope
import com.acs.oboeruapp.features.deck.domain.model.BlockOptionSpec
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckCatalog
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.StarterPack
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_back
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_timer
import org.jetbrains.compose.resources.vectorResource

private enum class AddBlockTab(val label: String) {
    TOPICS("Topics"),
    PACKS("Quick Packs"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBlockBottomSheet(
    activeBlockKeys: Set<ActiveBlockKey>,
    scope: AddBlockScope = AddBlockScope.ALL,
    onDismiss: () -> Unit,
    onAddBlock: (topic: DeckTopic, activityType: DeckActivityType, dailyTarget: Int) -> Unit,
    onAddStarterPack: (StarterPack) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissWithAction = rememberAnimatedSheetDismissWithAction(sheetState, onDismiss)

    var selectedTab by remember(scope) { mutableStateOf(AddBlockTab.TOPICS) }
    var selectedTopic by remember(scope) { mutableStateOf<DeckTopic?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            // Top Header (adapts cleanly between Step 1 & Step 2)
            SheetHeader(
                scope = scope,
                selectedTopic = selectedTopic,
                onBackClick = { selectedTopic = null },
                onCloseClick = { dismissWithAction(null) },
            )

            Spacer(Modifier.height(18.dp))

            AnimatedContent(
                targetState = selectedTopic,
                transitionSpec = {
                    val forward = targetState != null
                    if (forward) {
                        (slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(150)))
                    } else {
                        (slideInHorizontally(tween(220)) { -it / 4 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(150)))
                    }
                },
            ) { topic ->
                if (topic == null) {
                    StepChooseTopicOrPack(
                        scope = scope,
                        selectedTab = selectedTab,
                        activeBlockKeys = activeBlockKeys,
                        onSelectTab = { selectedTab = it },
                        onTopicSelected = { selectedTopic = it },
                        onQuickAddReview = {
                            dismissWithAction {
                                onAddBlock(DeckTopic.ALL_REVIEW, DeckActivityType.REVIEW, 0)
                            }
                        },
                        onAddStarterPack = { pack ->
                            dismissWithAction {
                                onAddStarterPack(pack)
                            }
                        },
                    )
                } else {
                    StepConfigureBlock(
                        topic = topic,
                        activeBlockKeys = activeBlockKeys,
                        onAddBlock = { activity, target ->
                            dismissWithAction {
                                onAddBlock(topic, activity, target)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(
    scope: AddBlockScope,
    selectedTopic: DeckTopic?,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit,
) {
    val language = LocalAppLanguage.current
    val defaultTitle = if (scope.isScoped) {
        tr("Pin to Home", "Sematkan ke Beranda")
    } else {
        tr("Add Study Block", "Tambah Blok Belajar")
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (selectedTopic != null) {
            SheetIconCircleButton(
                icon = Res.drawable.ic_back,
                contentDescription = tr("Back", "Kembali"),
                onClick = onBackClick,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }

        Text(
            text = selectedTopic?.localizedTitle(language) ?: defaultTitle,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 48.dp),
        )

        SheetIconCircleButton(
            icon = Res.drawable.ic_close,
            contentDescription = tr("Close", "Tutup"),
            onClick = onCloseClick,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
internal fun SheetIconCircleButton(
    icon: org.jetbrains.compose.resources.DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = OboeruTheme.colors.cardBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vectorResource(icon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun StepChooseTopicOrPack(
    scope: AddBlockScope,
    selectedTab: AddBlockTab,
    activeBlockKeys: Set<ActiveBlockKey>,
    onSelectTab: (AddBlockTab) -> Unit,
    onTopicSelected: (DeckTopic) -> Unit,
    onQuickAddReview: () -> Unit,
    onAddStarterPack: (StarterPack) -> Unit,
) {
    val language = LocalAppLanguage.current
    Column(modifier = Modifier.fillMaxWidth()) {
        // Segmented Pill Switcher ("Topics" | "Quick Packs")
        val tabOptions = listOf(
            AddBlockTab.TOPICS to tr("Topics", "Topik"),
            AddBlockTab.PACKS to tr("Quick Packs", "Paket Cepat"),
        )
        OboeruSegmentedSwitcher(
            options = tabOptions,
            selectedOption = selectedTab,
            onOptionSelected = onSelectTab,
        )

        Spacer(Modifier.height(20.dp))

        when (selectedTab) {
            AddBlockTab.TOPICS -> {
                val colors = OboeruTheme.colors
                val scopedTopics = remember(scope) { DeckCatalog.topicsForScope(scope) }
                val kanaTopics = remember(scopedTopics) { scopedTopics.filter { it.isKana } }
                val n5Topics = remember(scopedTopics) { scopedTopics.filter { it.isJlptN5 } }
                val showSrs = DeckTopic.ALL_REVIEW in scopedTopics
                val showComingSoon = scope == AddBlockScope.ALL

                if (kanaTopics.isNotEmpty()) {
                    SectionLabel("KANA")
                    Spacer(Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        kanaTopics.forEach { topic ->
                            val activities = DeckCatalog.activitiesForTopic(topic)
                            TopicEntryRow(
                                glyph = topicGlyph(topic),
                                title = topic.localizedTitle(language),
                                accentColor = topicAccentColor(topic),
                                addedCount = activities.count {
                                    ActiveBlockKey(topic, it) in activeBlockKeys
                                },
                                totalCount = activities.size,
                                onClick = { onTopicSelected(topic) },
                            )
                        }
                    }
                }

                if (showSrs) {
                    if (kanaTopics.isNotEmpty()) Spacer(Modifier.height(20.dp))
                    SectionLabel(tr("SPACED REPETITION", "PENGULANGAN BERJARAK (SRS)"))
                    Spacer(Modifier.height(8.dp))

                    val isReviewAdded =
                        ActiveBlockKey(DeckTopic.ALL_REVIEW, DeckActivityType.REVIEW) in activeBlockKeys
                    QuickReviewRow(
                        isAdded = isReviewAdded,
                        onClick = { if (!isReviewAdded) onQuickAddReview() },
                    )
                }

                if (n5Topics.isNotEmpty()) {
                    if (kanaTopics.isNotEmpty() || showSrs) Spacer(Modifier.height(20.dp))
                    SectionLabel("JLPT N5")
                    Spacer(Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        n5Topics.forEach { topic ->
                            val activities = DeckCatalog.activitiesForTopic(topic)
                            TopicEntryRow(
                                glyph = topicGlyph(topic),
                                title = topic.localizedTitle(language),
                                accentColor = topicAccentColor(topic),
                                addedCount = activities.count {
                                    ActiveBlockKey(topic, it) in activeBlockKeys
                                },
                                totalCount = activities.size,
                                onClick = { onTopicSelected(topic) },
                            )
                        }
                    }
                }

                if (showComingSoon) {
                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "JLPT N4 – N1",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = tr(
                                        "More levels arriving in future updates",
                                        "Level lainnya hadir di pembaruan mendatang",
                                    ),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.subtleFill)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = tr("Coming soon", "Segera hadir"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            AddBlockTab.PACKS -> {
                val availablePacks = remember(scope) { DeckCatalog.starterPacksForScope(scope) }
                val defaultPack = availablePacks.firstOrNull()
                if (defaultPack != null) {
                    var selectedPack by remember(scope) { mutableStateOf(defaultPack) }
                    var expandedPackId by remember(scope) { mutableStateOf<String?>(null) }
                    var hasUserPickedPack by remember(scope) { mutableStateOf(false) }

                    LaunchedEffect(scope, activeBlockKeys) {
                        if (!hasUserPickedPack) {
                            val firstUnadded = availablePacks.firstOrNull { pack ->
                                pack.blocks.any { spec ->
                                    ActiveBlockKey(spec.topic, spec.activityType) !in activeBlockKeys
                                }
                            } ?: defaultPack
                            selectedPack = firstUnadded
                        }
                    }

                    val remainingBlocksCount = selectedPack.blocks.count { spec ->
                        ActiveBlockKey(spec.topic, spec.activityType) !in activeBlockKeys
                    }
                    val isSelectedPackFullyAdded = remainingBlocksCount == 0

                    SectionLabel(tr("CHOOSE A PACK", "PILIH PAKET"))
                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        availablePacks.forEach { pack ->
                            val allPackBlocksAdded = pack.blocks.all { spec ->
                                ActiveBlockKey(spec.topic, spec.activityType) in activeBlockKeys
                            }
                            val isSelected = pack.id == selectedPack.id
                            val isExpanded = pack.id == expandedPackId
                            val accent = getPackAccentColor(pack.id)

                            StarterPackRow(
                                pack = pack,
                                accentColor = accent,
                                isSelected = isSelected,
                                isExpanded = isExpanded,
                                isFullyAdded = allPackBlocksAdded,
                                activeBlockKeys = activeBlockKeys,
                                onClick = {
                                    hasUserPickedPack = true
                                    if (isSelected) {
                                        expandedPackId = if (isExpanded) null else pack.id
                                    } else {
                                        selectedPack = pack
                                        expandedPackId = pack.id
                                    }
                                },
                                onToggleExpand = {
                                    hasUserPickedPack = true
                                    if (isExpanded) {
                                        expandedPackId = null
                                    } else {
                                        selectedPack = pack
                                        expandedPackId = pack.id
                                    }
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    val packCtaColors = OboeruTheme.colors
                    val ctaLabel = when {
                        isSelectedPackFullyAdded -> tr("Already on Home", "Sudah ada di Beranda")
                        remainingBlocksCount < selectedPack.blocks.size -> tr(
                            "Add $remainingBlocksCount Remaining to Home",
                            "Tambah $remainingBlocksCount Blok Tersisa",
                        )
                        else -> tr("Add to Home", "Tambahkan ke Beranda")
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelectedPackFullyAdded) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    packCtaColors.ctaBackground
                                }
                            )
                            .clickable(enabled = !isSelectedPackFullyAdded) {
                                onAddStarterPack(selectedPack)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ctaLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelectedPackFullyAdded) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                packCtaColors.ctaContent
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepConfigureBlock(
    topic: DeckTopic,
    activeBlockKeys: Set<ActiveBlockKey>,
    onAddBlock: (activityType: DeckActivityType, dailyTarget: Int) -> Unit,
) {
    val availableActivities = remember(topic) { DeckCatalog.activitiesForTopic(topic) }
    var selectedActivity by remember(topic) { mutableStateOf(availableActivities.first()) }
    var hasUserPickedActivity by remember(topic) { mutableStateOf(false) }

    LaunchedEffect(topic, activeBlockKeys) {
        if (!hasUserPickedActivity) {
            selectedActivity = availableActivities.firstOrNull {
                ActiveBlockKey(topic, it) !in activeBlockKeys
            } ?: availableActivities.first()
        }
    }

    var selectedTarget by remember(selectedActivity) {
        mutableIntStateOf(selectedActivity.defaultDailyTarget.coerceAtLeast(5))
    }

    val isAlreadyAdded = ActiveBlockKey(topic, selectedActivity) in activeBlockKeys
    val showsTargetPicker = selectedActivity == DeckActivityType.FLASHCARD ||
        selectedActivity == DeckActivityType.QUIZ

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(tr("ACTIVITY MODE", "MODE LATIHAN"))
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            availableActivities.forEach { activity ->
                val isSelected = activity == selectedActivity
                val alreadyPinned = ActiveBlockKey(topic, activity) in activeBlockKeys
                val accent = getBlockAccentColor(topic, activity)

                ActivityModeOptionRow(
                    activity = activity,
                    accentColor = accent,
                    isSelected = isSelected,
                    isAlreadyPinned = alreadyPinned,
                    onClick = {
                        hasUserPickedActivity = true
                        selectedActivity = activity
                    },
                )
            }
        }

        if (showsTargetPicker) {
            Spacer(Modifier.height(22.dp))
            SectionLabel(tr("DAILY GOAL (ITEMS PER DAY)", "TARGET HARIAN (ITEM PER HARI)"))
            Spacer(Modifier.height(10.dp))

            DailyGoalPresetRow(
                selectedTarget = selectedTarget,
                accentColor = getBlockAccentColor(topic, selectedActivity),
                onSelectTarget = { selectedTarget = it },
            )
        }

        Spacer(Modifier.height(24.dp))

        val configColors = OboeruTheme.colors
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(CircleShape)
                .background(
                    if (isAlreadyAdded) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        configColors.ctaBackground
                    }
                )
                .clickable(enabled = !isAlreadyAdded) {
                    val target = if (showsTargetPicker) selectedTarget else 0
                    onAddBlock(selectedActivity, target)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isAlreadyAdded) {
                    tr("Already on Home", "Sudah ada di Beranda")
                } else {
                    tr("Add to Home", "Tambahkan ke Beranda")
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isAlreadyAdded) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    configColors.ctaContent
                },
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun TopicEntryRow(
    glyph: String,
    title: String,
    accentColor: Color,
    addedCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, OboeruTheme.colors.cardBorderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = glyph,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = tr("$addedCount of $totalCount blocks added", "$addedCount dari $totalCount blok ditambahkan"),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Icon(
            imageVector = vectorResource(Res.drawable.ic_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun QuickReviewRow(
    isAdded: Boolean,
    onClick: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val accent = colors.orange
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, colors.cardBorderSubtle, shape)
            .clickable(enabled = !isAdded, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_timer),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("Today's Review", "Ulasan Hari Ini"),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = tr(
                    "All scheduled SRS items due today",
                    "Semua item SRS yang terjadwal hari ini",
                ),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (isAdded) {
                        colors.emerald.copy(alpha = 0.15f)
                    } else {
                        accent.copy(alpha = 0.16f)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = if (isAdded) tr("Added", "Ditambahkan") else tr("+ Add", "+ Tambah"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isAdded) colors.emerald else accent,
            )
        }
    }
}

private fun topicGlyph(topic: DeckTopic): String = when (topic) {
    DeckTopic.HIRAGANA -> "あ"
    DeckTopic.KATAKANA -> "ア"
    DeckTopic.N5_VOCAB -> "語"
    DeckTopic.N5_KANJI -> "漢"
    DeckTopic.N5_GRAMMAR -> "文"
    DeckTopic.N5_READING -> "読"
    DeckTopic.ALL_REVIEW -> "復"
}

@Composable
private fun topicAccentColor(topic: DeckTopic): Color {
    val colors = OboeruTheme.colors
    return when (topic) {
        DeckTopic.HIRAGANA -> colors.sky
        DeckTopic.KATAKANA -> colors.violet
        DeckTopic.N5_VOCAB -> colors.sky
        DeckTopic.N5_KANJI -> colors.violet
        DeckTopic.N5_GRAMMAR -> colors.emerald
        DeckTopic.N5_READING -> colors.amber
        DeckTopic.ALL_REVIEW -> colors.orange
    }
}

@Composable
private fun getPackAccentColor(packId: String): Color {
    val colors = OboeruTheme.colors
    return when (packId) {
        "pack_hiragana" -> colors.sky
        "pack_katakana" -> colors.violet
        "pack_kana_review" -> colors.orange
        "pack_n5_starter" -> colors.emerald
        "pack_n5_units" -> colors.sky
        else -> MaterialTheme.colorScheme.primary
    }
}

@Composable
private fun StarterPackRow(
    pack: StarterPack,
    accentColor: Color,
    isSelected: Boolean,
    isExpanded: Boolean,
    isFullyAdded: Boolean,
    activeBlockKeys: Set<ActiveBlockKey>,
    onClick: () -> Unit,
    onToggleExpand: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val shape = RoundedCornerShape(18.dp)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 270f else 90f,
        animationSpec = tween(durationMillis = 220),
        label = "pack_chevron_${pack.id}",
    )
    val addedInPackCount = pack.blocks.count { spec ->
        ActiveBlockKey(spec.topic, spec.activityType) in activeBlockKeys
    }
    val headerSummary = when {
        isFullyAdded -> tr("${pack.blocks.size} blocks", "${pack.blocks.size} blok")
        addedInPackCount > 0 -> tr(
            "${pack.blocks.size} blocks · $addedInPackCount already added",
            "${pack.blocks.size} blok · $addedInPackCount sudah ada",
        )
        else -> tr("${pack.blocks.size} blocks", "${pack.blocks.size} blok")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isSelected) {
                    accentColor.copy(alpha = if (colors.isDark) 0.12f else 0.08f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) {
                    accentColor.copy(alpha = 0.50f)
                } else {
                    colors.cardBorderSubtle
                },
                shape = shape,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pack.localizedTitle(language),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = headerSummary,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isFullyAdded) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr("Added", "Ditambahkan"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.emerald,
                )
            }

            Spacer(Modifier.width(4.dp))

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleExpand),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_arrow_right),
                    contentDescription = if (isExpanded) {
                        tr("Collapse pack details", "Tutup detail paket")
                    } else {
                        tr("Expand pack details", "Lihat detail paket")
                    },
                    tint = if (isSelected) {
                        accentColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    },
                    modifier = Modifier
                        .size(15.dp)
                        .rotate(chevronRotation),
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(animationSpec = tween(durationMillis = 220)) +
                fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = shrinkVertically(animationSpec = tween(durationMillis = 200)) +
                fadeOut(animationSpec = tween(durationMillis = 140)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.divider),
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = pack.localizedDescription(language),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(10.dp))

                val listContainerShape = RoundedCornerShape(12.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(listContainerShape)
                        .background(
                            MaterialTheme.colorScheme.surface.copy(
                                alpha = if (colors.isDark) 0.55f else 0.80f,
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = colors.cardBorderSubtle,
                            shape = listContainerShape,
                        ),
                ) {
                    pack.blocks.forEachIndexed { index, spec ->
                        val isBlockAdded = ActiveBlockKey(spec.topic, spec.activityType) in activeBlockKeys
                        StarterPackIncludedBlockRow(
                            spec = spec,
                            isAlreadyAdded = isBlockAdded,
                        )
                        if (index < pack.blocks.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .height(1.dp)
                                    .background(colors.divider),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterPackIncludedBlockRow(
    spec: BlockOptionSpec,
    isAlreadyAdded: Boolean,
) {
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val metaLabel = when {
        spec.defaultTarget > 0 -> tr("${spec.defaultTarget}/day", "${spec.defaultTarget}/hari")
        spec.activityType == DeckActivityType.REVIEW -> "SRS"
        spec.activityType == DeckActivityType.UNITS -> tr("Units", "Unit")
        else -> tr("Chart", "Tabel")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = spec.localizedDisplayTitle(language),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (isAlreadyAdded) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Spacer(Modifier.width(10.dp))

        if (isAlreadyAdded) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.emerald,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = tr("Added", "Sudah ada"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.emerald,
                )
            }
        } else {
            Text(
                text = metaLabel,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActivityModeOptionRow(
    activity: DeckActivityType,
    accentColor: Color,
    isSelected: Boolean,
    isAlreadyPinned: Boolean,
    onClick: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val language = LocalAppLanguage.current
    val description = when (activity) {
        DeckActivityType.CHART -> tr("Interactive character reference table", "Tabel referensi karakter interaktif")
        DeckActivityType.UNITS -> tr("Browse themed units, lessons & progress", "Jelajahi unit tematik, pelajaran & progres")
        DeckActivityType.FLASHCARD -> tr("Flip cards with spaced repetition", "Kartu belajar dengan pengulangan berjarak")
        DeckActivityType.QUIZ -> tr("Multiple-choice recognition practice", "Latihan pilihan ganda")
        DeckActivityType.REVIEW -> tr("All scheduled SRS items due today", "Semua item SRS yang terjadwal hari ini")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isSelected) {
                    accentColor.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) {
                    accentColor.copy(alpha = 0.55f)
                } else {
                    colors.cardBorderSubtle
                },
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(getBlockIcon(activity)),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.localizedLabel(language),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isAlreadyPinned) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.emerald.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = tr("Added", "Ditambahkan"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.emerald,
                )
            }
        } else if (isSelected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = vectorResource(Res.drawable.ic_check),
                contentDescription = tr("Selected", "Dipilih"),
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
internal fun DailyGoalPresetRow(
    selectedTarget: Int,
    accentColor: Color,
    onSelectTarget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DeckCatalog.dailyTargetPresets.forEach { preset ->
            val isSelected = selectedTarget == preset
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSelected) {
                            accentColor.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (isSelected) {
                            accentColor.copy(alpha = 0.6f)
                        } else {
                            colors.cardBorderSubtle
                        },
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { onSelectTarget(preset) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$preset",
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

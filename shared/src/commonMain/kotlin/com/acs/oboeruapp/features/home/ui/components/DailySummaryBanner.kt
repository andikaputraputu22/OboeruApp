package com.acs.oboeruapp.features.home.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizeDayName
import com.acs.oboeruapp.core.i18n.localizeDayShortLabel
import com.acs.oboeruapp.core.i18n.localizedDisplayTitle
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.domain.model.DailySummary
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.domain.model.DeckTopic
import com.acs.oboeruapp.features.deck.domain.model.RecentActivityDay
import com.acs.oboeruapp.features.deck.domain.model.UserDeckBlock
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_chart
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_star
import org.jetbrains.compose.resources.vectorResource

private const val FooterRotationIntervalMillis = 4_000L

@Composable
fun DailySummaryBanner(
    summary: DailySummary,
    modifier: Modifier = Modifier,
    pendingGoalBlocks: List<UserDeckBlock> = emptyList(),
    onOpenStatistics: () -> Unit = {},
    onContinueClick: (UserDeckBlock) -> Unit = {},
) {
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val allDone = summary.allGoalsDone
    val accentColor by animateColorAsState(
        targetValue = if (allDone) colors.emerald else MaterialTheme.colorScheme.primary,
        label = "daily_summary_accent",
    )
    val shape = RoundedCornerShape(22.dp)
    var selectedDayIso by remember { mutableStateOf<String?>(null) }
    val selectedDay = selectedDayIso?.let { iso ->
        summary.recentDays.firstOrNull { it.isoDate == iso }
    }

    val subtitle = when {
        selectedDay != null -> {
            val dayLabel = if (selectedDay.isToday) {
                tr("Today", "Hari ini")
            } else {
                localizeDayName(selectedDay.dayName, language)
            }
            val countLabel = when (selectedDay.completedCount) {
                0 -> tr("No activity", "Belum ada aktivitas")
                1 -> tr("1 item", "1 item")
                else -> tr("${selectedDay.completedCount} items", "${selectedDay.completedCount} item")
            }
            "$dayLabel · $countLabel"
        }
        summary.targetItemsToday > 0 -> {
            tr(
                "${summary.completedItemsToday} / ${summary.targetItemsToday} items today",
                "${summary.completedItemsToday} / ${summary.targetItemsToday} item hari ini",
            )
        }
        summary.recentDays.isNotEmpty() -> {
            tr(
                "${summary.activeDaysLast7} of ${summary.recentDays.size} days active",
                "${summary.activeDaysLast7} dari ${summary.recentDays.size} hari aktif",
            )
        }
        else -> {
            val unit = if (summary.completedItemsToday == 1) "item" else "items"
            tr(
                "${summary.completedItemsToday} $unit today",
                "${summary.completedItemsToday} item hari ini",
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = colors.cardBorder, shape = shape)
            .clickable(onClick = onOpenStatistics)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        // Top Row: Progress Ring + Headline + Streak Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (summary.totalGoals > 0) {
                DailyProgressRing(
                    progress = summary.progressFraction,
                    allDone = allDone,
                    accentColor = accentColor,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(colors.orange.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_star),
                        contentDescription = null,
                        tint = colors.orange,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (allDone) {
                        tr("All daily goals done", "Semua target harian tercapai")
                    } else {
                        tr("Today's progress", "Progres hari ini")
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (allDone) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(2.dp))

                if (summary.totalGoals > 0) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${summary.completedGoals}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 25.sp,
                        )
                        Text(
                            text = " / ${summary.totalGoals}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 1.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (summary.totalGoals == 1) tr("goal", "target") else tr("goals", "target"),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 1.dp),
                        )
                    }
                } else {
                    Text(
                        text = tr("Keep your streak alive", "Jaga streak belajarmu"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(2.dp))

                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = if (selectedDay != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (selectedDay != null) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            StreakBadge(streakDays = summary.streakDays)
        }

        // Middle: Interactive 7-Day Activity Strip
        if (summary.recentDays.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            RecentActivityStrip(
                days = summary.recentDays,
                selectedDayIso = selectedDay?.isoDate,
                accentColor = accentColor,
                allDoneToday = allDone,
                onSelectDay = { iso ->
                    selectedDayIso = if (selectedDayIso == iso) null else iso
                },
            )
        }

        // Bottom: Hairline-separated Inline Action Row
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.divider),
        )
        Spacer(Modifier.height(10.dp))

        if (pendingGoalBlocks.isNotEmpty()) {
            RotatingContinueFooterRow(
                pendingGoalBlocks = pendingGoalBlocks,
                accentColor = accentColor,
                onContinueClick = onContinueClick,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_chart),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("View statistics", "Lihat statistik"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun RotatingContinueFooterRow(
    pendingGoalBlocks: List<UserDeckBlock>,
    accentColor: Color,
    onContinueClick: (UserDeckBlock) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blockIds = remember(pendingGoalBlocks) { pendingGoalBlocks.map { it.id } }
    var activeIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(blockIds) {
        if (activeIndex >= pendingGoalBlocks.size) {
            activeIndex = 0
        }
        if (pendingGoalBlocks.size > 1) {
            while (true) {
                delay(FooterRotationIntervalMillis)
                activeIndex = (activeIndex + 1) % pendingGoalBlocks.size
            }
        }
    }

    val safeIndex = activeIndex.coerceIn(0, pendingGoalBlocks.lastIndex)
    val activeBlock = pendingGoalBlocks[safeIndex]

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = activeBlock,
            contentKey = { it.id },
            transitionSpec = {
                (slideInVertically(animationSpec = tween(300)) { it / 2 } + fadeIn(tween(260)))
                    .togetherWith(slideOutVertically(animationSpec = tween(240)) { -it / 2 } + fadeOut(tween(200)))
            },
            label = "daily_summary_footer_task",
            modifier = Modifier.weight(1f),
        ) { block ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Spacer(Modifier.width(8.dp))
                val language = LocalAppLanguage.current
                Text(
                    text = tr(
                        "Continue · ${block.localizedDisplayTitle(language)}",
                        "Lanjut · ${block.localizedDisplayTitle(language)}",
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }

        if (pendingGoalBlocks.size > 1) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${safeIndex + 1}/${pendingGoalBlocks.size}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                maxLines = 1,
            )
        }

        Spacer(Modifier.width(10.dp))

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.14f))
                .clickable { onContinueClick(activeBlock) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (activeBlock.completedToday > 0) {
                    tr("Resume", "Lanjut")
                } else {
                    tr("Start", "Mulai")
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = vectorResource(Res.drawable.ic_arrow_right),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun DailyProgressRing(
    progress: Float,
    allDone: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val trackColor = OboeruTheme.colors.progressTrack
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "daily_progress_ring",
    )
    val percent = if (allDone) {
        100
    } else {
        (animatedProgress * 100f).roundToInt().coerceIn(0, 99)
    }

    Box(
        modifier = modifier.size(52.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 5.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke,
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )
            }
        }

        if (allDone) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_check),
                contentDescription = tr("All daily goals completed", "Semua target harian selesai"),
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Text(
                text = "$percent%",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StreakBadge(
    streakDays: Int,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val hasStreak = streakDays > 0
    val bgColor = if (hasStreak) colors.orange.copy(alpha = 0.12f) else colors.subtleFill
    val contentColor = if (hasStreak) colors.orange else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = vectorResource(Res.drawable.ic_star),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = tr("${streakDays.coerceAtLeast(0)}d", "${streakDays.coerceAtLeast(0)} hr"),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecentActivityStrip(
    days: List<RecentActivityDay>,
    selectedDayIso: String?,
    accentColor: Color,
    allDoneToday: Boolean,
    onSelectDay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        days.forEach { day ->
            val isSelected = day.isoDate == selectedDayIso
            val activeFill = when {
                day.isToday && allDoneToday -> colors.emerald
                day.isToday -> accentColor
                else -> accentColor.copy(alpha = 0.72f)
            }
            val dotColor = if (day.isActive) activeFill else colors.subtleFill
            val dotBorderModifier = when {
                isSelected -> Modifier.border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    shape = CircleShape,
                )
                day.isToday && !day.isActive -> Modifier.border(
                    width = 1.5.dp,
                    color = accentColor.copy(alpha = 0.65f),
                    shape = CircleShape,
                )
                else -> Modifier
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectDay(day.isoDate) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val language = LocalAppLanguage.current
                Text(
                    text = localizeDayShortLabel(day.shortLabel, language),
                    fontSize = 11.sp,
                    fontWeight = if (day.isToday || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (day.isToday || isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    },
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .then(dotBorderModifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (day.isActive) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_check),
                            contentDescription = "${localizeDayName(day.dayName, language)}: ${day.completedCount}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun DailySummaryBannerPreview() {
    val sampleDays = listOf(
        RecentActivityDay("2026-12-12", "S", "Sat", 12, false),
        RecentActivityDay("2026-12-13", "S", "Sun", 0, false),
        RecentActivityDay("2026-12-14", "M", "Mon", 18, false),
        RecentActivityDay("2026-12-15", "T", "Tue", 10, false),
        RecentActivityDay("2026-12-16", "W", "Wed", 24, false),
        RecentActivityDay("2026-12-17", "T", "Thu", 15, false),
        RecentActivityDay("2026-12-18", "F", "Fri", 8, true),
    )
    OboeruTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DailySummaryBanner(
                summary = DailySummary(
                    completedGoals = 0,
                    totalGoals = 2,
                    completedItemsToday = 8,
                    cappedItemsToday = 8,
                    targetItemsToday = 25,
                    streakDays = 5,
                    recentDays = sampleDays,
                ),
                pendingGoalBlocks = listOf(
                    UserDeckBlock(
                        id = "1",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.FLASHCARD,
                        dailyTarget = 15,
                        sortOrder = 0,
                        completedToday = 8,
                    ),
                    UserDeckBlock(
                        id = "2",
                        topic = DeckTopic.HIRAGANA,
                        activityType = DeckActivityType.QUIZ,
                        dailyTarget = 10,
                        sortOrder = 1,
                        completedToday = 0,
                    ),
                ),
            )
            DailySummaryBanner(
                summary = DailySummary(
                    completedGoals = 2,
                    totalGoals = 2,
                    completedItemsToday = 28,
                    cappedItemsToday = 25,
                    targetItemsToday = 25,
                    streakDays = 12,
                    recentDays = sampleDays,
                ),
            )
            DailySummaryBanner(
                summary = DailySummary(
                    completedGoals = 0,
                    totalGoals = 2,
                    completedItemsToday = 0,
                    cappedItemsToday = 0,
                    targetItemsToday = 25,
                    streakDays = 0,
                    recentDays = sampleDays.map { it.copy(completedCount = 0) },
                ),
            )
        }
    }
}

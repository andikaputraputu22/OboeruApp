package com.acs.oboeruapp.features.myjapanese.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizeDayShortLabel
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.myjapanese.HeatmapCell
import com.acs.oboeruapp.features.myjapanese.ReviewForecastStats
import com.acs.oboeruapp.features.myjapanese.StudyMilestones
import com.acs.oboeruapp.features.myjapanese.StudyStatistics
import com.acs.oboeruapp.features.myjapanese.StudyStatisticsCalculator
import com.acs.oboeruapp.features.myjapanese.WeeklyRhythmStats

@Composable
fun StatisticsTabContent(
    statistics: StudyStatistics,
    modifier: Modifier = Modifier,
) {
    val activeDayText = if (statistics.activeDaysLast7 == 1) {
        tr(
            "Activity recorded on 1 of the past 7 days.",
            "Aktivitas tercatat pada 1 dari 7 hari terakhir.",
        )
    } else {
        tr(
            "Activity recorded on ${statistics.activeDaysLast7} of the past 7 days.",
            "Aktivitas tercatat pada ${statistics.activeDaysLast7} dari 7 hari terakhir.",
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = activeDayText,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ActivityHeatmapCard(weeks = statistics.heatmapWeeks)

        WeeklyRhythmSection(rhythm = statistics.weeklyRhythm)

        if (statistics.reviewForecast.days.isNotEmpty()) {
            ReviewForecastSection(forecast = statistics.reviewForecast)
        }

        MilestonesSection(milestones = statistics.milestones)
    }
}

@Composable
private fun ActivityHeatmapCard(
    weeks: List<List<HeatmapCell>>,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val cardShape = RoundedCornerShape(22.dp)
    val dayLabels = if (language == AppLanguage.INDONESIAN) {
        listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    } else {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }
    val skyBlue = colors.sky
    val emptyCellColor = colors.subtleFill
    val selectedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)

    var selectedIsoDate by remember { mutableStateOf<String?>(null) }
    val selectedCell = remember(weeks, selectedIsoDate) {
        selectedIsoDate?.let { targetIso ->
            weeks.asSequence()
                .flatten()
                .firstOrNull { it.isoDate == targetIso && !it.isFuture }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(horizontal = 14.dp, vertical = 16.dp),
    ) {
        if (weeks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                dayLabels.forEachIndexed { dayIdx, label ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.width(28.dp),
                        )

                        weeks.forEach { week ->
                            val cell = week.getOrNull(dayIdx)
                            val isInteractive = cell != null && !cell.isFuture
                            val isSelected = isInteractive && cell?.isoDate == selectedIsoDate
                            val cellColor = when {
                                cell == null || cell.isFuture -> Color.Transparent
                                cell.intensityLevel == 0 -> emptyCellColor
                                cell.intensityLevel == 1 -> skyBlue.copy(alpha = 0.35f)
                                cell.intensityLevel == 2 -> skyBlue.copy(alpha = 0.65f)
                                else -> skyBlue
                            }

                            val cellShape = RoundedCornerShape(4.dp)
                            val interactionSource = remember(cell?.isoDate) { MutableInteractionSource() }
                            val cellModifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(cellShape)
                                .background(cellColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(1.5.dp, selectedBorderColor, cellShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    enabled = isInteractive,
                                    onClick = {
                                        if (cell != null) {
                                            selectedIsoDate = if (selectedIsoDate == cell.isoDate) {
                                                null
                                            } else {
                                                cell.isoDate
                                            }
                                        }
                                    },
                                )

                            Box(modifier = cellModifier)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedCell != null) {
                    val activityText = if (selectedCell.count == 0) {
                        tr("No activity", "Belum ada aktivitas")
                    } else {
                        formatReviews(selectedCell.count, language)
                    }
                    val formattedCellDate = StudyStatisticsCalculator
                        .formatIsoShortHeaderDate(selectedCell.isoDate, language)
                        .ifBlank { selectedCell.formattedDate }
                    Text(
                        text = "$formattedCellDate · $activityText",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Text(
                        text = tr("Tap a day for details", "Ketuk hari untuk detail"),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tr("Less", "Sedikit"),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    )
                    Spacer(Modifier.width(6.dp))
                    listOf(
                        emptyCellColor,
                        skyBlue.copy(alpha = 0.35f),
                        skyBlue.copy(alpha = 0.65f),
                        skyBlue,
                    ).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(color),
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = tr("More", "Banyak"),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyRhythmSection(
    rhythm: WeeklyRhythmStats,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val cardShape = RoundedCornerShape(22.dp)
    val workdayColor = MaterialTheme.colorScheme.primary
    val weekendColor = colors.emerald
    val peakBarColor = colors.sky
    val barBase = MaterialTheme.colorScheme.onSurface
    val weekdayLetters = if (language == AppLanguage.INDONESIAN) {
        listOf("Sn", "Sl", "Rb", "Km", "Jm", "Sb", "Mg")
    } else {
        listOf("M", "T", "W", "T", "F", "S", "S")
    }
    val weekdayShortNames = if (language == AppLanguage.INDONESIAN) {
        listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    } else {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }

    var selectedDayIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("Weekly Rhythm", "Ritme Mingguan"),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            selectedDayIndex?.let { idx ->
                val count = rhythm.weekdayTotals.getOrElse(idx) { 0 }
                Spacer(Modifier.width(8.dp))
                SelectionDetailPill(
                    text = "${weekdayShortNames[idx]} · ${formatReviews(count, language)}",
                    accentColor = peakBarColor,
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        Text(
            text = tr("Practice pattern · Last 13 weeks", "Pola latihan · 13 minggu terakhir"),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, cardShape)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Left: Donut Ring + Workdays/Weekends Breakdown
            Row(
                modifier = Modifier.weight(1.05f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DonutSplitRing(
                    workdaysPercent = rhythm.workdaysPercent,
                    weekendsPercent = rhythm.weekendsPercent,
                    hasActivity = rhythm.hasActivity,
                    workdayColor = workdayColor,
                    weekendColor = weekendColor,
                    emptyTrackColor = colors.progressTrack,
                    modifier = Modifier.size(72.dp),
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RhythmLegendRow(
                        color = workdayColor,
                        label = tr("Workdays", "Hari kerja"),
                        value = "${rhythm.workdaysPercent}%",
                    )
                    RhythmLegendRow(
                        color = weekendColor,
                        label = tr("Weekends", "Akhir pekan"),
                        value = "${rhythm.weekendsPercent}%",
                    )
                }
            }

            // Right: 7-Day Vertical Pill Bars (Interactive)
            val maxTotal = (rhythm.weekdayTotals.maxOrNull() ?: 0).coerceAtLeast(1)
            val hasSelection = selectedDayIndex != null
            Row(
                modifier = Modifier.weight(0.95f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                rhythm.weekdayTotals.forEachIndexed { idx, value ->
                    val isPeak = rhythm.peakDayIndex == idx && value > 0
                    val isLowest = rhythm.lowestActiveDayIndex == idx && value > 0
                    val isSelected = selectedDayIndex == idx
                    val fraction = if (value == 0) 0f else (value.toFloat() / maxTotal.toFloat()).coerceIn(0.18f, 1f)
                    val barHeight = if (value == 0) 4.dp else (64.dp * fraction)
                    val barColor = when {
                        hasSelection && isSelected -> peakBarColor
                        hasSelection && value == 0 -> barBase.copy(alpha = 0.08f)
                        hasSelection -> barBase.copy(alpha = 0.18f)
                        value == 0 -> barBase.copy(alpha = 0.12f)
                        isPeak -> peakBarColor
                        else -> barBase.copy(alpha = 0.26f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember(idx) { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    selectedDayIndex = if (selectedDayIndex == idx) null else idx
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.height(18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isPeak || isLowest) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(colors.subtleFill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    DirectionArrowIcon(
                                        isUp = isPeak,
                                        color = if (isPeak) peakBarColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(8.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Box(
                            modifier = Modifier
                                .height(64.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(barHeight)
                                    .clip(CircleShape)
                                    .background(barColor),
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        val highlightLabel = isSelected || (!hasSelection && isPeak)
                        Text(
                            text = weekdayLetters[idx],
                            fontSize = 11.sp,
                            fontWeight = if (highlightLabel) FontWeight.Bold else FontWeight.Medium,
                            color = if (highlightLabel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewForecastSection(
    forecast: ReviewForecastStats,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val cardShape = RoundedCornerShape(22.dp)
    val skyBlue = colors.sky
    val upcomingBarColor = MaterialTheme.colorScheme.primary.copy(alpha = if (colors.isDark) 0.72f else 0.55f)
    val barBase = MaterialTheme.colorScheme.onSurface

    var selectedIsoDate by remember { mutableStateOf<String?>(null) }
    val selectedDay = remember(forecast.days, selectedIsoDate) {
        selectedIsoDate?.let { iso -> forecast.days.firstOrNull { it.isoDate == iso } }
    }

    val subtitle = if (forecast.hasUpcoming) {
        tr(
            "${formatReviews(forecast.totalUpcoming7Days, language)} due over the next 7 days",
            "${formatReviews(forecast.totalUpcoming7Days, language)} jatuh tempo dalam 7 hari ke depan",
        )
    } else {
        tr("No reviews scheduled yet", "Belum ada jadwal ulasan")
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("Review Forecast", "Perkiraan Ulasan"),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            selectedDay?.let { day ->
                Spacer(Modifier.width(8.dp))
                val dayTitle = if (day.isToday) {
                    tr("Today", "Hari ini")
                } else {
                    StudyStatisticsCalculator
                        .formatIsoShortHeaderDate(day.isoDate, language)
                        .ifBlank { day.formattedDate }
                }
                SelectionDetailPill(
                    text = tr("$dayTitle · ${day.count} due", "$dayTitle · ${day.count} jatuh tempo"),
                    accentColor = skyBlue,
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, cardShape)
                .padding(horizontal = 14.dp, vertical = 18.dp),
        ) {
            val maxCount = (forecast.days.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
            val hasSelection = selectedDay != null

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                forecast.days.forEach { day ->
                    val isSelected = selectedIsoDate == day.isoDate
                    val fraction = if (day.count == 0) 0f else (day.count.toFloat() / maxCount.toFloat()).coerceIn(0.18f, 1f)
                    val barHeight = if (day.count == 0) 4.dp else (68.dp * fraction)
                    val barColor = when {
                        hasSelection && isSelected -> skyBlue
                        hasSelection && day.count == 0 -> barBase.copy(alpha = 0.08f)
                        hasSelection -> barBase.copy(alpha = 0.18f)
                        day.count == 0 -> barBase.copy(alpha = 0.12f)
                        day.isToday -> skyBlue
                        else -> upcomingBarColor
                    }

                    val highlightText = isSelected || (!hasSelection && day.isToday)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember(day.isoDate) { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    selectedIsoDate = if (selectedIsoDate == day.isoDate) null else day.isoDate
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = day.count.toString(),
                            fontSize = 11.sp,
                            fontWeight = if (day.count > 0 || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isSelected -> skyBlue
                                day.count == 0 -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                day.isToday && !hasSelection -> skyBlue
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            },
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .height(68.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(barHeight)
                                    .clip(CircleShape)
                                    .background(barColor),
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = if (day.isToday) {
                                tr("Today", "Hr ini")
                            } else {
                                localizeDayShortLabel(day.shortLabel, language)
                            },
                            fontSize = 11.sp,
                            fontWeight = if (highlightText) FontWeight.Bold else FontWeight.Medium,
                            color = if (highlightText) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (!forecast.hasUpcoming) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr(
                        "Complete Flashcards or Quiz to build your review schedule.",
                        "Selesaikan Kartu Belajar atau Kuis untuk membangun jadwal ulasanmu.",
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SelectionDetailPill(
    text: String,
    accentColor: Color,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun DirectionArrowIcon(
    isUp: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.4.dp.toPx()
        val cx = size.width / 2f
        val topY = size.height * 0.12f
        val bottomY = size.height * 0.88f
        val wingDx = size.width * 0.34f
        val wingDy = size.height * 0.34f

        // Vertical shaft
        drawLine(
            color = color,
            start = Offset(cx, topY),
            end = Offset(cx, bottomY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )

        if (isUp) {
            drawLine(
                color = color,
                start = Offset(cx - wingDx, topY + wingDy),
                end = Offset(cx, topY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = color,
                start = Offset(cx + wingDx, topY + wingDy),
                end = Offset(cx, topY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        } else {
            drawLine(
                color = color,
                start = Offset(cx - wingDx, bottomY - wingDy),
                end = Offset(cx, bottomY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = color,
                start = Offset(cx + wingDx, bottomY - wingDy),
                end = Offset(cx, bottomY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun DonutSplitRing(
    workdaysPercent: Int,
    weekendsPercent: Int,
    hasActivity: Boolean,
    workdayColor: Color,
    weekendColor: Color,
    emptyTrackColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 10.dp.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        if (!hasActivity) {
            drawArc(
                color = emptyTrackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            return@Canvas
        }

        val workdaySweep = (workdaysPercent / 100f) * 360f
        val weekendSweep = (weekendsPercent / 100f) * 360f

        if (workdaySweep > 0f) {
            drawArc(
                color = workdayColor,
                startAngle = -90f,
                sweepAngle = workdaySweep,
                useCenter = false,
                style = stroke,
            )
        }
        if (weekendSweep > 0f) {
            drawArc(
                color = weekendColor,
                startAngle = -90f + workdaySweep,
                sweepAngle = weekendSweep,
                useCenter = false,
                style = stroke,
            )
        }
    }
}

@Composable
private fun RhythmLegendRow(
    color: Color,
    label: String,
    value: String,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 13.dp),
        )
    }
}

@Composable
private fun MilestonesSection(
    milestones: StudyMilestones,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val cardShape = RoundedCornerShape(22.dp)
    val rows = listOf(
        tr("Current Streak", "Streak Saat Ini") to formatDays(milestones.currentStreakDays, language),
        tr("Longest Streak", "Streak Terpanjang") to formatDays(milestones.longestStreakDays, language),
        tr("Active Days", "Hari Aktif") to formatDays(milestones.totalActiveDays, language),
        tr("Total Reviews", "Total Ulasan") to formatNumber(milestones.totalItemsPracticed),
        tr("Best Day", "Hari Terbaik") to formatReviews(milestones.peakInOneDay, language),
        tr("Overall Accuracy", "Akurasi Keseluruhan") to (milestones.overallAccuracyPercent?.let { "$it%" } ?: "—"),
        tr("Mastered", "Dikuasai") to formatNumber(milestones.masteredItems),
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = tr("Milestones", "Pencapaian"),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, cardShape)
                .padding(horizontal = 18.dp, vertical = 4.dp),
        ) {
            rows.forEachIndexed { index, (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = value,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (index < rows.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.divider),
                    )
                }
            }
        }
    }
}

private fun formatDays(days: Int, language: AppLanguage): String = when (language) {
    AppLanguage.ENGLISH -> if (days == 1) "1 day" else "${formatNumber(days)} days"
    AppLanguage.INDONESIAN -> "${formatNumber(days)} hari"
}

private fun formatReviews(count: Int, language: AppLanguage): String = when (language) {
    AppLanguage.ENGLISH -> if (count == 1) "1 review" else "${formatNumber(count)} reviews"
    AppLanguage.INDONESIAN -> "${formatNumber(count)} ulasan"
}

private fun formatNumber(value: Int): String {
    val raw = value.coerceAtLeast(0).toString()
    if (raw.length <= 3) return raw
    return raw.reversed().chunked(3).joinToString(",").reversed()
}

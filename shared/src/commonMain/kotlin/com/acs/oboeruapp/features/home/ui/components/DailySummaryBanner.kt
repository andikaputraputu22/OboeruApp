package com.acs.oboeruapp.features.home.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.features.deck.domain.model.DailySummary
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_star
import org.jetbrains.compose.resources.vectorResource

@Composable
fun DailySummaryBanner(
    summary: DailySummary,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val allDone = summary.totalGoals > 0 && summary.completedGoals >= summary.totalGoals
    val accentColor = if (allDone) colors.emerald else MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = colors.cardBorder,
                shape = shape,
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (allDone) "All daily goals done" else "Today's progress",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (allDone) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(4.dp))

                if (summary.totalGoals > 0) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${summary.completedGoals}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 26.sp,
                        )
                        Text(
                            text = " / ${summary.totalGoals}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (summary.totalGoals == 1) "goal" else "goals",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                } else {
                    Text(
                        text = "Keep your streak alive",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (summary.streakDays > 0) {
                Spacer(Modifier.width(12.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.orange.copy(alpha = 0.12f))
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_star),
                        contentDescription = null,
                        tint = colors.orange,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${summary.streakDays}d streak",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.orange,
                    )
                }
            }
        }

        if (summary.totalGoals > 0) {
            Spacer(Modifier.height(14.dp))

            val segmentCount = summary.totalGoals.coerceAtMost(8)
            val filledSegments = if (summary.totalGoals <= segmentCount) {
                summary.completedGoals
            } else {
                ((summary.completedGoals.toFloat() / summary.totalGoals.toFloat()) * segmentCount).toInt()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(segmentCount) { index ->
                    val isFilled = index < filledSegments
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFilled) accentColor else colors.progressTrack
                            ),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun DailySummaryBannerPreview() {
    OboeruTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DailySummaryBanner(
                summary = DailySummary(completedGoals = 1, totalGoals = 3, streakDays = 5),
            )
            DailySummaryBanner(
                summary = DailySummary(completedGoals = 2, totalGoals = 2, streakDays = 12),
            )
        }
    }
}

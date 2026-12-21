package com.acs.oboeruapp.features.myjapanese.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.domain.model.DeckActivityType
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import com.acs.oboeruapp.features.kana.domain.model.KanaScript
import com.acs.oboeruapp.features.myjapanese.ui.CurriculumLevel
import com.acs.oboeruapp.features.myjapanese.ui.KanaTopicCatalogItem
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_chart
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_play
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun CurriculumLevelSelector(
    selectedLevel: CurriculumLevel,
    onSelectLevel: (CurriculumLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val levels = remember { CurriculumLevel.entries }
    val containerColor = if (colors.isDark) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        levels.forEach { level ->
            val isSelected = level == selectedLevel
            Box(
                modifier = Modifier
                    .weight(if (level == CurriculumLevel.KANA) 1.3f else 1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (isSelected) colors.switcherActivePill else Color.Transparent,
                    )
                    .clickable { onSelectLevel(level) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = level.shortLabel,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onSurface
                        level.isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun OverallKanaMasteryBanner(
    masteredCount: Int,
    learningCount: Int,
    totalCount: Int,
    progressFraction: Float,
    percent: Int,
    dueReviewCount: Int,
    onReviewClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val allMastered = totalCount > 0 && masteredCount >= totalCount
    val accentColor = if (allMastered) colors.emerald else MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        label = "overall_kana_mastery",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (allMastered) {
                        tr("Kana complete", "Kana tuntas")
                    } else {
                        tr("Kana mastery", "Penguasaan Kana")
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (allMastered) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$masteredCount",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 26.sp,
                    )
                    Text(
                        text = " / $totalCount",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("mastered", "dikuasai"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$percent%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (allMastered) colors.emerald else MaterialTheme.colorScheme.onSurface,
                )

                if (learningCount > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr("$learningCount learning", "$learningCount dipelajari"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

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
                        .background(accentColor),
                )
            }
        }

        if (dueReviewCount > 0) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.divider),
            )
            Spacer(Modifier.height(12.dp))

            val unit = if (dueReviewCount == 1) "item" else "items"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onReviewClick)
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.orange),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            "Today's review · $dueReviewCount $unit due",
                            "Ulasan hari ini · $dueReviewCount jatuh tempo",
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tr("Review", "Ulas"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.orange,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_arrow_right),
                        contentDescription = null,
                        tint = colors.orange,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun KanaTopicCatalogCard(
    item: KanaTopicCatalogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accentColor = if (item.script == KanaScript.HIRAGANA) colors.sky else colors.violet
    val cardShape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = item.progressFraction,
        label = "topic_mastery_${item.script.name}",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.emblem,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                val localizedSubtitle = when (item.script) {
                    KanaScript.HIRAGANA -> tr("Basic, Dakuten & Yoon", "Dasar, Dakuten & Yoon")
                    KanaScript.KATAKANA -> tr("Loanwords & foreign sounds", "Kata serapan & bunyi asing")
                }
                Text(
                    text = tr(
                        "${item.masteredCount} / ${item.totalCount} mastered · $localizedSubtitle",
                        "${item.masteredCount} / ${item.totalCount} dikuasai · $localizedSubtitle",
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = "${item.masteryPercent}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (item.masteryPercent == 100) colors.emerald else accentColor,
            )

            Spacer(Modifier.width(6.dp))

            Icon(
                imageVector = vectorResource(Res.drawable.ic_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
                modifier = Modifier.size(16.dp),
            )
        }

        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(colors.progressTrack),
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (item.masteryPercent == 100) colors.emerald else accentColor),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanaTopicActivitiesBottomSheet(
    item: KanaTopicCatalogItem,
    onDismiss: () -> Unit,
    onOpenChart: () -> Unit,
    onOpenFlashcard: (blockId: String?) -> Unit,
    onOpenQuiz: (blockId: String?) -> Unit,
) {
    val colors = OboeruTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val accentColor = if (item.script == KanaScript.HIRAGANA) colors.sky else colors.violet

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
            // Centered Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${item.title}  ${item.emblem}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                SheetIconCircleButton(
                    icon = Res.drawable.ic_close,
                    contentDescription = tr("Close", "Tutup"),
                    onClick = dismissAnimated,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Text(
                text = tr(
                    "${item.masteredCount} / ${item.totalCount} mastered · Choose how to study",
                    "${item.masteredCount} / ${item.totalCount} dikuasai · Pilih cara belajar",
                ),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 2.dp),
            )

            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TopicActivityRow(
                    title = tr("Character Table", "Tabel Karakter"),
                    description = tr(
                        "Interactive character reference & mastery",
                        "Referensi karakter interaktif & penguasaan",
                    ),
                    icon = Res.drawable.ic_chart,
                    accentColor = accentColor,
                    isPinnedOnHome = item.pinnedBlockIdsByActivity.containsKey(DeckActivityType.CHART),
                    onClick = {
                        onDismiss()
                        onOpenChart()
                    },
                )

                TopicActivityRow(
                    title = tr("Flashcards", "Kartu Belajar"),
                    description = tr(
                        "3D flip cards with spaced repetition",
                        "Kartu balik 3D dengan pengulangan berjarak",
                    ),
                    icon = Res.drawable.ic_book,
                    accentColor = accentColor,
                    isPinnedOnHome = item.pinnedBlockIdsByActivity.containsKey(DeckActivityType.FLASHCARD),
                    onClick = {
                        onDismiss()
                        onOpenFlashcard(item.pinnedBlockIdsByActivity[DeckActivityType.FLASHCARD])
                    },
                )

                TopicActivityRow(
                    title = tr("Quiz", "Kuis"),
                    description = tr(
                        "Multiple-choice recognition practice",
                        "Latihan pengenalan pilihan ganda",
                    ),
                    icon = Res.drawable.ic_play,
                    accentColor = accentColor,
                    isPinnedOnHome = item.pinnedBlockIdsByActivity.containsKey(DeckActivityType.QUIZ),
                    onClick = {
                        onDismiss()
                        onOpenQuiz(item.pinnedBlockIdsByActivity[DeckActivityType.QUIZ])
                    },
                )
            }
        }
    }
}

@Composable
private fun TopicActivityRow(
    title: String,
    description: String,
    icon: DrawableResource,
    accentColor: Color,
    isPinnedOnHome: Boolean,
    onClick: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
            .border(1.dp, colors.cardBorderSubtle, shape)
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
            Icon(
                imageVector = vectorResource(icon),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isPinnedOnHome) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.emerald.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = tr("Home", "Beranda"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.emerald,
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Icon(
            imageVector = vectorResource(Res.drawable.ic_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun JlptLevelComingSoonContent(
    level: CurriculumLevel,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.subtleFill)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = "JLPT ${level.shortLabel}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = tr("Coming Soon", "Segera Hadir"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

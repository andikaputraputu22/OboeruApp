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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.localizedLabel
import com.acs.oboeruapp.core.i18n.localizedShortLabel
import com.acs.oboeruapp.core.i18n.localizedSubtitle
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.jlpt.domain.model.JlptLevel
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleSummary
import com.acs.oboeruapp.features.jlpt.domain.model.JlptModuleType
import com.acs.oboeruapp.features.jlpt.matome.domain.model.MatomeResultRecord
import com.acs.oboeruapp.features.jlpt.mocktest.domain.model.N5MockTestSpec
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_grammar
import oboeruapp.shared.generated.resources.ic_kanji
import oboeruapp.shared.generated.resources.ic_star
import oboeruapp.shared.generated.resources.ic_vocabulary
import oboeruapp.shared.generated.resources.ic_volume
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun OverallJlptMasteryBanner(
    level: JlptLevel,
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
        label = "jlpt_overall_mastery_${level.code}",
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
                        tr("${level.displayLabel} complete", "${level.displayLabel} tuntas")
                    } else {
                        tr("${level.displayLabel} mastery", "Penguasaan ${level.displayLabel}")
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
fun JlptModuleCatalogCard(
    summary: JlptModuleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val accentColor = jlptModuleAccent(summary.moduleType)
    val icon = jlptModuleIcon(summary.moduleType)
    val cardShape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = summary.progressFraction,
        label = "jlpt_module_progress_${summary.moduleType.name}",
    )

    val language = LocalAppLanguage.current
    val subtitleLine = if (summary.totalCount > 0) {
        val unitLabel = if (summary.unitCount == 1) {
            tr("1 unit", "1 unit")
        } else {
            tr("${summary.unitCount} units", "${summary.unitCount} unit")
        }
        val verbLabel = if (summary.moduleType == JlptModuleType.READING) {
            tr("read", "dibaca")
        } else {
            tr("mastered", "dikuasai")
        }
        "${summary.masteredCount} / ${summary.totalCount} $verbLabel · $unitLabel"
    } else {
        summary.moduleType.localizedSubtitle(language)
    }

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
                Icon(
                    imageVector = vectorResource(icon),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.moduleType.localizedLabel(language),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitleLine,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            if (summary.totalCount > 0) {
                Text(
                    text = "${summary.masteryPercent}%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.masteryPercent == 100) colors.emerald else accentColor,
                )
                Spacer(Modifier.width(6.dp))
            }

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
                        .background(if (summary.masteryPercent == 100) colors.emerald else accentColor),
                )
            }
        }
    }
}

@Composable
fun N5MiniMockTestCard(
    result: MatomeResultRecord?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val hasPassed = result?.passed == true
    val accent = if (hasPassed) colors.emerald else MaterialTheme.colorScheme.primary
    val cardShape = RoundedCornerShape(22.dp)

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
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(if (hasPassed) Res.drawable.ic_check else Res.drawable.ic_star),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("N5 Mini Mock Test", "Simulasi Ujian Mini N5"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        result == null -> tr(
                            "${N5MockTestSpec.TARGET_TOTAL_QUESTIONS} questions · Vocab, Kanji, Grammar, Reading",
                            "${N5MockTestSpec.TARGET_TOTAL_QUESTIONS} soal · Kosakata, Kanji, Tata Bahasa, Membaca",
                        )
                        hasPassed -> tr(
                            "Passed · Best ${result.bestPercent}% (${result.bestScore}/${result.totalQuestions})",
                            "Lulus · Terbaik ${result.bestPercent}% (${result.bestScore}/${result.totalQuestions})",
                        )
                        else -> tr(
                            "Best ${result.bestPercent}% · Pass ≥ ${N5MockTestSpec.PASS_THRESHOLD_PERCENT}%",
                            "Terbaik ${result.bestPercent}% · Lulus ≥ ${N5MockTestSpec.PASS_THRESHOLD_PERCENT}%",
                        )
                    },
                    fontSize = 12.sp,
                    color = if (hasPassed) colors.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
}

@Composable
fun UpcomingJlptModulesRow(
    modules: List<JlptModuleType>,
    modifier: Modifier = Modifier,
) {
    if (modules.isEmpty()) return
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(20.dp)

    val language = LocalAppLanguage.current
    val singleModule = modules.singleOrNull()
    if (singleModule != null) {
        val icon = jlptModuleIcon(singleModule)
        val accent = jlptModuleAccent(singleModule)
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorderSubtle, cardShape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    imageVector = vectorResource(icon),
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = singleModule.localizedLabel(language),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = singleModule.localizedSubtitle(language),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleFill)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = tr("Soon", "Segera"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        modules.forEach { module ->
            val icon = jlptModuleIcon(module)
            val accent = jlptModuleAccent(module)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, colors.cardBorderSubtle, cardShape)
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = vectorResource(icon),
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.subtleFill)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = tr("Soon", "Segera"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = module.localizedShortLabel(language),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = module.localizedSubtitle(language),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun jlptModuleAccent(moduleType: JlptModuleType): Color {
    val colors = OboeruTheme.colors
    return when (moduleType) {
        JlptModuleType.VOCABULARY -> colors.sky
        JlptModuleType.KANJI -> colors.violet
        JlptModuleType.GRAMMAR -> colors.emerald
        JlptModuleType.READING -> colors.amber
        JlptModuleType.LISTENING -> colors.orange
    }
}

fun jlptModuleIcon(moduleType: JlptModuleType): DrawableResource = when (moduleType) {
    JlptModuleType.VOCABULARY -> Res.drawable.ic_vocabulary
    JlptModuleType.KANJI -> Res.drawable.ic_kanji
    JlptModuleType.GRAMMAR -> Res.drawable.ic_grammar
    JlptModuleType.READING -> Res.drawable.ic_book
    JlptModuleType.LISTENING -> Res.drawable.ic_volume
}

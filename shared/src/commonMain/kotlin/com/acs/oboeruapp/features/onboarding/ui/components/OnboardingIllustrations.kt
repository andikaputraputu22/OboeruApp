package com.acs.oboeruapp.features.onboarding.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import kotlinx.coroutines.delay
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_book
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_grammar
import oboeruapp.shared.generated.resources.ic_star
import oboeruapp.shared.generated.resources.ic_timer
import org.jetbrains.compose.resources.vectorResource

/**
 * Animates floating card entrance smoothly when a page becomes active and resets
 * only once the page is completely off-screen (preventing mid-swipe flicker).
 */
@Composable
private fun rememberFloatingCardProgress(
    isActive: Boolean,
    isOffscreen: Boolean,
    delayMillis: Int,
): Animatable<Float, AnimationVector1D> {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isActive, isOffscreen) {
        when {
            isActive -> {
                if (progress.value < 1f) {
                    if (delayMillis > 0) delay(delayMillis.toLong())
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
            isOffscreen -> {
                progress.snapTo(0f)
            }
        }
    }

    return progress
}

private fun Modifier.floatingCardTransform(
    progress: Animatable<Float, AnimationVector1D>,
    slideOffsetPx: Float,
): Modifier = graphicsLayer {
    val p = progress.value
    alpha = p.coerceIn(0f, 1f)
    translationY = (1f - p) * slideOffsetPx
    val scale = 0.94f + (0.06f * p)
    scaleX = scale
    scaleY = scale
}

/**
 * Page 1 Illustration: 3 Floating Japanese Character Cards
 */
@Composable
fun JourneyIllustration(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    isOffscreen: Boolean = false,
) {
    val colors = OboeruTheme.colors
    val cardShadow = colors.navShadow
    val smallCardShape = RoundedCornerShape(18.dp)
    val mainCardShape = RoundedCornerShape(22.dp)
    val slideOffsetPx = with(LocalDensity.current) { 14.dp.toPx() }
    val leftProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 60)
    val rightProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 120)
    val centerProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Top-Left Floating Card ("あ")
        Box(
            modifier = Modifier
                .offset(x = (-95).dp, y = (-45).dp)
                .floatingCardTransform(leftProgress, slideOffsetPx)
                .rotate(-13f)
                .size(width = 100.dp, height = 82.dp)
                .shadow(14.dp, smallCardShape, spotColor = cardShadow)
                .clip(smallCardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, smallCardShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "あ",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .width(44.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(colors.sky),
            )
        }

        // 2. Top-Right Floating Card ("言葉")
        Box(
            modifier = Modifier
                .offset(x = 95.dp, y = (-55).dp)
                .floatingCardTransform(rightProgress, slideOffsetPx)
                .rotate(14f)
                .size(width = 110.dp, height = 82.dp)
                .shadow(14.dp, smallCardShape, spotColor = cardShadow)
                .clip(smallCardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, smallCardShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "言葉",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .width(48.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(colors.orange),
            )
        }

        // 3. Main Center Floating Card ("日本", larger)
        Box(
            modifier = Modifier
                .offset(y = 25.dp)
                .floatingCardTransform(centerProgress, slideOffsetPx)
                .rotate(-4f)
                .size(width = 180.dp, height = 125.dp)
                .shadow(20.dp, mainCardShape, spotColor = cardShadow)
                .clip(mainCardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorderStrong, mainCardShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "日本",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .width(80.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.emerald),
            )
        }
    }
}

/**
 * Page 2 Illustration: Dynamic Floating Learning Space Category Cards
 */
@Composable
fun LearningSpaceIllustration(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    isOffscreen: Boolean = false,
) {
    val colors = OboeruTheme.colors
    val slideOffsetPx = with(LocalDensity.current) { 14.dp.toPx() }
    val vocabProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 0)
    val kanjiProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 60)
    val grammarProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 120)
    val reviewProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 170)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Top-Left: Vocabulary Card (Sky)
        CategoryFloatingCard(
            title = tr("Vocabulary", "Kosakata"),
            icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_book),
                    contentDescription = null,
                    tint = colors.sky,
                    modifier = Modifier.size(21.dp),
                )
            },
            accentColor = colors.sky,
            modifier = Modifier
                .offset(x = (-66).dp, y = (-54).dp)
                .floatingCardTransform(vocabProgress, slideOffsetPx)
                .rotate(-8f)
                .size(width = 118.dp, height = 104.dp),
        )

        // 2. Top-Right: Kanji Card (Violet)
        CategoryFloatingCard(
            title = "Kanji",
            icon = {
                Text(
                    text = "漢",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.violet,
                )
            },
            accentColor = colors.violet,
            modifier = Modifier
                .offset(x = 64.dp, y = (-32).dp)
                .floatingCardTransform(kanjiProgress, slideOffsetPx)
                .rotate(9f)
                .size(width = 114.dp, height = 104.dp),
        )

        // 3. Bottom-Left: Grammar Card (Emerald)
        CategoryFloatingCard(
            title = tr("Grammar", "Tata Bahasa"),
            icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_grammar),
                    contentDescription = null,
                    tint = colors.emerald,
                    modifier = Modifier.size(20.dp),
                )
            },
            accentColor = colors.emerald,
            modifier = Modifier
                .offset(x = (-54).dp, y = 54.dp)
                .floatingCardTransform(grammarProgress, slideOffsetPx)
                .rotate(5f)
                .size(width = 118.dp, height = 102.dp),
        )

        // 4. Bottom-Right: Review Card (Orange)
        CategoryFloatingCard(
            title = tr("Review", "Ulasan"),
            icon = {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_timer),
                    contentDescription = null,
                    tint = colors.orange,
                    modifier = Modifier.size(20.dp),
                )
            },
            accentColor = colors.orange,
            modifier = Modifier
                .offset(x = 68.dp, y = 74.dp)
                .floatingCardTransform(reviewProgress, slideOffsetPx)
                .rotate(-7f)
                .size(width = 114.dp, height = 104.dp),
        )
    }
}

@Composable
private fun CategoryFloatingCard(
    title: String,
    icon: @Composable () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val cardShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .shadow(14.dp, cardShape, spotColor = colors.navShadow)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Page 3 Illustration: 3 Floating Progress Indicator Cards
 */
@Composable
fun ProgressIllustration(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    isOffscreen: Boolean = false,
) {
    val colors = OboeruTheme.colors
    val cardShadow = colors.navShadow
    val smallCardShape = RoundedCornerShape(22.dp)
    val heroCardShape = RoundedCornerShape(24.dp)
    val slideOffsetPx = with(LocalDensity.current) { 14.dp.toPx() }
    val goalProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 0)
    val streakProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 70)
    val heroProgress = rememberFloatingCardProgress(isActive, isOffscreen, delayMillis = 120)

    val showGauges = isActive || !isOffscreen
    val goalSweep = animateFloatAsState(
        targetValue = if (showGauges) 280f else 0f,
        animationSpec = tween(durationMillis = 620, delayMillis = 80, easing = FastOutSlowInEasing),
        label = "onboarding_goal_sweep",
    )
    val streakSweep = animateFloatAsState(
        targetValue = if (showGauges) 310f else 0f,
        animationSpec = tween(durationMillis = 620, delayMillis = 140, easing = FastOutSlowInEasing),
        label = "onboarding_streak_sweep",
    )
    val masterySweep = animateFloatAsState(
        targetValue = if (showGauges) 360f else 0f,
        animationSpec = tween(durationMillis = 680, delayMillis = 180, easing = FastOutSlowInEasing),
        label = "onboarding_mastery_sweep",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Top-Left Card: Daily Goal (Sky)
        Box(
            modifier = Modifier
                .offset(x = (-78).dp, y = (-46).dp)
                .floatingCardTransform(goalProgress, slideOffsetPx)
                .rotate(-8f)
                .size(width = 116.dp, height = 108.dp)
                .shadow(14.dp, smallCardShape, spotColor = cardShadow)
                .clip(smallCardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, smallCardShape)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularGauge(
                    sweepAngle = { goalSweep.value },
                    accentColor = colors.sky,
                ) {
                    Text(
                        text = "80%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tr("Daily Goal", "Target Harian"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 2. Top-Right Card: Habit Streak (Orange)
        Box(
            modifier = Modifier
                .offset(x = 78.dp, y = (-46).dp)
                .floatingCardTransform(streakProgress, slideOffsetPx)
                .rotate(8f)
                .size(width = 116.dp, height = 108.dp)
                .shadow(14.dp, smallCardShape, spotColor = cardShadow)
                .clip(smallCardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorder, smallCardShape)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularGauge(
                    sweepAngle = { streakSweep.value },
                    accentColor = colors.orange,
                ) {
                    Text(
                        text = tr("7d", "7 hr"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_star),
                        contentDescription = null,
                        tint = colors.orange,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = tr("Streak", "Runtutan"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.orange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 3. Center-Bottom Hero Card: Session Target (Emerald)
        Box(
            modifier = Modifier
                .offset(y = 48.dp)
                .floatingCardTransform(heroProgress, slideOffsetPx)
                .rotate(-3f)
                .size(width = 196.dp, height = 104.dp)
                .shadow(18.dp, heroCardShape, spotColor = cardShadow)
                .clip(heroCardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorderStrong, heroCardShape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularGauge(
                    sweepAngle = { masterySweep.value },
                    accentColor = colors.emerald,
                    size = 52.dp,
                    strokeWidth = 5.dp,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_check),
                        contentDescription = null,
                        tint = colors.emerald,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "10 / 10",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tr("Session Target", "Target Sesi"),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_check),
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = tr("Mastered", "Dikuasai"),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.emerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularGauge(
    sweepAngle: () -> Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    strokeWidth: Dp = 4.5.dp,
    centerContent: @Composable () -> Unit,
) {
    val trackColor = OboeruTheme.colors.progressTrack
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val sweep = sweepAngle()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (sweep > 0f) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        centerContent()
    }
}

package com.acs.oboeruapp.core.designsystem.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_volume
import org.jetbrains.compose.resources.vectorResource

/**
 * Compact circular icon button for playing Japanese pronunciation.
 */
@Composable
fun AudioIconButton(
    onClick: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    contentDescription: String? = null,
) {
    val resolvedDescription = contentDescription ?: tr("Play pronunciation", "Putar pelafalan")
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.30f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vectorResource(Res.drawable.ic_volume),
            contentDescription = resolvedDescription,
            tint = accentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Pill button with a volume icon and short text label (e.g., "Listen", "Slow").
 */
@Composable
fun AudioPillButton(
    label: String,
    onClick: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    neutralStyle: Boolean = false,
) {
    val colors = OboeruTheme.colors
    val bgColor = if (neutralStyle) colors.subtleFill else accentColor.copy(alpha = 0.14f)
    val borderColor = if (neutralStyle) colors.cardBorderStrong else accentColor.copy(alpha = 0.32f)
    val contentColor = if (neutralStyle) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f) else accentColor

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = vectorResource(Res.drawable.ic_volume),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}

/**
 * Prominent circular audio trigger used as the prompt in Listening Quiz mode.
 * Animates a subtle breathing outer ring while speech playback is active.
 */
@Composable
fun AudioHeroButton(
    isSpeaking: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseScale = if (isSpeaking) {
        val infiniteTransition = rememberInfiniteTransition(label = "audio_hero_pulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "audio_hero_ring_scale",
        )
        animated
    } else {
        1.0f
    }

    Box(
        modifier = modifier.size(94.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer ambient halo
        Box(
            modifier = Modifier
                .size(88.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isSpeaking) 0.28f else 0.16f),
                            accentColor.copy(alpha = 0.02f),
                        )
                    )
                ),
        )

        // Interactive core circle
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (isSpeaking) 0.24f else 0.16f))
                .border(
                    width = 1.5.dp,
                    color = accentColor.copy(alpha = if (isSpeaking) 0.70f else 0.42f),
                    shape = CircleShape,
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_volume),
                contentDescription = tr("Play pronunciation", "Putar pelafalan"),
                tint = accentColor,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

package com.acs.oboeruapp.features.kana.flashcard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_check
import org.jetbrains.compose.resources.vectorResource

@Composable
fun FlashcardSessionComplete(
    subtitle: String,
    goodCount: Int,
    easyCount: Int,
    againCount: Int,
    accuracyPercent: Int,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    primaryButtonText: String? = null,
    doneButtonText: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
) {
    val resolvedTitle = title ?: tr("Session Complete!", "Sesi Selesai!")
    val resolvedPrimaryText = primaryButtonText ?: tr("Practice Again", "Latihan Lagi")
    val resolvedDoneText = doneButtonText ?: tr("Back to Home", "Kembali ke Beranda")
    val colors = OboeruTheme.colors
    val emerald = colors.emerald
    val cardShape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(colors.bannerSuccessStart, colors.bannerEnd)
                    )
                )
                .border(1.dp, emerald.copy(alpha = 0.28f), cardShape)
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(emerald.copy(alpha = 0.16f))
                    .border(1.dp, emerald.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = null,
                    tint = emerald,
                    modifier = Modifier.size(26.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = resolvedTitle,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(emerald.copy(alpha = 0.14f))
                    .border(1.dp, emerald.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = tr("$accuracyPercent% recall rate", "$accuracyPercent% tingkat ingat"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = emerald,
                )
            }

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SessionStatTile(
                    label = tr("Good", "Baik"),
                    value = goodCount.toString(),
                    accentColor = colors.sky,
                    modifier = Modifier.weight(1f),
                )
                SessionStatTile(
                    label = tr("Easy", "Mudah"),
                    value = easyCount.toString(),
                    accentColor = emerald,
                    modifier = Modifier.weight(1f),
                )
                SessionStatTile(
                    label = tr("Again", "Ulangi"),
                    value = againCount.toString(),
                    accentColor = colors.softRed,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        if (onPrimaryClick != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(colors.ctaBackground)
                    .clickable(onClick = onPrimaryClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = resolvedPrimaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ctaContent,
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .clickable(onClick = onDoneClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = resolvedDoneText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(colors.ctaBackground)
                    .clickable(onClick = onDoneClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = resolvedDoneText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ctaContent,
                )
            }
        }
    }
}

@Composable
private fun SessionStatTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.subtleFill)
            .border(1.dp, colors.cardBorderSubtle, shape)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

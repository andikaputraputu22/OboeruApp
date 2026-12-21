package com.acs.oboeruapp.features.review.ui.components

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SrsInfoBottomSheet(
    onDismiss: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val intervalSteps = remember(colors) {
        listOf(
            "10m" to colors.orange,
            "1d" to colors.amber,
            "3d" to colors.sky,
            "7d+" to colors.emerald,
        )
    }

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
                    text = tr("How SRS Works", "Cara Kerja SRS"),
                    fontSize = 16.sp,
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

            Spacer(Modifier.height(14.dp))

            Text(
                text = tr(
                    "Spaced Repetition schedules every Kana, Vocabulary, Kanji, and Grammar item you study or miss to return right before you forget it, helping move it into long-term memory.",
                    "Pengulangan Berjarak (SRS) menjadwalkan setiap Kana, Kosakata, Kanji, dan Tata Bahasa yang kamu pelajari atau salah jawab agar muncul kembali tepat sebelum kamu lupa, membantu masuk ke ingatan jangka panjang.",
                ),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = tr("REVIEW INTERVALS", "INTERVAL ULASAN"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                intervalSteps.forEachIndexed { index, (label, color) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(color.copy(alpha = 0.13f))
                            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = color,
                        )
                    }
                    if (index < intervalSteps.lastIndex) {
                        Text(
                            text = "→",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = tr("RATING GUIDE", "PANDUAN PENILAIAN"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RatingGuideRow(
                    label = tr("Again", "Ulangi"),
                    description = tr(
                        "Resets interval to 10m and repeats in this session.",
                        "Mengulang interval ke 10 menit dan muncul lagi di sesi ini.",
                    ),
                    accentColor = colors.softRed,
                )
                RatingGuideRow(
                    label = tr("Good", "Baik"),
                    description = tr(
                        "Moves to the next review stage (1d → 3d → 7d → 60d).",
                        "Lanjut ke tahap ulasan berikutnya (1h → 3h → 7h → 60h).",
                    ),
                    accentColor = colors.sky,
                )
                RatingGuideRow(
                    label = tr("Easy", "Mudah"),
                    description = tr(
                        "Marks as Mastered and jumps ahead to a longer interval.",
                        "Menandai sebagai Dikuasai dan melompat ke interval lebih lama.",
                    ),
                    accentColor = colors.emerald,
                )
            }

            Spacer(Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(colors.ctaBackground)
                    .clickable(onClick = dismissAnimated),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Got it", "Mengerti"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ctaContent,
                )
            }
        }
    }
}

@Composable
private fun RatingGuideRow(
    label: String,
    description: String,
    accentColor: Color,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, colors.cardBorderSubtle, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accentColor),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

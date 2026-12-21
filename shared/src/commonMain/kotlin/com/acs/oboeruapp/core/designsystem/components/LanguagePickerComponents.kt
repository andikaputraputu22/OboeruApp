package com.acs.oboeruapp.core.designsystem.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.AppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_check
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_language
import org.jetbrains.compose.resources.vectorResource

/**
 * Compact top-right pill selector showing the active app language (e.g., globe + "EN" / "ID").
 * Used on Onboarding and Landing screens so users can switch language immediately.
 */
@Composable
fun LanguagePillButton(
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = CircleShape

    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_language),
                contentDescription = tr("Change language", "Ganti bahasa"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = language.shortLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = 0.3.sp,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageBottomSheet(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)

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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Language", "Bahasa"),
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
                    "Choose your preferred app language",
                    "Pilih bahasa tampilan aplikasi",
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
                AppLanguage.entries.forEach { language ->
                    LanguageOptionRow(
                        language = language,
                        isSelected = language == selectedLanguage,
                        onClick = { onSelectLanguage(language) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionRow(
    language: AppLanguage,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OboeruTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(18.dp)

    val containerColor = if (isSelected) {
        primary.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.45f else 0.60f)
    }
    val borderColor = if (isSelected) {
        primary.copy(alpha = 0.50f)
    } else {
        colors.cardBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) {
                        primary.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = language.shortLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) primary else MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = language.nativeName,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when (language) {
                    AppLanguage.ENGLISH -> tr("English (Default)", "Bahasa Inggris (Default)")
                    AppLanguage.INDONESIAN -> tr("Indonesian", "Bahasa Indonesia")
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isSelected) primary else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (isSelected) primary else colors.cardBorderStrong,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_check),
                    contentDescription = tr("Selected", "Dipilih"),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

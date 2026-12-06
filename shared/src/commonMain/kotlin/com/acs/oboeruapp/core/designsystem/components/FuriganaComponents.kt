package com.acs.oboeruapp.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme

/**
 * Compact global Furigana ON/OFF toggle pill (`ふりがな ON` / `ふりがな OFF`)
 * styled with Oboeru semantic tokens for both Dark and Light modes.
 */
@Composable
fun FuriganaTogglePill(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val activeAccent = colors.emerald
    val bgColor = if (enabled) {
        activeAccent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
    } else {
        colors.subtleFill
    }
    val borderColor = if (enabled) {
        activeAccent.copy(alpha = 0.42f)
    } else {
        colors.cardBorder
    }
    val textColor = if (enabled) {
        activeAccent
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onToggle)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (enabled) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (enabled) "ふりがな ON" else "ふりがな OFF",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
        )
    }
}

/**
 * Pure helper determining whether furigana reading should be shown above a word.
 * Avoids redundant reading display when the word is already pure kana (word == reading).
 */
fun shouldDisplayFurigana(
    word: String,
    reading: String,
    showFurigana: Boolean,
): Boolean = showFurigana && reading.isNotBlank() && reading.trim() != word.trim()

/**
 * Displays a Japanese word with optional ruby-style furigana reading above it.
 */
@Composable
fun FuriganaWordText(
    word: String,
    reading: String,
    showFurigana: Boolean,
    modifier: Modifier = Modifier,
    wordFontSize: TextUnit = 20.sp,
    readingFontSize: TextUnit = 11.sp,
    wordColor: Color = MaterialTheme.colorScheme.onSurface,
    readingColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    maxLines: Int = 1,
) {
    val displayReading = shouldDisplayFurigana(
        word = word,
        reading = reading,
        showFurigana = showFurigana,
    )

    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
    ) {
        if (displayReading) {
            Text(
                text = reading,
                fontSize = readingFontSize,
                fontWeight = FontWeight.Medium,
                color = readingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (horizontalAlignment == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Start,
            )
            Spacer(Modifier.height(1.dp))
        }
        Text(
            text = word,
            fontSize = wordFontSize,
            fontWeight = FontWeight.Bold,
            color = wordColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (horizontalAlignment == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Start,
        )
    }
}

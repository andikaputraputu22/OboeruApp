package com.acs.oboeruapp.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    val activeAccent = colors.furigana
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
 * Pure helper determining whether furigana reading should be shown above a word or sentence.
 * Avoids redundant reading display when the text is already pure kana (word == reading).
 */
fun shouldDisplayFurigana(
    word: String,
    reading: String,
    showFurigana: Boolean,
): Boolean = showFurigana && reading.isNotBlank() && reading.trim() != word.trim()

/**
 * Renders Japanese text with true inline interlinear ruby furigana positioned directly above
 * each Kanji run. Falls back to a single plain [Text] when furigana is off or unneeded.
 */
@Composable
fun FuriganaSentenceText(
    text: String,
    reading: String,
    showFurigana: Boolean,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = MaterialTheme.colorScheme.onSurface,
    furiganaFontSize: TextUnit = 10.sp,
    furiganaColor: Color = OboeruTheme.colors.furigana,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalSpacing: Dp = 4.dp,
    maxLines: Int = Int.MAX_VALUE,
) {
    val displayRuby = shouldDisplayFurigana(
        word = text,
        reading = reading,
        showFurigana = showFurigana,
    )
    if (!displayRuby) {
        Text(
            text = text,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            color = color,
            textAlign = if (horizontalArrangement == Arrangement.Center) TextAlign.Center else TextAlign.Start,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }

    val units = remember(text, reading) {
        FuriganaReadingAligner.toWrappableUnits(
            FuriganaReadingAligner.alignRuby(original = text, reading = reading)
        )
    }
    RubyFlowRow(
        units = units,
        accessibleText = text,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        color = color,
        furiganaFontSize = furiganaFontSize,
        furiganaColor = furiganaColor,
        highlightColor = color,
        horizontalArrangement = horizontalArrangement,
        verticalSpacing = verticalSpacing,
        modifier = modifier,
    )
}

/**
 * Renders a fill-in-the-blank Japanese cloze sentence with inline ruby furigana above Kanji
 * and a highlighted blank or filled answer segment.
 */
@Composable
fun FuriganaClozeSentenceText(
    templateJp: String,
    templateReading: String,
    replacementDisplay: String,
    showFurigana: Boolean,
    highlightColor: Color,
    modifier: Modifier = Modifier,
    replacementReading: String = replacementDisplay,
    fontSize: TextUnit = 20.sp,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    furiganaFontSize: TextUnit = 10.5.sp,
    furiganaColor: Color = OboeruTheme.colors.furigana,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Center,
    verticalSpacing: Dp = 4.dp,
) {
    val units = remember(templateJp, templateReading, replacementDisplay, replacementReading, showFurigana) {
        val raw = FuriganaReadingAligner.alignClozeRuby(
            templateJp = templateJp,
            templateReading = templateReading,
            replacementDisplay = replacementDisplay,
            replacementReading = replacementReading,
        )
        val filtered = if (showFurigana) raw else raw.map { it.copy(ruby = null) }
        FuriganaReadingAligner.toWrappableUnits(filtered)
    }
    val accessibleText = remember(templateJp, replacementDisplay) {
        templateJp.replace("___", replacementDisplay)
    }

    RubyFlowRow(
        units = units,
        accessibleText = accessibleText,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        color = color,
        furiganaFontSize = furiganaFontSize,
        furiganaColor = furiganaColor,
        highlightColor = highlightColor,
        horizontalArrangement = horizontalArrangement,
        verticalSpacing = verticalSpacing,
        modifier = modifier,
    )
}

/**
 * Displays a Japanese word or title with true inline ruby furigana positioned directly
 * above its Kanji characters (e.g., `た` above `食` in `食べる`).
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
    readingColor: Color = OboeruTheme.colors.furigana,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    maxLines: Int = 1,
) {
    val arrangement = when (horizontalAlignment) {
        Alignment.CenterHorizontally -> Arrangement.Center
        Alignment.End -> Arrangement.End
        else -> Arrangement.Start
    }
    FuriganaSentenceText(
        text = word,
        reading = reading,
        showFurigana = showFurigana,
        fontSize = wordFontSize,
        fontWeight = FontWeight.Bold,
        color = wordColor,
        furiganaFontSize = readingFontSize,
        furiganaColor = readingColor,
        horizontalArrangement = arrangement,
        verticalSpacing = 2.dp,
        maxLines = maxLines,
        modifier = modifier,
    )
}

@Composable
private fun RubyFlowRow(
    units: List<RubySegment>,
    accessibleText: String,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight,
    color: Color,
    furiganaFontSize: TextUnit,
    furiganaColor: Color,
    highlightColor: Color,
    horizontalArrangement: Arrangement.Horizontal,
    verticalSpacing: Dp,
    modifier: Modifier = Modifier,
) {
    val resolvedBaseLineHeight = if (lineHeight != TextUnit.Unspecified) {
        lineHeight
    } else {
        fontSize * 1.25f
    }
    val rubyLineHeight = furiganaFontSize * 1.15f

    FlowRow(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = accessibleText
        },
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        itemVerticalAlignment = Alignment.Bottom,
    ) {
        units.forEach { unit ->
            val unitColor = if (unit.isHighlighted) highlightColor else color
            val unitWeight = if (unit.isHighlighted) FontWeight.ExtraBold else fontWeight
            if (unit.ruby != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 0.5.dp),
                ) {
                    Text(
                        text = unit.ruby,
                        fontSize = furiganaFontSize,
                        lineHeight = rubyLineHeight,
                        fontWeight = FontWeight.SemiBold,
                        color = furiganaColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = unit.base,
                        fontSize = fontSize,
                        lineHeight = resolvedBaseLineHeight,
                        fontWeight = unitWeight,
                        color = unitColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            } else {
                Text(
                    text = unit.base,
                    fontSize = fontSize,
                    lineHeight = resolvedBaseLineHeight,
                    fontWeight = unitWeight,
                    color = unitColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

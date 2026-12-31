package com.acs.oboeruapp.features.home.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_add
import org.jetbrains.compose.resources.vectorResource

@Composable
fun HomeEmptyBlocksState(
    onAddBlockClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = tr("Your study space is ready", "Ruang belajarmu siap diisi"),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = tr(
                "Pin your favorite Japanese study blocks here to build a daily routine.",
                "Sematkan blok belajar bahasa Jepang pilihanmu di sini untuk membangun rutinitas harian.",
            ),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp),
        )

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier
                .height(48.dp)
                .clip(CircleShape)
                .background(colors.ctaBackground)
                .clickable(onClick = onAddBlockClick)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_add),
                contentDescription = null,
                tint = colors.ctaContent,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = tr("Add Study Block", "Tambah Blok Belajar"),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.ctaContent,
            )
        }
    }
}

@Preview
@Composable
private fun HomeEmptyBlocksStatePreview() {
    OboeruTheme {
        HomeEmptyBlocksState(
            onAddBlockClick = {},
            modifier = Modifier.padding(vertical = 32.dp),
        )
    }
}

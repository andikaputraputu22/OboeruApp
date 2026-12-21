package com.acs.oboeruapp.features.home.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.acs.oboeruapp.core.designsystem.components.ProfileAvatar
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.tr
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_notification
import org.jetbrains.compose.resources.vectorResource

@Composable
fun UserHeader(
    isAuthenticated: Boolean,
    photoUrl: String?,
    displayName: String?,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    greeting: String = if (isAuthenticated) "Konnichiwa," else "Welcome to",
    isReminderEnabled: Boolean = false,
    onNotificationClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(
                photoUrl = photoUrl,
                onClick = onProfileClick
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.height(42.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = if (!isAuthenticated && greeting == "Welcome to") {
                        tr("Welcome to", "Selamat datang di")
                    } else {
                        greeting
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isAuthenticated) displayName.orEmpty().ifBlank { "Oboeru" } else "Oboeru",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onNotificationClick != null) {
            IconButton(
                onClick = onNotificationClick
            ) {
                Box(
                    modifier = Modifier.size(26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_notification),
                        contentDescription = tr("Daily reminder", "Pengingat harian"),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(23.dp),
                    )
                    if (isReminderEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(OboeruTheme.colors.emerald),
                        )
                    }
                }
            }
        }
    }
}


package com.acs.oboeruapp.features.profile.ui.components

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.data.sync.SyncStatus
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataSyncBottomSheet(
    userEmail: String,
    isAuthenticated: Boolean,
    syncStatus: SyncStatus,
    lastSyncedLabel: String,
    pendingSyncCount: Int,
    syncErrorMessage: String?,
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val colors = OboeruTheme.colors
    val isSyncing = syncStatus == SyncStatus.SYNCING

    val (statusLabel, statusColor) = when {
        !isAuthenticated -> "Local only" to MaterialTheme.colorScheme.onSurfaceVariant
        isSyncing -> "Syncing..." to colors.sky
        syncStatus == SyncStatus.ERROR -> "Sync paused" to MaterialTheme.colorScheme.error
        pendingSyncCount > 0 -> "Changes pending" to colors.amber
        syncStatus == SyncStatus.SYNCED -> "Up to date" to colors.emerald
        else -> "Ready to sync" to MaterialTheme.colorScheme.primary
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
                    text = "Data & Sync",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                SheetIconCircleButton(
                    icon = Res.drawable.ic_close,
                    contentDescription = "Close",
                    onClick = dismissAnimated,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Text(
                text = "Offline-first cloud backup via Supabase",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 2.dp),
            )

            Spacer(Modifier.height(18.dp))

            // Status & Metadata Card
            val cardShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .border(1.dp, colors.cardBorder, cardShape)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                SyncInfoRow(
                    label = "Status",
                    valueContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = statusLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor,
                            )
                        }
                    },
                )

                SyncRowDivider()

                SyncInfoRow(
                    label = "Last synced",
                    valueContent = {
                        Text(
                            text = lastSyncedLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                )

                SyncRowDivider()

                SyncInfoRow(
                    label = "Pending changes",
                    valueContent = {
                        val pendingText = when {
                            pendingSyncCount == 0 -> "All saved"
                            pendingSyncCount == 1 -> "1 item"
                            else -> "$pendingSyncCount items"
                        }
                        val pendingColor = if (pendingSyncCount == 0) {
                            colors.emerald
                        } else {
                            colors.amber
                        }
                        Text(
                            text = pendingText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = pendingColor,
                        )
                    },
                )

                if (userEmail.isNotBlank()) {
                    SyncRowDivider()

                    SyncInfoRow(
                        label = "Account",
                        valueContent = {
                            Text(
                                text = userEmail,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            if (!syncErrorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                val errorShape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(errorShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f), errorShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = syncErrorMessage,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Your deck blocks, SRS mastery, and daily activity sync automatically across devices whenever you're online.",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
            )

            Spacer(Modifier.height(18.dp))

            // Primary Sync Now CTA
            val buttonEnabled = isAuthenticated && !isSyncing
            val buttonColor = if (buttonEnabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(buttonColor)
                    .clickable(enabled = buttonEnabled, onClick = onSyncNow),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = when {
                            !isAuthenticated -> "Sign in to sync"
                            isSyncing -> "Syncing..."
                            else -> "Sync Now"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncInfoRow(
    label: String,
    valueContent: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier.weight(1f, fill = false),
            contentAlignment = Alignment.CenterEnd,
        ) {
            valueContent()
        }
    }
}

@Composable
private fun SyncRowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(OboeruTheme.colors.divider),
    )
}

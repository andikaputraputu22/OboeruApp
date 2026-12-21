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
import com.acs.oboeruapp.core.data.sync.SyncErrorKind
import com.acs.oboeruapp.core.data.sync.SyncStatus
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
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
    syncErrorKind: SyncErrorKind?,
    syncErrorMessage: String?,
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val isSyncing = syncStatus == SyncStatus.SYNCING

    val (statusLabel, statusColor) = when {
        !isAuthenticated -> tr("Local only", "Hanya lokal") to MaterialTheme.colorScheme.onSurfaceVariant
        isSyncing -> tr("Syncing...", "Menyinkronkan...") to colors.sky
        syncStatus == SyncStatus.ERROR -> tr("Sync paused", "Sinkronisasi dijeda") to MaterialTheme.colorScheme.error
        pendingSyncCount > 0 -> tr("Changes pending", "Menunggu sinkronisasi") to colors.amber
        syncStatus == SyncStatus.SYNCED -> tr("Up to date", "Sudah terbaru") to colors.emerald
        else -> tr("Ready to sync", "Siap sinkronisasi") to MaterialTheme.colorScheme.primary
    }

    val resolvedErrorMessage = syncErrorKind?.localizedMessage(language) ?: syncErrorMessage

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
                    text = tr("Data & Sync", "Data & Sinkronisasi"),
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
                    "Offline-first cloud backup via Supabase",
                    "Cadangan cloud offline-first via Supabase",
                ),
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
                    label = tr("Last synced", "Terakhir sinkron"),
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
                    label = tr("Pending changes", "Perubahan tertunda"),
                    valueContent = {
                        val pendingText = when {
                            pendingSyncCount == 0 -> tr("All saved", "Semua tersimpan")
                            pendingSyncCount == 1 -> tr("1 item", "1 item")
                            else -> tr("$pendingSyncCount items", "$pendingSyncCount item")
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
                        label = tr("Account", "Akun"),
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

            if (!resolvedErrorMessage.isNullOrBlank()) {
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
                        text = resolvedErrorMessage,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = tr(
                    "Your deck blocks, SRS mastery, and daily activity sync automatically across devices whenever you're online.",
                    "Blok belajar, progres SRS, dan aktivitas harianmu disinkronkan otomatis antar perangkat saat kamu online.",
                ),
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
                            !isAuthenticated -> tr("Sign in to sync", "Masuk untuk sinkronisasi")
                            isSyncing -> tr("Syncing...", "Menyinkronkan...")
                            else -> tr("Sync Now", "Sinkronkan Sekarang")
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

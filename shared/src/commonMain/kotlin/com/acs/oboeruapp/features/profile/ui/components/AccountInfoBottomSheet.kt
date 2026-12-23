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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import com.acs.oboeruapp.features.profile.ui.DeleteAccountError
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_apple
import oboeruapp.shared.generated.resources.ic_arrow_right
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_delete
import oboeruapp.shared.generated.resources.ic_google
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountInfoBottomSheet(
    userName: String,
    userEmail: String,
    authProvider: String?,
    isAuthenticated: Boolean,
    isDeletingAccount: Boolean,
    deleteAccountError: DeleteAccountError?,
    onDeleteAccountConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDeletingState by rememberUpdatedState(isDeletingAccount)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !isDeletingState },
    )
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isDeletingAccount) {
                onDismiss()
            }
        },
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
                    text = tr("Account Information", "Informasi Akun"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                SheetIconCircleButton(
                    icon = Res.drawable.ic_close,
                    contentDescription = tr("Close", "Tutup"),
                    onClick = {
                        if (!isDeletingAccount) {
                            dismissAnimated()
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Text(
                text = tr(
                    "Manage your signed-in Oboeru account",
                    "Kelola akun Oboeru yang sedang masuk",
                ),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 2.dp),
            )

            Spacer(Modifier.height(18.dp))

            // Account Details Card
            val cardShape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .border(1.dp, colors.cardBorder, cardShape)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                AccountDetailRow(
                    label = tr("Name", "Nama"),
                    valueContent = {
                        Text(
                            text = userName.ifBlank { "Oboeru" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )

                AccountDetailDivider()

                AccountDetailRow(
                    label = "Email",
                    valueContent = {
                        Text(
                            text = userEmail.ifBlank { "—" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )

                AccountDetailDivider()

                AccountDetailRow(
                    label = tr("Sign-in method", "Metode masuk"),
                    valueContent = {
                        ProviderBadge(provider = authProvider ?: "Google")
                    },
                )
            }

            if (deleteAccountError != null) {
                Spacer(Modifier.height(12.dp))
                val errorShape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(errorShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
                            shape = errorShape,
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = deleteAccountError.localizedMessage(language),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Separated Destructive Action Section
            Text(
                text = tr("Danger zone", "Zona berbahaya"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )

            val deleteEnabled = isAuthenticated && !isDeletingAccount
            val dangerShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(dangerShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = if (colors.isDark) 0.10f else 0.06f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
                        shape = dangerShape,
                    )
                    .clickable(enabled = deleteEnabled) {
                        showDeleteConfirmDialog = true
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_delete),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDeletingAccount) {
                            tr("Deleting account...", "Menghapus akun...")
                        } else {
                            tr("Delete account", "Hapus akun")
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr(
                            "Permanently delete your account, cloud backup, and local study data",
                            "Hapus akun, cadangan cloud, dan data belajar lokal secara permanen",
                        ),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!isDeletingAccount) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_arrow_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = tr("Delete your account?", "Hapus akunmu?"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = tr(
                        "This permanently deletes your Oboeru account, cloud sync backups, study blocks, and all learning progress on this device. This action cannot be undone.",
                        "Tindakan ini akan menghapus akun Oboeru, cadangan sinkronisasi cloud, blok belajar, serta seluruh progres belajarmu di perangkat ini secara permanen. Tindakan ini tidak dapat dibatalkan.",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAccountConfirm()
                    },
                ) {
                    Text(
                        text = tr("Delete permanently", "Hapus permanen"),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(
                        text = tr("Cancel", "Batal"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

@Composable
private fun ProviderBadge(provider: String) {
    val colors = OboeruTheme.colors
    val normalized = provider.lowercase()
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (normalized) {
            "google" -> {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_google),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(14.dp),
                )
            }
            "apple" -> {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_apple),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = provider,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AccountDetailRow(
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
private fun AccountDetailDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(OboeruTheme.colors.divider),
    )
}

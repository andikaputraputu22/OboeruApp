package com.acs.oboeruapp.features.profile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.acs.oboeruapp.core.designsystem.components.rememberAnimatedSheetDismiss
import com.acs.oboeruapp.core.designsystem.theme.OboeruTheme
import com.acs.oboeruapp.core.i18n.LocalAppLanguage
import com.acs.oboeruapp.core.i18n.tr
import com.acs.oboeruapp.core.notification.NotificationPermissionState
import com.acs.oboeruapp.core.notification.ReminderTimeFormatter
import com.acs.oboeruapp.core.notification.StudyReminderConfig
import com.acs.oboeruapp.core.notification.StudyReminderError
import com.acs.oboeruapp.features.deck.ui.components.SheetIconCircleButton
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import oboeruapp.shared.generated.resources.Res
import oboeruapp.shared.generated.resources.ic_close
import oboeruapp.shared.generated.resources.ic_notification
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReminderBottomSheet(
    config: StudyReminderConfig,
    permissionState: NotificationPermissionState,
    isUpdating: Boolean,
    error: StudyReminderError?,
    deniedAttentionTick: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectTime: (hour: Int, minute: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshPermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissAnimated = rememberAnimatedSheetDismiss(sheetState, onDismiss)
    val colors = OboeruTheme.colors
    val language = LocalAppLanguage.current
    val primary = MaterialTheme.colorScheme.primary
    val errorMessage = error?.localizedMessage(language)

    LifecycleResumeEffect(Unit) {
        onRefreshPermission()
        onPauseOrDispose { }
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
            // Fixed-style centered header matching Appearance & Data Sync sheets
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Daily reminder", "Pengingat harian"),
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
                    "Choose when Oboeru reminds you to practice",
                    "Pilih waktu Oboeru mengingatkanmu untuk latihan",
                ),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            )

            Spacer(Modifier.height(20.dp))

            // Master Toggle Row
            val cardShape = RoundedCornerShape(20.dp)
            val cardBg = MaterialTheme.colorScheme.surfaceVariant.copy(
                alpha = if (colors.isDark) 0.42f else 0.50f,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardBg)
                    .border(1.dp, colors.cardBorder, cardShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_notification),
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Daily study reminder", "Pengingat belajar harian"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (config.enabled) {
                            tr(
                                "Every day at ${config.formattedTime}",
                                "Setiap hari pukul ${config.formattedTime}",
                            )
                        } else {
                            tr("Off", "Nonaktif")
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.width(12.dp))

                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled,
                    enabled = !isUpdating,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.ctaContent,
                        checkedTrackColor = colors.ctaBackground,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = colors.subtleFill,
                        uncheckedBorderColor = colors.cardBorderStrong,
                    ),
                )
            }

            if (permissionState == NotificationPermissionState.DENIED) {
                Spacer(Modifier.height(12.dp))

                ReminderNoticeCard(
                    title = tr("Notifications are turned off", "Notifikasi sedang nonaktif"),
                    body = tr(
                        "Allow notifications for Oboeru in device settings to receive your daily reminder.",
                        "Izinkan notifikasi untuk Oboeru di pengaturan perangkat agar menerima pengingat harian.",
                    ),
                    buttonLabel = tr("Open Settings", "Buka Pengaturan"),
                    attentionTick = deniedAttentionTick,
                    onButtonClick = onOpenSettings,
                )
            }

            Spacer(Modifier.height(14.dp))

            // Unified Time Picker & Presets Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (config.enabled) 1f else 0.72f)
                    .clip(cardShape)
                    .background(cardBg)
                    .border(1.dp, colors.cardBorder, cardShape)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
            ) {
                Text(
                    text = tr("Reminder time", "Waktu pengingat"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(14.dp))

                // Symmetrical Hour : Minute + AM/PM picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TimeDigitSpinnerColumn(
                        valueText = ReminderTimeFormatter.formatTwoDigits(
                            ReminderTimeFormatter.hour12(config.hour),
                        ),
                        enabled = !isUpdating,
                        onIncrement = {
                            onSelectTime(
                                ReminderTimeFormatter.stepHour(config.hour, +1),
                                config.minute,
                            )
                        },
                        onDecrement = {
                            onSelectTime(
                                ReminderTimeFormatter.stepHour(config.hour, -1),
                                config.minute,
                            )
                        },
                    )

                    Text(
                        text = ":",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )

                    TimeDigitSpinnerColumn(
                        valueText = ReminderTimeFormatter.formatTwoDigits(config.minute),
                        enabled = !isUpdating,
                        onIncrement = {
                            onSelectTime(
                                config.hour,
                                ReminderTimeFormatter.stepMinute(
                                    config.minute,
                                    +ReminderTimeFormatter.MINUTE_STEP,
                                ),
                            )
                        },
                        onDecrement = {
                            onSelectTime(
                                config.hour,
                                ReminderTimeFormatter.stepMinute(
                                    config.minute,
                                    -ReminderTimeFormatter.MINUTE_STEP,
                                ),
                            )
                        },
                    )

                    Spacer(Modifier.width(20.dp))

                    AmPmToggleColumn(
                        isAm = ReminderTimeFormatter.isAm(config.hour),
                        enabled = !isUpdating,
                        onSelectAm = { selectAm ->
                            if (selectAm != ReminderTimeFormatter.isAm(config.hour)) {
                                onSelectTime(
                                    ReminderTimeFormatter.toggleAmPm(config.hour),
                                    config.minute,
                                )
                            }
                        },
                    )
                }

                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.divider),
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = tr("Quick presets", "Pilihan cepat"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(10.dp))

                // Balanced 4-column single row (zero ragged wrapping)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReminderTimeFormatter.presets.forEach { preset ->
                        val isSelected = config.hour == preset.hour && config.minute == preset.minute
                        val pillShape = RoundedCornerShape(14.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .background(
                                    if (isSelected) {
                                        colors.ctaBackground
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) colors.ctaBackground else colors.cardBorder,
                                    shape = pillShape,
                                )
                                .clickable(enabled = !isUpdating) {
                                    onSelectTime(preset.hour, preset.minute)
                                }
                                .padding(horizontal = 4.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = preset.localizedTitle(language),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) {
                                    colors.ctaContent.copy(alpha = 0.78f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = preset.label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) {
                                    colors.ctaContent
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ReminderNoticeCard(
    title: String,
    body: String,
    buttonLabel: String,
    attentionTick: Int,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val noticeShape = RoundedCornerShape(18.dp)
    val shakeOffsetDp = remember { Animatable(0f) }
    val cardScale = remember { Animatable(1f) }
    val highlightProgress = remember { Animatable(0f) }
    var lastHandledTick by remember { mutableIntStateOf(attentionTick) }

    LaunchedEffect(attentionTick) {
        if (attentionTick <= lastHandledTick) return@LaunchedEffect
        lastHandledTick = attentionTick
        coroutineScope {
            launch {
                highlightProgress.snapTo(1f)
                highlightProgress.animateTo(0f, tween(durationMillis = 520))
            }
            launch {
                cardScale.animateTo(1.035f, tween(durationMillis = 90))
                cardScale.animateTo(1f, tween(durationMillis = 220))
            }
            launch {
                val offsets = listOf(-9f, 9f, -6f, 6f, -3f, 3f, 0f)
                offsets.forEach { targetDp ->
                    shakeOffsetDp.animateTo(targetDp, tween(durationMillis = 48))
                }
            }
        }
    }

    val borderColor = lerp(colors.cardBorder, colors.orange, highlightProgress.value)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = shakeOffsetDp.value * density
                scaleX = cardScale.value
                scaleY = cardScale.value
            }
            .clip(noticeShape)
            .background(colors.subtleFill)
            .border(1.dp, borderColor, noticeShape)
            .padding(14.dp),
    ) {
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = body,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.cardBorderStrong, CircleShape)
                .clickable(onClick = onButtonClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = buttonLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TimeDigitSpinnerColumn(
    valueText: String,
    enabled: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.width(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StepperCircleButton(
            symbol = "+",
            enabled = enabled,
            onClick = onIncrement,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = valueText,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        StepperCircleButton(
            symbol = "−",
            enabled = enabled,
            onClick = onDecrement,
        )
    }
}

@Composable
private fun AmPmToggleColumn(
    isAm: Boolean,
    enabled: Boolean,
    onSelectAm: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .width(56.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, shape)
            .padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        listOf(true to "AM", false to "PM").forEach { (amOption, label) ->
            val selected = amOption == isAm
            val itemShape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(itemShape)
                    .background(if (selected) colors.ctaBackground else Color.Transparent)
                    .clickable(enabled = enabled) { onSelectAm(amOption) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) colors.ctaContent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StepperCircleButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OboeruTheme.colors

    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

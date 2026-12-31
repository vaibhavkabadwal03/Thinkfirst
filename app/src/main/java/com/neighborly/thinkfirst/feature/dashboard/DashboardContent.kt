package com.neighborly.thinkfirst.feature.dashboard

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.components.AppIcon
import com.neighborly.thinkfirst.components.LightCooldownBottomSheet
import com.neighborly.thinkfirst.domain.model.LightCooldownConfig
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.ui.theme.MonitoringLightSage
import com.neighborly.thinkfirst.ui.theme.MonitoringStrictAmber
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreen
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextSecondary
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme

@Composable
fun DashboardContent(
    restrictedApps: DashboardUiState,
    onManageAppsClick: () -> Unit,
    onLightCooldownChanged: (Long) -> Unit = {},
    showBatteryOptimizationBanner: Boolean = false,
    requiresAutostartSetting: Boolean = false,
    onFixBatteryOptimizationClick: () -> Unit = {},
    onDismissBatteryBanner: () -> Unit = {},
    showNotificationBanner: Boolean = false,
    onAllowNotificationClick: () -> Unit = {},
    onDismissNotificationBanner: () -> Unit = {},
    isExportingLogs: Boolean = false,
    onSendLogsClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showCooldownSheet by remember { mutableStateOf(false) }
    var showSendLogsDialog by remember { mutableStateOf(false) }
    val isDebuggable = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val cooldownPresets = remember(isDebuggable) {
        LightCooldownConfig.presetsForBuild(isDebuggable)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "ThinkFirst",
                color = Color(0xFF22C55E),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Monitoring:",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
                    checked = restrictedApps.monitoringEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF22C55E),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.Gray,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Restricted Apps Summary",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = restrictedApps.restrictedAppsCount.toString(),
                        color = Color(0xFF22C55E),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                    )

                    Text(
                        text = "Active Count",
                        color = Color(0xFF22C55E),
                        fontSize = 14.sp,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(
                            items = restrictedApps.restrictedAppModes.entries.toList(),
                            key = { it.key },
                        ) { (packageName, mode) ->
                            val ringColor = if (mode == MonitoringMode.LIGHT) {
                                MonitoringLightSage
                            } else {
                                MonitoringStrictAmber
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(1.8.dp, ringColor, CircleShape)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(
                                    packageName = packageName,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape),
                                )
                            }
                        }
                    }

                    if (restrictedApps.restrictedAppModes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (restrictedApps.hasLightApps) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MonitoringLightSage.copy(alpha = 0.12f))
                                        .border(
                                            width = 0.9.dp,
                                            color = MonitoringLightSage.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(50),
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                            showCooldownSheet = true
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MonitoringLightSage),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${stringResource(R.string.mode_light)} · ${LightCooldownConfig.formatShort(restrictedApps.lightCooldownSeconds)}",
                                        color = MonitoringLightSage,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.light_cooldown_sheet_title),
                                        tint = MonitoringLightSage,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                ModeDotLegend(
                                    color = MonitoringLightSage,
                                    label = stringResource(R.string.mode_light),
                                )
                            }

                            ModeDotLegend(
                                color = MonitoringStrictAmber,
                                label = stringResource(R.string.mode_strict),
                            )
                        }
                    }
                }
            }

            if (showNotificationBanner) {
                Spacer(modifier = Modifier.height(16.dp))
                ReliabilityPromptCard(
                    title = stringResource(R.string.notif_card_title),
                    description = stringResource(R.string.notif_card_desc),
                    actionLabel = stringResource(R.string.notif_card_allow_button),
                    onActionClick = onAllowNotificationClick,
                    onDismissClick = onDismissNotificationBanner,
                )
            }

            if (showBatteryOptimizationBanner) {
                Spacer(modifier = Modifier.height(16.dp))
                ReliabilityPromptCard(
                    title = stringResource(R.string.battery_card_title),
                    description = stringResource(
                        if (requiresAutostartSetting) {
                            R.string.battery_card_desc_autostart
                        } else {
                            R.string.battery_card_desc_generic
                        }
                    ),
                    actionLabel = stringResource(R.string.battery_card_fix_button),
                    onActionClick = onFixBatteryOptimizationClick,
                    onDismissClick = onDismissBatteryBanner,
                )
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onManageAppsClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(48.dp),
            ) {
                Text(
                    text = "Manage Apps",
                    color = Color.Black,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = { showSendLogsDialog = true },
                enabled = !isExportingLogs,
            ) {
                Text(
                    text = stringResource(
                        if (isExportingLogs) R.string.diag_exporting else R.string.diag_send_logs_button
                    ),
                    color = Color(0xFF777777),
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCooldownSheet) {
        LightCooldownBottomSheet(
            currentSeconds = restrictedApps.lightCooldownSeconds,
            presetsSeconds = cooldownPresets,
            onSave = { selectedSeconds ->
                onLightCooldownChanged(selectedSeconds)
                showCooldownSheet = false
            },
            onDismiss = { showCooldownSheet = false },
        )
    }

    if (showSendLogsDialog) {
        AlertDialog(
            onDismissRequest = { showSendLogsDialog = false },
            containerColor = Color(0xFF18181B),
            titleContentColor = Color.White,
            textContentColor = ThinkFirstTextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.diag_dialog_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.diag_dialog_body),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSendLogsDialog = false
                        onSendLogsClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MonitoringLightSage,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = stringResource(R.string.diag_dialog_confirm),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSendLogsDialog = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = ThinkFirstTextSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun ModeDotLegend(
    color: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = ThinkFirstTextSecondary,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ReliabilityPromptCard(
    title: String,
    description: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ThinkFirstGreen.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141A14)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                color = ThinkFirstGreen,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = description,
                color = ThinkFirstTextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismissClick) {
                    Text(
                        text = stringResource(R.string.battery_card_dismiss),
                        color = ThinkFirstTextSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onActionClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThinkFirstGreen,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Dashboard (Autostart OEM Card & Tappable Light Cooldown)",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun DashboardAutostartBatteryPreview() {
    ThinkFirstTheme {
        DashboardContent(
            restrictedApps = DashboardUiState(
                restrictedAppModes = mapOf(
                    "com.example.one" to MonitoringMode.STRICT,
                    "com.example.two" to MonitoringMode.LIGHT,
                ),
                isServiceRunning = true,
                lightCooldownSeconds = 15L * 60L,
            ),
            onManageAppsClick = {},
            showBatteryOptimizationBanner = true,
            requiresAutostartSetting = true,
        )
    }
}

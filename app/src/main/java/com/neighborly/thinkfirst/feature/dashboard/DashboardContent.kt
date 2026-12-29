package com.neighborly.thinkfirst.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.components.AppIcon
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreen
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextSecondary
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme

@Composable
fun DashboardContent(
    restrictedApps: DashboardUiState,
    onManageAppsClick: () -> Unit,
    showBatteryOptimizationBanner: Boolean = false,
    isXiaomiDevice: Boolean = false,
    onFixBatteryOptimizationClick: () -> Unit = {},
    onDismissBatteryBanner: () -> Unit = {},
) {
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
                        items(restrictedApps.restrictedPackageNames.toList()) { packageName ->
                            AppIcon(
                                packageName = packageName,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                }
            }

            if (showBatteryOptimizationBanner) {
                Spacer(modifier = Modifier.height(20.dp))
                BatteryOptimizationCard(
                    isXiaomiDevice = isXiaomiDevice,
                    onFixClick = onFixBatteryOptimizationClick,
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

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun BatteryOptimizationCard(
    isXiaomiDevice: Boolean,
    onFixClick: () -> Unit,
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
                text = stringResource(R.string.battery_card_title),
                color = ThinkFirstGreen,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(
                    if (isXiaomiDevice) {
                        R.string.battery_card_desc_xiaomi
                    } else {
                        R.string.battery_card_desc_generic
                    }
                ),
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
                    onClick = onFixClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThinkFirstGreen,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = stringResource(R.string.battery_card_fix_button),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Dashboard (HyperOS Battery Card)",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun DashboardHyperOsBatteryPreview() {
    ThinkFirstTheme {
        DashboardContent(
            restrictedApps = DashboardUiState(
                restrictedPackageNames = setOf("com.example.one", "com.example.two"),
                isServiceRunning = true,
            ),
            onManageAppsClick = {},
            showBatteryOptimizationBanner = true,
            isXiaomiDevice = true,
        )
    }
}

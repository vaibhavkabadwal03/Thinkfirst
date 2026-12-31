package com.neighborly.thinkfirst.feature.appselection

import android.content.pm.ApplicationInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.components.AppFilterSegmentedControl
import com.neighborly.thinkfirst.components.AppSearchBar
import com.neighborly.thinkfirst.components.AppSelectionRow
import com.neighborly.thinkfirst.components.AppTopBar
import com.neighborly.thinkfirst.components.LightCooldownBottomSheet
import com.neighborly.thinkfirst.domain.model.LightCooldownConfig
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.ui.theme.MonitoringLightSage
import com.neighborly.thinkfirst.ui.theme.MonitoringStrictAmber
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreen
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextSecondary

@Composable
fun AppSelectionContent(
    state: AppSelectionUiState,
    onAppModeChanged: (String, MonitoringMode) -> Unit,
    onSaveLightCooldown: (Long) -> Unit = {},
    onDismissLightCooldownSheet: () -> Unit = {},
    onSearchQueryChanged: (String) -> Unit,
    onAppFilterChanged: (AppFilter) -> Unit,
    onBackPress: () -> Unit,
    onDismissModeLegend: () -> Unit = {},
    onToggleModeLegend: () -> Unit = {},
    isOnboarding: Boolean = false,
    onContinueClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDebuggable = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val cooldownPresets = remember(isDebuggable) {
        LightCooldownConfig.presetsForBuild(isDebuggable)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 12.dp),
    ) {
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.loading_your_apps),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        } else {
            AppTopBar(
                onBackPress = onBackPress,
                title = stringResource(
                    if (isOnboarding) R.string.choose_apps_title else R.string.app_name
                ),
                showBackButton = !isOnboarding,
                onInfoClick = onToggleModeLegend,
            )

            if (isOnboarding) {
                Text(
                    text = stringResource(R.string.choose_apps_subtitle),
                    color = ThinkFirstTextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            AppFilterSegmentedControl(
                selectedFilter = state.appFilter,
                onFilterSelected = onAppFilterChanged,
                modifier = Modifier.padding(
                    horizontal = 12.dp,
                    vertical = 8.dp,
                ),
            )
            AppSearchBar(state, onSearchQueryChanged)

            AnimatedVisibility(visible = state.showModeLegend) {
                MonitoringModeLegendCard(
                    cooldownLabel = LightCooldownConfig.formatLong(state.lightCooldownSeconds),
                    onDismiss = onDismissModeLegend,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(
                    state.apps,
                    key = { it.packageName },
                ) { app ->
                    AppSelectionRow(
                        app = app,
                        mode = state.appModes[app.packageName] ?: MonitoringMode.NONE,
                        onModeSelected = { newMode ->
                            onAppModeChanged(app.packageName, newMode)
                        },
                        showSelectedStyle = state.appFilter == AppFilter.SELECTED,
                    )
                }
            }

            if (isOnboarding && onContinueClick != null) {
                val selectedCount = state.selectedPackages.size
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onContinueClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThinkFirstGreen,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .height(52.dp),
                ) {
                    Text(
                        text = if (selectedCount > 0) {
                            stringResource(R.string.onboarding_continue_count, selectedCount)
                        } else {
                            stringResource(R.string.onboarding_skip_for_now)
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (state.showLightCooldownSheet) {
        LightCooldownBottomSheet(
            currentSeconds = state.lightCooldownSeconds,
            presetsSeconds = cooldownPresets,
            onSave = onSaveLightCooldown,
            onDismiss = onDismissLightCooldownSheet,
        )
    }
}

@Composable
private fun MonitoringModeLegendCard(
    cooldownLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.7.dp, Color(0xFF2E2E33)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.mode_legend_title),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.mode_legend_got_it),
                        color = MonitoringLightSage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            ModeLegendRow(
                dotColor = MonitoringLightSage,
                label = stringResource(R.string.mode_light),
                description = stringResource(R.string.mode_light_desc, cooldownLabel),
            )
            ModeLegendRow(
                dotColor = MonitoringStrictAmber,
                label = stringResource(R.string.mode_strict),
                description = stringResource(R.string.mode_strict_desc),
            )
        }
    }
}

@Composable
private fun ModeLegendRow(
    dotColor: Color,
    label: String,
    description: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = dotColor, fontWeight = FontWeight.SemiBold)) {
                    append("$label: ")
                }
                withStyle(SpanStyle(color = ThinkFirstTextSecondary)) {
                    append(description)
                }
            },
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )
    }
}

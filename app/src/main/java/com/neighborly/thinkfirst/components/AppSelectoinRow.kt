package com.neighborly.thinkfirst.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardDefaults.cardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.domain.model.InstalledApp
import com.neighborly.thinkfirst.domain.model.MonitoringMode
import com.neighborly.thinkfirst.ui.theme.MonitoringLightSage
import com.neighborly.thinkfirst.ui.theme.MonitoringStrictAmber

private val NeutralTrackBorder = Color(0xFF4B4B52)
private val NeutralTrackBg = Color(0xFF141417)
private val NeutralCardBorder = Color(0xFF2A2A30)
private val MutedModeText = Color(0xFF9CA3AF)

@Composable
fun AppSelectionRow(
    app: InstalledApp,
    mode: MonitoringMode,
    onModeSelected: (MonitoringMode) -> Unit,
    showSelectedStyle: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val isSelected = mode != MonitoringMode.NONE
    val modeColor = when (mode) {
        MonitoringMode.LIGHT -> MonitoringLightSage
        MonitoringMode.STRICT -> MonitoringStrictAmber
        MonitoringMode.NONE -> NeutralTrackBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .border(
                    width = 0.6.dp,
                    color = NeutralCardBorder,
                    shape = RoundedCornerShape(12.dp),
                ),
            shape = RoundedCornerShape(12.dp),
            elevation = cardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppIcon(
                    packageName = app.packageName,
                    modifier = Modifier.size(44.dp),
                )

                Text(
                    text = app.appName,
                    color = Color(0xFFEAEAEA),
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .weight(1f),
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (showSelectedStyle && isSelected) {
                    AppCircularCheckbox(
                        checked = true,
                        checkedColor = modeColor,
                        modifier = Modifier.clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            onModeSelected(MonitoringMode.NONE)
                        },
                    )
                } else {
                    MonitoringModeSegmentedToggle(
                        mode = mode,
                        onModeSelected = { newMode ->
                            haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            onModeSelected(newMode)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MonitoringModeSegmentedToggle(
    mode: MonitoringMode,
    onModeSelected: (MonitoringMode) -> Unit,
) {
    val ringColor = when (mode) {
        MonitoringMode.LIGHT -> MonitoringLightSage
        MonitoringMode.STRICT -> MonitoringStrictAmber
        MonitoringMode.NONE -> NeutralTrackBorder
    }
    val separatorColor = when (mode) {
        MonitoringMode.LIGHT -> MonitoringLightSage.copy(alpha = 0.45f)
        MonitoringMode.STRICT -> MonitoringStrictAmber.copy(alpha = 0.45f)
        MonitoringMode.NONE -> NeutralTrackBorder
    }

    Row(
        modifier = Modifier
            .width(132.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(NeutralTrackBg)
            .border(
                width = if (mode == MonitoringMode.NONE) 1.dp else 1.6.dp,
                color = ringColor,
                shape = RoundedCornerShape(50),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable {
                    onModeSelected(
                        if (mode == MonitoringMode.LIGHT) MonitoringMode.NONE else MonitoringMode.LIGHT
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.mode_light),
                color = if (mode == MonitoringMode.LIGHT) MonitoringLightSage else MutedModeText,
                fontSize = 13.sp,
                fontWeight = if (mode == MonitoringMode.LIGHT) FontWeight.Bold else FontWeight.Medium,
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(18.dp)
                .background(separatorColor),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable {
                    onModeSelected(
                        if (mode == MonitoringMode.STRICT) MonitoringMode.NONE else MonitoringMode.STRICT
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.mode_strict),
                color = if (mode == MonitoringMode.STRICT) MonitoringStrictAmber else MutedModeText,
                fontSize = 13.sp,
                fontWeight = if (mode == MonitoringMode.STRICT) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

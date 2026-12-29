package com.neighborly.thinkfirst.feature.permissions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.feature.permissions.components.PermissionExplanation
import com.neighborly.thinkfirst.feature.permissions.components.PermissionHeader
import com.neighborly.thinkfirst.feature.permissions.components.ThinkFirstLogo
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreen
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreenDark
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreenSoft
import com.neighborly.thinkfirst.ui.theme.ThinkFirstSurface
import com.neighborly.thinkfirst.ui.theme.ThinkFirstSurfaceVariant
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextMuted
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextSecondary
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTheme

@Composable
fun PermissionsScreen(
    hasUsageAccess: Boolean,
    hasOverlayAccess: Boolean,
    onGrantUsageAccessClick: () -> Unit,
    onGrantOverlayAccessClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            ThinkFirstLogo()

            Spacer(modifier = Modifier.height(22.dp))

            PermissionHeader()

            Spacer(modifier = Modifier.height(12.dp))

            PermissionExplanation()

            Spacer(modifier = Modifier.height(28.dp))

            // 2-step interactive permissions checklist card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(ThinkFirstSurface)
                    .border(
                        width = 1.dp,
                        color = ThinkFirstGreen.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.permissions_card_header).uppercase(),
                    color = ThinkFirstGreenSoft,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                )

                PermissionRequirementRow(
                    title = stringResource(R.string.permission_usage_title),
                    subtitle = stringResource(R.string.permission_usage_subtitle),
                    isGranted = hasUsageAccess,
                    isActiveStep = !hasUsageAccess,
                    onGrantClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onGrantUsageAccessClick()
                    },
                )

                PermissionRequirementRow(
                    title = stringResource(R.string.permission_overlay_title),
                    subtitle = stringResource(R.string.permission_overlay_subtitle),
                    isGranted = hasOverlayAccess,
                    isActiveStep = hasUsageAccess && !hasOverlayAccess,
                    onGrantClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onGrantOverlayAccessClick()
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.thinkfirst_shield_lock_android),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = stringResource(R.string.privacy_statement1),
                    color = ThinkFirstGreenDark,
                    fontSize = 15.sp,
                )
                Text(
                    text = stringResource(R.string.privacy_statement2),
                    color = ThinkFirstTextMuted,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun PermissionRequirementRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    isActiveStep: Boolean,
    onGrantClick: () -> Unit,
) {
    val rowShape = RoundedCornerShape(16.dp)
    val rowBorderColor = when {
        isGranted -> ThinkFirstGreen.copy(alpha = 0.25f)
        isActiveStep -> ThinkFirstGreen.copy(alpha = 0.85f)
        else -> ThinkFirstGreenSoft.copy(alpha = 0.22f)
    }
    val rowBackgroundColor = when {
        isActiveStep -> ThinkFirstGreen.copy(alpha = 0.08f)
        else -> ThinkFirstSurfaceVariant
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(rowBackgroundColor)
            .border(
                width = if (isActiveStep) 1.5.dp else 1.dp,
                color = rowBorderColor,
                shape = rowShape,
            )
            .then(
                if (!isGranted) {
                    Modifier.clickable(onClick = onGrantClick)
                } else {
                    Modifier
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )

            if (isGranted) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ThinkFirstGreen.copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = ThinkFirstGreen.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(50),
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(ThinkFirstGreen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.permission_granted),
                        color = ThinkFirstGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Text(
            text = subtitle,
            color = ThinkFirstTextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )

        if (!isGranted) {
            if (isActiveStep) {
                Button(
                    onClick = onGrantClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThinkFirstGreen,
                        contentColor = Color.Black,
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    Text(
                        text = stringResource(R.string.permission_grant).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onGrantClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, ThinkFirstGreen.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ThinkFirstGreen.copy(alpha = 0.08f),
                        contentColor = ThinkFirstGreen,
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    Text(
                        text = stringResource(R.string.permission_grant).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Permissions Step 1",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun PermissionsScreenStep1Preview() {
    ThinkFirstTheme {
        PermissionsScreen(
            hasUsageAccess = false,
            hasOverlayAccess = false,
            onGrantUsageAccessClick = {},
            onGrantOverlayAccessClick = {},
        )
    }
}

@Preview(
    name = "Permissions Step 2",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun PermissionsScreenStep2Preview() {
    ThinkFirstTheme {
        PermissionsScreen(
            hasUsageAccess = true,
            hasOverlayAccess = false,
            onGrantUsageAccessClick = {},
            onGrantOverlayAccessClick = {},
        )
    }
}

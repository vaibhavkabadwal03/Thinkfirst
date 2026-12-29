package com.neighborly.thinkfirst.feature.permissions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
    val primaryShape = RoundedCornerShape(28.dp)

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
        Spacer(modifier = Modifier.height(12.dp))

        ThinkFirstLogo()

        Spacer(modifier = Modifier.height(20.dp))

        PermissionHeader()

        Spacer(modifier = Modifier.height(12.dp))

        PermissionExplanation()

        Spacer(modifier = Modifier.height(24.dp))

        // 2-step permissions checklist card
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                onGrantClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    onGrantUsageAccessClick()
                },
            )

            HorizontalDivider(color = ThinkFirstGreenSoft.copy(alpha = 0.12f))

            PermissionRequirementRow(
                title = stringResource(R.string.permission_overlay_title),
                subtitle = stringResource(R.string.permission_overlay_subtitle),
                isGranted = hasOverlayAccess,
                onGrantClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    onGrantOverlayAccessClick()
                },
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        val nextButtonText = if (!hasUsageAccess) {
            stringResource(R.string.permission_next_usage)
        } else {
            stringResource(R.string.permission_next_overlay)
        }
        val nextAction = if (!hasUsageAccess) {
            onGrantUsageAccessClick
        } else {
            onGrantOverlayAccessClick
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(primaryShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            ThinkFirstGreen,
                            ThinkFirstGreenSoft,
                        )
                    )
                ),
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    nextAction()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = primaryShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.Black,
                ),
                contentPadding = PaddingValues(0.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                ),
            ) {
                Text(
                    text = nextButtonText.uppercase(),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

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
    onGrantClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                color = ThinkFirstTextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }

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
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ThinkFirstGreen),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.permission_granted),
                    color = ThinkFirstGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        } else {
            OutlinedButton(
                onClick = onGrantClick,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ThinkFirstGreen),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = ThinkFirstGreen,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.permission_grant),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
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

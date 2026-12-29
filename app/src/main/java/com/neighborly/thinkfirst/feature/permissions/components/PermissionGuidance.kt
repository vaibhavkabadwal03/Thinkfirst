package com.neighborly.thinkfirst.feature.permissions.components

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreen
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreenDark
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreenSoft
import com.neighborly.thinkfirst.ui.theme.ThinkFirstSurface
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextMuted
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextSecondary

@Composable
fun PermissionGuidance(
    onEnableAccessibilityClick: () -> Unit,
    isXiaomiOrHyperOs: Boolean = false,
    isHyperOs: Boolean = false,
    isSideloadedRestricted: Boolean = false,
    onOpenAppInfoClick: () -> Unit = {},
    onBackPress: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(28.dp)
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (onBackPress != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBackPress) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.navigate_back),
                        tint = Color.White,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (isXiaomiOrHyperOs) {
                HyperOsGuidanceContent(isHyperOs = isHyperOs)
            } else {
                StockAndroidGuidanceContent()
            }

            if (isSideloadedRestricted) {
                RestrictedSettingsHelperCard(
                    onOpenAppInfoClick = onOpenAppInfoClick,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = shape,
                    ambientColor = ThinkFirstGreen.copy(alpha = 0.35f),
                    spotColor = ThinkFirstGreen.copy(alpha = 0.55f),
                )
                .clip(shape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            ThinkFirstGreen,
                            ThinkFirstGreenSoft,
                        )
                    )
                )
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                    onEnableAccessibilityClick()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.Black,
                ),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = stringResource(
                        if (isXiaomiOrHyperOs) {
                            R.string.open_accessibility_settings
                        } else {
                            R.string.continue_button
                        }
                    ).uppercase(),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun StockAndroidGuidanceContent() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = ThinkFirstGreen,
                shape = RoundedCornerShape(12.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            modifier = Modifier.fillMaxWidth(),
            painter = painterResource(R.drawable.guidance_screen),
            contentDescription = "Accessibility guiding screen",
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun HyperOsGuidanceContent(isHyperOs: Boolean) {
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ThinkFirstSurface)
            .border(
                width = 1.dp,
                color = ThinkFirstGreen.copy(alpha = 0.45f),
                shape = cardShape,
            )
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(ThinkFirstGreen.copy(alpha = 0.14f))
                .border(
                    width = 1.dp,
                    color = ThinkFirstGreen.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(
                    if (isHyperOs) R.string.hyperos_guide_badge else R.string.miui_guide_badge
                ).uppercase(),
                color = ThinkFirstGreenSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }

        Text(
            text = stringResource(R.string.hyperos_guide_title),
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )

        HyperOsStepItem(
            stepNumber = "1",
            title = stringResource(R.string.hyperos_step1_title),
            description = stringResource(R.string.hyperos_step1_desc),
        )

        HorizontalDivider(color = ThinkFirstGreenSoft.copy(alpha = 0.12f))

        HyperOsStepItem(
            stepNumber = "2",
            title = stringResource(R.string.hyperos_step2_title),
            description = stringResource(R.string.hyperos_step2_desc),
        )

        HorizontalDivider(color = ThinkFirstGreenSoft.copy(alpha = 0.12f))

        HyperOsStepItem(
            stepNumber = "3",
            title = stringResource(R.string.hyperos_step3_title),
            description = stringResource(R.string.hyperos_step3_desc),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ThinkFirstGreen.copy(alpha = 0.08f))
                .border(
                    width = 1.dp,
                    color = ThinkFirstGreenDark.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.thinkfirst_shield_lock_android),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.hyperos_offline_reassurance),
                color = ThinkFirstGreenSoft,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun HyperOsStepItem(
    stepNumber: String,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(ThinkFirstGreen),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepNumber,
                color = Color.Black,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = description,
                color = ThinkFirstTextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun RestrictedSettingsHelperCard(
    onOpenAppInfoClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ThinkFirstSurface)
            .border(
                width = 1.dp,
                color = ThinkFirstTextMuted.copy(alpha = 0.45f),
                shape = shape,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.restricted_settings_title),
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.restricted_settings_desc),
            color = ThinkFirstTextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        OutlinedButton(
            onClick = onOpenAppInfoClick,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, ThinkFirstGreen.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = ThinkFirstGreen,
            ),
        ) {
            Text(
                text = stringResource(R.string.open_app_info),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
        }
    }
}

@Preview(
    name = "HyperOS Guidance",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun HyperOsPermissionGuidancePreview() {
    PermissionGuidance(
        isXiaomiOrHyperOs = true,
        isHyperOs = true,
        isSideloadedRestricted = true,
        onBackPress = {},
        onOpenAppInfoClick = {},
        onEnableAccessibilityClick = {},
    )
}

@Preview(
    name = "Stock Android Guidance",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun PermissionGuidancePreview() {
    PermissionGuidance(
        isXiaomiOrHyperOs = false,
        onEnableAccessibilityClick = {},
    )
}

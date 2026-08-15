package com.neighborly.thinkfirst.feature.permissions

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.feature.permissions.components.EnableAccessibilityButton
import com.neighborly.thinkfirst.feature.permissions.components.PermissionExplanation
import com.neighborly.thinkfirst.feature.permissions.components.PermissionHeader
import com.neighborly.thinkfirst.feature.permissions.components.PermissionStepsCard
import com.neighborly.thinkfirst.feature.permissions.components.ThinkFirstLogo
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreenDark
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextMuted

@Composable
fun PermissionsScreen(
    onEnableAccessibilityClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(
                WindowInsets.statusBars
            )
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {

        Spacer(modifier = Modifier.height(30.dp))

        ThinkFirstLogo()
        PermissionHeader()
        PermissionExplanation()

        Column(
            modifier = Modifier.padding(
                start = 30.dp,
                end = 30.dp,
                top = 20.dp
            )
        ) {
            PermissionStepsCard()

            Spacer(modifier = Modifier.height(30.dp))

            EnableAccessibilityButton(
                onClick = onEnableAccessibilityClick
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ){
            Image(
                painter = painterResource(id = R.drawable.thinkfirst_shield_lock_android),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.width(7.dp))

            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy((-5).dp)
            ) {
                Text(
                    text = stringResource(R.string.privacy_statement1),
                    color = ThinkFirstGreenDark,
                    fontSize = 16.sp
                )
                Text(
                    text = stringResource(R.string.privacy_statement2),
                    color = ThinkFirstTextMuted,
                    fontSize = 14.sp,
                    lineHeight = 25.sp
                )
            }
        }


    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF000000
)
@Composable
private fun PermissionsScreenPreview() {
    PermissionsScreen(
        onEnableAccessibilityClick = {}
    )
}
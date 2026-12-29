package com.neighborly.thinkfirst.feature.appselection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neighborly.thinkfirst.R
import com.neighborly.thinkfirst.components.AppFilterSegmentedControl
import com.neighborly.thinkfirst.components.AppSearchBar
import com.neighborly.thinkfirst.components.AppSelectionRow
import com.neighborly.thinkfirst.components.AppTopBar
import com.neighborly.thinkfirst.ui.theme.ThinkFirstGreen
import com.neighborly.thinkfirst.ui.theme.ThinkFirstTextSecondary

@Composable
fun AppSelectionContent(
    state: AppSelectionUiState,
    onAppSelectionChanged: (String, Boolean) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onAppFilterChanged: (AppFilter) -> Unit,
    onBackPress: () -> Unit,
    isOnboarding: Boolean = false,
    onContinueClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 12.dp)
    ) {
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.loading_your_apps),
                        color = MaterialTheme.colorScheme.primary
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
                    vertical = 8.dp
                )
            )
            AppSearchBar(state, onSearchQueryChanged)

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(
                    state.apps,
                    key = { it.packageName }) { app ->
                    AppSelectionRow(
                        app = app,
                        isSelected = app.packageName in state.selectedPackages,
                        onSelectionChanged = { selected ->
                            onAppSelectionChanged(
                                app.packageName,
                                selected
                            )
                        }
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
}

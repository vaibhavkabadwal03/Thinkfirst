package com.neighborly.thinkfirst.feature.dashboard

import DashboardContent
import androidx.compose.runtime.Composable

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onManageAppsClick: () -> Unit
) {

    DashboardContent(uiState,onManageAppsClick)
    /*Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Monitoring: ${
                if (uiState.monitoringEnabled)
                    "ON"
                else
                    "OFF"
            }",
            color = MaterialTheme.colorScheme.primary

        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Restricted Apps: ${uiState.restrictedApps}",
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = { onManageAppsClick() }
        ) {
            Text("Manage Apps")
        }

    }*/
}
package com.smartjoy.app.danger

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.rememberCameraPositionState
import com.smartjoy.app.navigation.DefaultParkCenter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DangerZoneScreen(
    onNavigateBack: () -> Unit,
    viewModel: DangerZoneViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) viewModel.startMonitoring()
    }

    LaunchedEffect(Unit) {
        if (hasPermission) {
            viewModel.startMonitoring()
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopMonitoring() }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DefaultParkCenter, 17f)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Danger Zone Alerts") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            uiState.activeAlert?.let { zone ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "⚠ You are inside the ${zone.name} danger zone!",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = hasPermission)
                ) {
                    uiState.zoneStatuses.forEach { status ->
                        Circle(
                            center = status.zone.center,
                            radius = status.zone.radiusMeters,
                            strokeColor = riskColor(status.level),
                            fillColor = riskColor(status.level).copy(alpha = 0.25f),
                            strokeWidth = 3f
                        )
                    }
                }
            }

            if (!hasPermission) {
                Text(
                    text = "Location permission is needed to monitor danger zones.",
                    modifier = Modifier.padding(16.dp)
                )
            }

            Row(modifier = Modifier.padding(16.dp)) {
                Button(onClick = {
                    when {
                        !hasPermission -> permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        uiState.isMonitoring -> viewModel.stopMonitoring()
                        else -> viewModel.startMonitoring()
                    }
                }) {
                    Text(if (uiState.isMonitoring) "Stop Monitoring" else "Start Monitoring")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                items(uiState.zoneStatuses, key = { it.zone.id }) { status ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = status.zone.name, style = MaterialTheme.typography.titleSmall)
                            Text(text = status.zone.description, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text(
                                text = riskLabel(status),
                                color = riskColor(status.level),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun riskColor(level: ProximityRisk): Color = when (level) {
    ProximityRisk.SAFE -> MaterialTheme.colorScheme.primary
    ProximityRisk.APPROACHING -> Color(0xFFFFA000)
    ProximityRisk.INSIDE -> MaterialTheme.colorScheme.error
}

private fun riskLabel(status: ZoneStatus): String {
    val distanceText = if (status.distanceMeters.isNaN()) {
        "distance unknown"
    } else {
        "${status.distanceMeters.toInt()} m away"
    }
    return when (status.level) {
        ProximityRisk.INSIDE -> "Inside danger zone"
        ProximityRisk.APPROACHING -> "Approaching — $distanceText"
        ProximityRisk.SAFE -> "Safe — $distanceText"
    }
}

package com.smartjoy.app.tracking

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

private fun requiredPermissions(): Array<String> {
    val permissions = mutableListOf<String>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        permissions += Manifest.permission.BLUETOOTH_SCAN
        permissions += Manifest.permission.BLUETOOTH_CONNECT
    } else {
        permissions += Manifest.permission.ACCESS_FINE_LOCATION
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissions += Manifest.permission.POST_NOTIFICATIONS
    }
    return permissions.toTypedArray()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildTrackingScreen(
    onNavigateBack: () -> Unit,
    viewModel: ChildTrackingViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var hasPermissions by remember {
        mutableStateOf(
            requiredPermissions().all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermissions = results.values.all { it }
        if (hasPermissions) viewModel.startScan()
    }

    LaunchedEffect(Unit) {
        if (hasPermissions) {
            viewModel.startScan()
        } else {
            permissionLauncher.launch(requiredPermissions())
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopScan() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Child Tracking") },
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
                .padding(16.dp)
        ) {
            val paired = uiState.pairedDevice
            if (paired == null) {
                PairingSection(
                    uiState = uiState,
                    hasPermissions = hasPermissions,
                    onScanRequest = {
                        if (hasPermissions) viewModel.startScan() else permissionLauncher.launch(requiredPermissions())
                    },
                    onPair = { viewModel.pairDevice(it) }
                )
            } else {
                MonitoringSection(
                    device = paired,
                    proximity = uiState.proximity,
                    isScanning = uiState.isScanning,
                    onToggleMonitoring = {
                        if (!hasPermissions) {
                            permissionLauncher.launch(requiredPermissions())
                        } else if (uiState.isScanning) {
                            viewModel.stopScan()
                        } else {
                            viewModel.startScan()
                        }
                    },
                    onUnpair = { viewModel.unpairDevice() }
                )
            }

            uiState.errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PairingSection(
    uiState: TrackingUiState,
    hasPermissions: Boolean,
    onScanRequest: () -> Unit,
    onPair: (BleDevice) -> Unit
) {
    Text(
        text = "No wearable paired yet. Scan for nearby BLE devices and select your child's wearable.",
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(modifier = Modifier.padding(6.dp))
    Button(onClick = onScanRequest) {
        Text(if (uiState.isScanning) "Scanning..." else "Scan for Devices")
    }
    Spacer(modifier = Modifier.padding(6.dp))
    if (uiState.isScanning) {
        CircularProgressIndicator(modifier = Modifier.padding(bottom = 8.dp))
    }
    if (!hasPermissions) {
        Text(
            text = "Bluetooth permission is required to scan for the wearable.",
            style = MaterialTheme.typography.bodySmall
        )
    }
    LazyColumn {
        items(uiState.nearbyDevices, key = { it.address }) { device ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = device.name, style = MaterialTheme.typography.titleSmall)
                        Text(text = device.address, style = MaterialTheme.typography.bodySmall)
                        Text(text = "Signal: ${device.rssi} dBm", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onPair(device) }) {
                        Text("Pair")
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitoringSection(
    device: BleDevice,
    proximity: ProximityLevel,
    isScanning: Boolean,
    onToggleMonitoring: () -> Unit,
    onUnpair: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = device.name, style = MaterialTheme.typography.titleLarge)
            Text(text = device.address, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.padding(6.dp))
            Text(
                text = proximity.label,
                style = MaterialTheme.typography.headlineSmall,
                color = proximityColor(proximity)
            )
            Text(text = "Signal: ${formatRssi(device.rssi)}", style = MaterialTheme.typography.bodySmall)
        }
    }
    Spacer(modifier = Modifier.padding(8.dp))
    Row {
        Button(onClick = onToggleMonitoring) {
            Text(if (isScanning) "Stop Monitoring" else "Start Monitoring")
        }
        Spacer(modifier = Modifier.padding(6.dp))
        OutlinedButton(onClick = onUnpair) {
            Text("Unpair")
        }
    }
}

@Composable
private fun proximityColor(level: ProximityLevel): Color = when (level) {
    ProximityLevel.NEAR, ProximityLevel.SAFE -> MaterialTheme.colorScheme.primary
    ProximityLevel.FAR, ProximityLevel.OUT_OF_RANGE -> MaterialTheme.colorScheme.error
}

private fun formatRssi(rssi: Int): String =
    if (rssi == ChildTrackingViewModel.UNKNOWN_RSSI) "not seen yet" else "$rssi dBm"

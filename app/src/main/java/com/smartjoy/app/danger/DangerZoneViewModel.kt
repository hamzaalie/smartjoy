package com.smartjoy.app.danger

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DangerZoneUiState(
    val isMonitoring: Boolean = false,
    val currentLocation: LatLng? = null,
    val zoneStatuses: List<ZoneStatus> = dangerZones.map { ZoneStatus(it, Float.NaN, ProximityRisk.SAFE) },
    val activeAlert: DangerZone? = null
)

class DangerZoneViewModel(application: Application) : AndroidViewModel(application) {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)

    private val _uiState = MutableStateFlow(DangerZoneUiState())
    val uiState: StateFlow<DangerZoneUiState> = _uiState.asStateFlow()

    private var insideZoneIds = setOf<String>()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { onNewLocation(it) }
        }
    }

    @SuppressLint("MissingPermission")
    fun startMonitoring() {
        if (_uiState.value.isMonitoring || !hasLocationPermission()) return
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL_MS).build()
        fusedLocationClient.requestLocationUpdates(request, locationCallback, getApplication<Application>().mainLooper)
        _uiState.value = _uiState.value.copy(isMonitoring = true)
    }

    fun stopMonitoring() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        _uiState.value = _uiState.value.copy(isMonitoring = false)
    }

    private fun hasLocationPermission(): Boolean {
        val context = getApplication<Application>()
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun onNewLocation(location: Location) {
        val statuses = dangerZones.map { zone ->
            val results = FloatArray(1)
            Location.distanceBetween(
                location.latitude, location.longitude,
                zone.center.latitude, zone.center.longitude,
                results
            )
            val distance = results[0]
            val level = when {
                distance <= zone.radiusMeters -> ProximityRisk.INSIDE
                distance <= zone.radiusMeters * APPROACH_MULTIPLIER -> ProximityRisk.APPROACHING
                else -> ProximityRisk.SAFE
            }
            ZoneStatus(zone, distance, level)
        }

        val nowInside = statuses.filter { it.level == ProximityRisk.INSIDE }.map { it.zone.id }.toSet()
        val justEntered = nowInside - insideZoneIds
        insideZoneIds = nowInside

        statuses.firstOrNull { it.zone.id in justEntered }?.let { entered ->
            DangerZoneNotificationHelper.showDangerAlert(getApplication(), entered.zone.name)
        }

        _uiState.value = _uiState.value.copy(
            currentLocation = LatLng(location.latitude, location.longitude),
            zoneStatuses = statuses,
            activeAlert = statuses.firstOrNull { it.level == ProximityRisk.INSIDE }?.zone
        )
    }

    override fun onCleared() {
        super.onCleared()
        stopMonitoring()
    }

    companion object {
        private const val UPDATE_INTERVAL_MS = 3000L
        private const val APPROACH_MULTIPLIER = 2.0
    }
}

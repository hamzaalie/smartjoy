package com.smartjoy.app.tracking

data class BleDevice(
    val name: String,
    val address: String,
    val rssi: Int
)

enum class ProximityLevel(val label: String) {
    NEAR("Near"),
    SAFE("Safe Distance"),
    FAR("Getting Far"),
    OUT_OF_RANGE("Out of Range")
}

/**
 * BLE RSSI is a very rough distance proxy (affected by obstacles, device orientation, etc.),
 * but it's the standard low-cost approach for consumer proximity wearables.
 */
fun rssiToProximity(rssi: Int?): ProximityLevel = when {
    rssi == null -> ProximityLevel.OUT_OF_RANGE
    rssi >= -60 -> ProximityLevel.NEAR
    rssi >= -75 -> ProximityLevel.SAFE
    rssi >= -90 -> ProximityLevel.FAR
    else -> ProximityLevel.OUT_OF_RANGE
}

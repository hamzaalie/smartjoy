package com.smartjoy.app.danger

import com.google.android.gms.maps.model.LatLng

data class DangerZone(
    val id: String,
    val name: String,
    val description: String,
    val center: LatLng,
    val radiusMeters: Double
)

enum class ProximityRisk { SAFE, APPROACHING, INSIDE }

data class ZoneStatus(
    val zone: DangerZone,
    val distanceMeters: Float,
    val level: ProximityRisk
)

/**
 * Buffer zones around restricted/animal-enclosure areas. Coordinates intentionally match the
 * corresponding entries in navigation.Attraction.kt (same lion enclosure, same elephant house) —
 * swap both together for real park coordinates.
 */
val dangerZones = listOf(
    DangerZone(
        id = "lion_enclosure_zone",
        name = "Lion Enclosure",
        description = "Restricted buffer zone around the lion habitat.",
        center = LatLng(33.6844, 73.0479),
        radiusMeters = 25.0
    ),
    DangerZone(
        id = "elephant_house_zone",
        name = "Elephant House",
        description = "Restricted buffer zone around the elephant habitat.",
        center = LatLng(33.6850, 73.0485),
        radiusMeters = 20.0
    )
)

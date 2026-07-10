package com.smartjoy.app.navigation

import com.google.android.gms.maps.model.LatLng

enum class AttractionCategory {
    ANIMAL_ENCLOSURE,
    FACILITY,
    ENTRANCE
}

data class Attraction(
    val id: String,
    val name: String,
    val description: String,
    val category: AttractionCategory,
    val location: LatLng
)

val DefaultParkCenter = LatLng(33.6844, 73.0479)

val sampleAttractions = listOf(
    Attraction(
        id = "main_entrance",
        name = "Main Entrance",
        description = "Park entrance and ticket counter.",
        category = AttractionCategory.ENTRANCE,
        location = LatLng(33.6838, 73.0470)
    ),
    Attraction(
        id = "lion_enclosure",
        name = "Lion Enclosure",
        description = "Home to the park's African lions.",
        category = AttractionCategory.ANIMAL_ENCLOSURE,
        location = LatLng(33.6844, 73.0479)
    ),
    Attraction(
        id = "elephant_house",
        name = "Elephant House",
        description = "See the resident elephants up close.",
        category = AttractionCategory.ANIMAL_ENCLOSURE,
        location = LatLng(33.6850, 73.0485)
    ),
    Attraction(
        id = "food_court",
        name = "Food Court",
        description = "Snacks, drinks, and seating area.",
        category = AttractionCategory.FACILITY,
        location = LatLng(33.6846, 73.0490)
    ),
    Attraction(
        id = "restrooms",
        name = "Restrooms",
        description = "Public restroom facilities.",
        category = AttractionCategory.FACILITY,
        location = LatLng(33.6841, 73.0476)
    )
)

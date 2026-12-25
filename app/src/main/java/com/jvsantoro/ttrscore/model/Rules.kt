package com.jvsantoro.ttrscore.model

import kotlinx.serialization.Serializable

/** Route Scoring Table from the rulebook: route length (trains) -> points. */
private val BASE_ROUTES = mapOf(1 to 1, 2 to 2, 3 to 4, 4 to 7, 5 to 10, 6 to 15)

/**
 * Each map / ticket variant is pure data, so adding a new map means adding an entry here.
 */
@Serializable
enum class MapVariant(
    val label: String,
    val description: String,
    val routePoints: Map<Int, Int>,
    val startingTrains: Int = 45,
    val longestPathBonus: Int = 10,
    val globetrotterBonus: Int = 0,
    val stationsPerPlayer: Int = 0,
    val pointsPerStation: Int = 0,
) {
    USA(
        label = "USA",
        description = "Base game · 10-point Longest Path bonus",
        routePoints = BASE_ROUTES,
    ),
    EUROPE(
        label = "Europe",
        description = "Unused stations +4 each · 10-point European Express",
        routePoints = BASE_ROUTES + (8 to 21),
        stationsPerPlayer = 3,
        pointsPerStation = 4,
    ),
    USA_1910(
        label = "USA · 1910 tickets",
        description = "15-point Globetrotter instead of Longest Path",
        routePoints = BASE_ROUTES,
        longestPathBonus = 0,
        globetrotterBonus = 15,
    ),
    USA_MEGA(
        label = "USA · Mega game",
        description = "Both Longest Path (10) and Globetrotter (15)",
        routePoints = BASE_ROUTES,
        globetrotterBonus = 15,
    );

    val longestPathName: String
        get() = if (this == EUROPE) "European Express" else "Longest Path"
}

@Serializable
enum class TrainColor(val label: String, val argb: Long) {
    RED("Red", 0xFFB3261E),
    BLUE("Blue", 0xFF1F5FA8),
    GREEN("Green", 0xFF2E7D4F),
    YELLOW("Yellow", 0xFFD4A017),
    BLACK("Black", 0xFF3B3B3B),
}

/** A player whose train stock drops to this many or fewer triggers the final round. */
const val FINAL_ROUND_TRAINS = 2

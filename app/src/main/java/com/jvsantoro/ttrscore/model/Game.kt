package com.jvsantoro.ttrscore.model

import kotlinx.serialization.Serializable
import java.text.DateFormat
import java.util.Date

@Serializable
data class Player(val id: Int, val name: String, val color: TrainColor)

@Serializable
data class Ticket(val points: Int, val completed: Boolean)

@Serializable
data class RouteEvent(val playerId: Int, val length: Int, val points: Int)

/**
 * A whole game. Scores are always derived from the event log (routes) and the
 * end-game entries, never stored as a running total, so undo is trivial.
 */
@Serializable
data class Game(
    val id: Long,
    val startedAt: Long,
    val variant: MapVariant,
    val players: List<Player>,
    val routes: List<RouteEvent> = emptyList(),
    val tickets: Map<Int, List<Ticket>> = emptyMap(),
    val longestPathIds: Set<Int> = emptySet(),
    val unusedStations: Map<Int, Int> = emptyMap(),
    val finishedAt: Long? = null,
) {
    fun player(id: Int): Player = players.first { it.id == id }

    fun trainsLeft(playerId: Int): Int =
        variant.startingTrains - routes.filter { it.playerId == playerId }.sumOf { it.length }

    fun routePoints(playerId: Int): Int =
        routes.filter { it.playerId == playerId }.sumOf { it.points }

    fun routeCount(playerId: Int): Int = routes.count { it.playerId == playerId }

    val finalRound: Boolean
        get() = players.any { trainsLeft(it.id) <= FINAL_ROUND_TRAINS }

    fun stationsLeft(playerId: Int): Int =
        (unusedStations[playerId] ?: variant.stationsPerPlayer).coerceIn(0, variant.stationsPerPlayer)
}

data class PlayerScore(
    val player: Player,
    val routePoints: Int,
    val ticketsGained: Int,
    val ticketsLost: Int,
    val ticketsCompleted: Int,
    val ticketsMissed: Int,
    val longestPathBonus: Int,
    val globetrotterBonus: Int,
    val stationPoints: Int,
    val hasLongestPath: Boolean,
) {
    val total: Int
        get() = routePoints + ticketsGained - ticketsLost + longestPathBonus + globetrotterBonus + stationPoints
}

data class Standing(val place: Int, val score: PlayerScore)

fun Game.scores(): List<PlayerScore> {
    val completedCounts = players.associate { p -> p.id to tickets[p.id].orEmpty().count { it.completed } }
    val maxCompleted = completedCounts.values.maxOrNull() ?: 0

    return players.map { p ->
        val t = tickets[p.id].orEmpty()
        val hasLongest = variant.longestPathBonus > 0 && p.id in longestPathIds
        // Ties for most completed tickets all receive the Globetrotter bonus.
        val isGlobetrotter = variant.globetrotterBonus > 0 && maxCompleted > 0 &&
            completedCounts[p.id] == maxCompleted
        PlayerScore(
            player = p,
            routePoints = routePoints(p.id),
            ticketsGained = t.filter { it.completed }.sumOf { it.points },
            ticketsLost = t.filterNot { it.completed }.sumOf { it.points },
            ticketsCompleted = t.count { it.completed },
            ticketsMissed = t.count { !it.completed },
            longestPathBonus = if (hasLongest) variant.longestPathBonus else 0,
            globetrotterBonus = if (isGlobetrotter) variant.globetrotterBonus else 0,
            stationPoints = if (variant.stationsPerPlayer > 0) stationsLeft(p.id) * variant.pointsPerStation else 0,
            hasLongestPath = hasLongest,
        )
    }
}

/** Rulebook tiebreaks: most points, then most completed tickets, then the Longest Path holder. */
private val rankOrder: Comparator<PlayerScore> =
    compareByDescending<PlayerScore> { it.total }
        .thenByDescending { it.ticketsCompleted }
        .thenByDescending { it.hasLongestPath }

fun Game.standings(): List<Standing> {
    val sorted = scores().sortedWith(rankOrder)
    val out = mutableListOf<Standing>()
    sorted.forEachIndexed { i, s ->
        val place = if (i > 0 && rankOrder.compare(sorted[i - 1], s) == 0) out[i - 1].place else i + 1
        out += Standing(place, s)
    }
    return out
}

/** True when first place was decided by a tiebreak rather than points. */
fun List<Standing>.wonOnTiebreak(): Boolean =
    size > 1 && this[0].score.total == this[1].score.total && this[0].place != this[1].place

fun Game.summaryText(): String {
    val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(finishedAt ?: startedAt))
    val lines = standings().joinToString("\n") { st ->
        val s = st.score
        "${st.place}. ${s.player.name} — ${s.total} pts"
    }
    return "Ticket to Ride (${variant.label}) · $date\n$lines"
}

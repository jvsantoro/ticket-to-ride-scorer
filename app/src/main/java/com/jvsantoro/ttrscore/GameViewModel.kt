package com.jvsantoro.ttrscore

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.MapVariant
import com.jvsantoro.ttrscore.model.Player
import com.jvsantoro.ttrscore.model.RouteEvent
import com.jvsantoro.ttrscore.model.Storage
import com.jvsantoro.ttrscore.model.Ticket
import com.jvsantoro.ttrscore.model.TrainColor

enum class Screen { SETUP, SCOREBOARD, END_GAME, RESULTS, HISTORY }

data class SetupPlayer(val name: String, val color: TrainColor)

/** The latest scoring action, shown on a ticket stub: text plus the point change. */
data class ActionNote(val text: String, val points: String)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val storage = Storage(app.filesDir)

    /** The game being played (or just finished). Finished games live in history. */
    var game by mutableStateOf(storage.loadCurrent()?.takeIf { it.finishedAt == null })
        private set
    var history by mutableStateOf(storage.loadHistory())
        private set
    var screen by mutableStateOf(Screen.SETUP)
        private set
    /** A past game opened from History (read-only results view). */
    var viewing by mutableStateOf<Game?>(null)
        private set
    var lastAction by mutableStateOf<ActionNote?>(null)
        private set
    /** Set when a claim starts the final round; the scoreboard plays the whistle and clears it. */
    var pendingWhistle by mutableStateOf(false)
        private set

    fun whistlePlayed() {
        pendingWhistle = false
    }

    val hasGameInProgress: Boolean get() = game?.finishedAt == null && game != null

    // ---- Setup ----

    fun defaultVariant(): MapVariant = history.firstOrNull()?.variant ?: MapVariant.USA

    fun defaultSetupPlayers(): List<SetupPlayer> =
        history.firstOrNull()?.players?.map { SetupPlayer(it.name, it.color) }
            ?: listOf(SetupPlayer("", TrainColor.RED), SetupPlayer("", TrainColor.BLUE))

    fun startGame(variant: MapVariant, players: List<SetupPlayer>) {
        val now = System.currentTimeMillis()
        val g = Game(
            id = now,
            startedAt = now,
            variant = variant,
            players = players.mapIndexed { i, p ->
                Player(i, p.name.trim().ifBlank { "Player ${i + 1}" }, p.color)
            },
        )
        lastAction = null
        save(g)
        screen = Screen.SCOREBOARD
    }

    fun resume() {
        if (hasGameInProgress) screen = Screen.SCOREBOARD
    }

    fun discardGame() {
        game = null
        storage.saveCurrent(null)
        lastAction = null
    }

    // ---- During the game ----

    fun claimRoute(playerId: Int, length: Int) {
        val g = game ?: return
        val points = g.variant.routePoints[length] ?: return
        if (g.trainsLeft(playerId) < length) return
        val updated = g.copy(routes = g.routes + RouteEvent(playerId, length, points))
        if (!g.finalRound && updated.finalRound) pendingWhistle = true
        save(updated)
        lastAction = ActionNote("${g.player(playerId).name} claimed a $length-train route", "+$points")
    }

    fun undo() {
        val g = game ?: return
        val last = g.routes.lastOrNull() ?: return
        save(g.copy(routes = g.routes.dropLast(1)))
        lastAction = ActionNote("Undid ${g.player(last.playerId).name}'s ${last.length}-train route", "−${last.points}")
    }

    /** Removes one specific claimed route; [index] is its position in [Game.routes]. */
    fun removeRoute(index: Int) {
        val g = game ?: return
        val route = g.routes.getOrNull(index) ?: return
        save(g.copy(routes = g.routes.filterIndexed { i, _ -> i != index }))
        lastAction = ActionNote("Removed ${g.player(route.playerId).name}'s ${route.length}-train route", "−${route.points}")
    }

    fun goToEndGame() {
        if (game != null) screen = Screen.END_GAME
    }

    // ---- End-game entry ----

    fun addTicket(playerId: Int, points: Int, completed: Boolean) {
        val g = game ?: return
        val list = g.tickets[playerId].orEmpty() + Ticket(points, completed)
        save(g.copy(tickets = g.tickets + (playerId to list)))
    }

    fun removeTicket(playerId: Int, index: Int) {
        val g = game ?: return
        val list = g.tickets[playerId].orEmpty().filterIndexed { i, _ -> i != index }
        save(g.copy(tickets = g.tickets + (playerId to list)))
    }

    fun toggleLongestPath(playerId: Int) {
        val g = game ?: return
        val ids = if (playerId in g.longestPathIds) g.longestPathIds - playerId else g.longestPathIds + playerId
        save(g.copy(longestPathIds = ids))
    }

    fun setStations(playerId: Int, count: Int) {
        val g = game ?: return
        val n = count.coerceIn(0, g.variant.stationsPerPlayer)
        save(g.copy(unusedStations = g.unusedStations + (playerId to n)))
    }

    fun finish() {
        val g = game ?: return
        val done = g.copy(finishedAt = g.finishedAt ?: System.currentTimeMillis())
        game = done
        history = listOf(done) + history.filter { it.id != done.id }
        storage.saveHistory(history)
        storage.saveCurrent(null)
        viewing = null
        screen = Screen.RESULTS
    }

    fun newGame() {
        discardGame()
        viewing = null
        screen = Screen.SETUP
    }

    // ---- History ----

    fun openHistory() {
        screen = Screen.HISTORY
    }

    fun viewGame(g: Game) {
        viewing = g
        screen = Screen.RESULTS
    }

    fun deleteFromHistory(id: Long) {
        history = history.filter { it.id != id }
        storage.saveHistory(history)
    }

    /** System back / top-bar back. */
    fun back() {
        screen = when (screen) {
            Screen.SETUP -> Screen.SETUP
            Screen.SCOREBOARD -> Screen.SETUP
            Screen.END_GAME -> if (game?.finishedAt != null) Screen.RESULTS else Screen.SCOREBOARD
            Screen.RESULTS -> if (viewing != null) {
                viewing = null; Screen.HISTORY
            } else {
                Screen.END_GAME
            }
            Screen.HISTORY -> Screen.SETUP
        }
    }

    private fun save(g: Game) {
        game = g
        // A finished game being edited is re-saved to history when "See final scores" is tapped.
        if (g.finishedAt == null) storage.saveCurrent(g)
    }
}

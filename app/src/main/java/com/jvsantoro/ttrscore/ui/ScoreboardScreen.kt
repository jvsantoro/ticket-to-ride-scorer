package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.model.FINAL_ROUND_TRAINS
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.Player

@Composable
fun ScoreboardScreen(vm: GameViewModel) {
    val game = vm.game ?: return
    val rail = Rail.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    KeepScreenOn()

    // Whistle once when a claim starts the final round.
    LaunchedEffect(vm.pendingWhistle) {
        if (vm.pendingWhistle) {
            playWhistle(context)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            // Bring the "Final round!" banner at the top into view. This runs in the
            // screen's own scope: clearing the flag below restarts this effect, which
            // would cancel a scroll started inside it.
            scope.launch {
                delay(150)
                listState.animateScrollToItem(0)
            }
            vm.whistlePlayed()
        }
    }

    RailScreen(
        title = game.variant.label,
        subtitle = "Ticket to Ride Scorer",
        onBack = vm::back,
        actions = { HeaderPillButton("Undo", vm::undo, enabled = game.routes.isNotEmpty()) },
        bottomBar = { RailBottomButton("End game · score tickets", vm::goToEndGame) },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (game.finalRound) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        border = BorderStroke(2.dp, rail.brass),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Eyebrow("Last call")
                            Text("Final round!", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Someone is down to $FINAL_ROUND_TRAINS or fewer trains. " +
                                    "Every player, including them, gets one last turn.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            vm.lastAction?.let { note ->
                item {
                    TicketStub(
                        label = note.text,
                        value = note.points,
                        container = rail.stubDark,
                        contentColor = rail.onStubDark,
                        valueColor = rail.stubAccent,
                        fillWidth = true,
                    )
                }
            }
            items(game.players, key = { it.id }) { p ->
                PlayerScoreCard(
                    game, p,
                    onClaim = { len ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        vm.claimRoute(p.id, len)
                    },
                    onRemove = { index -> vm.removeRoute(index) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerScoreCard(game: Game, player: Player, onClaim: (Int) -> Unit, onRemove: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val trains = game.trainsLeft(player.id)
    var showRoutes by rememberSaveable(player.id) { mutableStateOf(false) }
    // Keep each route's position in the full log so the right one is removed.
    val claimed = game.routes.withIndex().filter { it.value.playerId == player.id }

    Box {
    PlayerCard(color = player.color.color) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrainCarBadge(player.color)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(player.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "$trains trains left · ${claimed.size} routes",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (trains <= FINAL_ROUND_TRAINS) scheme.error else scheme.onSurfaceVariant,
                    )
                }
                ScoreText(game.routePoints(player.id))
            }
            Spacer(Modifier.size(12.dp))

            // Route buttons, three to a row.
            val lengths = game.variant.routePoints.toSortedMap().toList()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lengths.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (length, points) ->
                            RouteButton(
                                length = length,
                                points = points,
                                color = player.color.color,
                                enabled = trains >= length,
                                onClick = { onClaim(length) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            if (claimed.isNotEmpty()) {
                TextButton(
                    onClick = { showRoutes = !showRoutes },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text(if (showRoutes) "Hide claimed routes" else "Show claimed routes (${claimed.size})")
                }
                if (showRoutes) {
                    Text(
                        "In the order claimed. Tap a route to remove it.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        claimed.forEach { (index, route) ->
                            TicketStub(
                                label = "${route.length} TRAINS",
                                value = "+${route.points}",
                                container = scheme.surfaceVariant,
                                contentColor = scheme.onSurface,
                                valueColor = scheme.primary,
                                onClick = { onRemove(index) },
                                trailing = {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove route",
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.size(8.dp))
            }
        }
    }
    // A train in the player's color runs along the top of the card for each claim.
    PassingTrain(
        trigger = claimed.size,
        cars = claimed.lastOrNull()?.value?.length ?: 1,
        color = player.color.color,
        modifier = Modifier.padding(top = 1.dp).clip(RoundedCornerShape(12.dp)),
    )
    }
}

@Composable
fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

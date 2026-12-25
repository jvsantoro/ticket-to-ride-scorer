package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.InputChip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.model.FINAL_ROUND_TRAINS
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.Player

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreboardScreen(vm: GameViewModel) {
    val game = vm.game ?: return
    KeepScreenOn()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(game.variant.label) },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = vm::undo, enabled = game.routes.isNotEmpty()) { Text("Undo") }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = vm::goToEndGame,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("End game · score tickets")
                }
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (game.finalRound) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Final round!", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Someone is down to $FINAL_ROUND_TRAINS or fewer trains. " +
                                    "Every player, including them, gets one last turn.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            vm.lastAction?.let { msg ->
                item {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(game.players, key = { it.id }) { p ->
                PlayerScoreCard(
                    game, p,
                    onClaim = { len -> vm.claimRoute(p.id, len) },
                    onRemove = { index -> vm.removeRoute(index) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun PlayerScoreCard(game: Game, player: Player, onClaim: (Int) -> Unit, onRemove: (Int) -> Unit) {
    val trains = game.trainsLeft(player.id)
    var showRoutes by rememberSaveable(player.id) { mutableStateOf(false) }
    // Keep each route's position in the full log so the right one is removed.
    val claimed = game.routes.withIndex().filter { it.value.playerId == player.id }
    OutlinedCard(
        border = BorderStroke(2.dp, player.color.color),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(player.color)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(player.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "$trains trains left · ${game.routeCount(player.id)} routes",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (trains <= FINAL_ROUND_TRAINS) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "${game.routePoints(player.id)}",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Claim a route of length:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                game.variant.routePoints.toSortedMap().forEach { (length, points) ->
                    FilledTonalButton(
                        onClick = { onClaim(length) },
                        enabled = trains >= length,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.widthIn(min = 52.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$length", style = MaterialTheme.typography.titleMedium)
                            Text("+$points", style = MaterialTheme.typography.labelSmall)
                        }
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        claimed.forEach { (index, route) ->
                            InputChip(
                                selected = false,
                                onClick = { onRemove(index) },
                                label = { Text("${route.length} trains · +${route.points}") },
                                trailingIcon = {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove route", Modifier.size(16.dp))
                                },
                            )
                        }
                    }
                }
            }
        }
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

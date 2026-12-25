package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.standings
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(vm: GameViewModel) {
    val games = vm.history
    var toDelete by remember { mutableStateOf<Game?>(null) }
    val scheme = MaterialTheme.colorScheme
    val rail = Rail.colors

    // Wins per player name across all saved games (ties count for everyone tied).
    val wins = games
        .flatMap { g -> g.standings().filter { it.place == 1 }.map { it.score.player.name } }
        .groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }

    RailScreen(title = "History", subtitle = "Past journeys", onBack = vm::back) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (games.isEmpty()) {
                item { Text("No finished games yet.", color = scheme.onSurfaceVariant) }
            } else {
                item { Eyebrow("Wins") }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        wins.forEach { (name, count) ->
                            TicketStub(
                                label = name.uppercase(),
                                value = "$count",
                                container = rail.stubDark,
                                contentColor = rail.onStubDark,
                                valueColor = rail.stubAccent,
                            )
                        }
                    }
                }
                item { Eyebrow("Games (${games.size})", Modifier.padding(top = 8.dp)) }
            }
            items(games, key = { it.id }) { g ->
                val st = g.standings()
                val winnerColor = st.first().score.player.color.color
                PlayerCard(color = winnerColor, onClick = { vm.viewGame(g) }) {
                    Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                    .format(Date(g.finishedAt ?: g.startedAt)) + " · " + g.variant.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                st.joinToString("   ") { "${it.score.player.name} ${it.score.total}" },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        IconButton(onClick = { toDelete = g }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete game", tint = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { g ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = scheme.surface,
            title = { Text("Delete this game?", style = MaterialTheme.typography.headlineSmall) },
            confirmButton = {
                TextButton(onClick = { vm.deleteFromHistory(g.id); toDelete = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.SetupPlayer
import com.jvsantoro.ttrscore.model.MapVariant
import com.jvsantoro.ttrscore.model.TrainColor

private const val MIN_PLAYERS = 2
private const val MAX_PLAYERS = 5

private fun nextColor(current: TrainColor, used: Set<TrainColor>): TrainColor {
    val all = TrainColor.entries
    var i = all.indexOf(current)
    repeat(all.size) {
        i = (i + 1) % all.size
        if (all[i] !in used) return all[i]
    }
    return current
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(vm: GameViewModel) {
    var variant by remember { mutableStateOf(vm.defaultVariant()) }
    val players = remember { vm.defaultSetupPlayers().toMutableStateList() }
    var confirmReplace by remember { mutableStateOf(false) }

    fun start() = vm.startGame(variant, players.toList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ticket to Ride Scorer") },
                actions = { TextButton(onClick = vm::openHistory) { Text("History") } },
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val current = vm.game
            if (vm.hasGameInProgress && current != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Game in progress", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${current.variant.label} · " + current.players.joinToString { it.name },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = vm::resume) { Text("Resume") }
                                TextButton(onClick = vm::discardGame) { Text("Discard") }
                            }
                        }
                    }
                }
            }

            item { SectionTitle("Map") }
            items(MapVariant.entries) { v ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(selected = v == variant, onClick = { variant = v }, role = Role.RadioButton)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = v == variant, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(v.label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            v.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { SectionTitle("Players (${players.size})") }
            item {
                Text(
                    "Tap a color dot to change a player's train color.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(players) { i, p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        val used = players.filterIndexed { j, _ -> j != i }.map { it.color }.toSet()
                        players[i] = p.copy(color = nextColor(p.color, used))
                    }) {
                        ColorDot(p.color, size = 28.dp)
                    }
                    OutlinedTextField(
                        value = p.name,
                        onValueChange = { players[i] = p.copy(name = it.take(20)) },
                        placeholder = { Text("Player ${i + 1}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    if (players.size > MIN_PLAYERS) {
                        IconButton(onClick = { players.removeAt(i) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove player")
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }
            }
            if (players.size < MAX_PLAYERS) {
                item {
                    OutlinedButton(onClick = {
                        val used = players.map { it.color }.toSet()
                        val color = TrainColor.entries.first { it !in used }
                        players.add(SetupPlayer("", color))
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add player")
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { if (vm.hasGameInProgress) confirmReplace = true else start() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text("Start game", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            title = { Text("Start a new game?") },
            text = { Text("The game in progress will be discarded.") },
            confirmButton = {
                TextButton(onClick = { confirmReplace = false; start() }) { Text("Start new") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReplace = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

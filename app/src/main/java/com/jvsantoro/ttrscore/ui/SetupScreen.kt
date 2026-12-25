package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusEvent
import kotlinx.coroutines.delay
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(vm: GameViewModel) {
    var variant by remember { mutableStateOf(vm.defaultVariant()) }
    val players = remember { vm.defaultSetupPlayers().toMutableStateList() }
    var confirmReplace by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val rail = Rail.colors

    fun start() = vm.startGame(variant, players.toList())

    RailScreen(
        title = "Ticket to Ride",
        subtitle = "Score keeper",
        actions = { HeaderPillButton("History", vm::openHistory) },
        bottomBar = {
            RailBottomButton("Start game") { if (vm.hasGameInProgress) confirmReplace = true else start() }
        },
    ) { pad ->
        LazyColumn(
            // Shrink the list above the keyboard so the name being typed stays visible.
            modifier = Modifier.padding(pad).consumeWindowInsets(pad).imePadding().fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val current = vm.game
            if (vm.hasGameInProgress && current != null) {
                item {
                    TicketStub(
                        label = "Game in progress · " + current.players.joinToString { it.name },
                        value = "Resume",
                        container = rail.stubDark,
                        contentColor = rail.onStubDark,
                        valueColor = rail.stubAccent,
                        onClick = vm::resume,
                        fillWidth = true,
                    )
                }
                item {
                    TextButton(onClick = vm::discardGame) { Text("Discard the game in progress") }
                }
            }

            item { Eyebrow("Choose your map", Modifier.padding(top = 4.dp)) }
            items(MapVariant.entries) { v ->
                val selected = v == variant
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surface,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = selected, onClick = { variant = v }, role = Role.RadioButton),
                ) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = scheme.primary),
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        Column {
                            Text(v.label, style = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize))
                            Text(v.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { Eyebrow("Passengers (${players.size})", Modifier.padding(top = 12.dp)) }
            item {
                Text(
                    "Tap a locomotive to change that player's train color.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            itemsIndexed(players) { i, p ->
                val rowInView = remember { BringIntoViewRequester() }
                var focused by remember { mutableStateOf(false) }
                LaunchedEffect(focused) {
                    if (focused) {
                        delay(350) // let the keyboard finish opening
                        rowInView.bringIntoView()
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.bringIntoViewRequester(rowInView)) {
                    IconButton(
                        onClick = {
                            val used = players.filterIndexed { j, _ -> j != i }.map { it.color }.toSet()
                            players[i] = p.copy(color = nextColor(p.color, used))
                        },
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        LocomotiveBadge(p.color, size = 40.dp)
                    }
                    OutlinedTextField(
                        value = p.name,
                        onValueChange = { players[i] = p.copy(name = it.take(20)) },
                        placeholder = { Text("Player ${i + 1}") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = scheme.primary,
                            unfocusedBorderColor = scheme.outline,
                            focusedContainerColor = scheme.surface,
                            unfocusedContainerColor = scheme.surface,
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusEvent { state -> focused = state.isFocused },
                    )
                    if (players.size > MIN_PLAYERS) {
                        IconButton(onClick = { players.removeAt(i) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove player", tint = scheme.onSurfaceVariant)
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }
            }
            if (players.size < MAX_PLAYERS) {
                item {
                    OutlinedButton(
                        onClick = {
                            val used = players.map { it.color }.toSet()
                            players.add(SetupPlayer("", TrainColor.entries.first { it !in used }))
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, scheme.primary),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add player", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            containerColor = scheme.surface,
            title = { Text("Start a new game?", style = MaterialTheme.typography.headlineSmall) },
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

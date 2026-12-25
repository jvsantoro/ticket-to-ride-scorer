package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.onFocusEvent
import kotlinx.coroutines.delay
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.PlayerScore
import com.jvsantoro.ttrscore.model.scores

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EndGameScreen(vm: GameViewModel) {
    val game = vm.game ?: return
    val scores = game.scores()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Final scoring") },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = vm::finish,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("See final scores") }
            }
        },
    ) { pad ->
        LazyColumn(
            // Shrink the list above the keyboard so nothing is hidden behind it.
            modifier = Modifier.padding(pad).consumeWindowInsets(pad).imePadding().fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Enter every destination ticket each player kept. Completed tickets add their value; " +
                        "unfinished ones subtract it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(scores, key = { it.player.id }) { score ->
                EndGamePlayerCard(game, score, vm)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun EndGamePlayerCard(game: Game, score: PlayerScore, vm: GameViewModel) {
    val p = score.player
    val v = game.variant
    var entry by rememberSaveable(p.id) { mutableStateOf("") }
    val buttonsInView = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val value = entry.toIntOrNull()?.takeIf { it > 0 }

    fun add(completed: Boolean) {
        if (value != null) {
            vm.addTicket(p.id, value, completed)
            entry = ""
        }
    }

    OutlinedCard(border = BorderStroke(2.dp, p.color.color), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(p.color)
                Spacer(Modifier.width(8.dp))
                Text(p.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("${score.total}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                "Routes ${score.routePoints} · Tickets +${score.ticketsGained} / −${score.ticketsLost}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val tickets = game.tickets[p.id].orEmpty()
            if (tickets.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tickets.forEachIndexed { i, t ->
                        InputChip(
                            selected = t.completed,
                            onClick = { vm.removeTicket(p.id, i) },
                            label = { Text(if (t.completed) "✓ +${t.points}" else "✗ −${t.points}") },
                            trailingIcon = {
                                Icon(Icons.Filled.Close, contentDescription = "Remove ticket", Modifier.size(16.dp))
                            },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = entry,
                onValueChange = { entry = it.filter(Char::isDigit).take(2) },
                label = { Text("Ticket value") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add(true) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusEvent { state -> focused = state.isFocused },
            )
            // While typing a ticket value, keep both buttons on screen above the keyboard.
            LaunchedEffect(focused, entry.isEmpty()) {
                if (focused) {
                    delay(350) // let the keyboard finish opening
                    buttonsInView.bringIntoView()
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.bringIntoViewRequester(buttonsInView),
            ) {
                FilledTonalButton(onClick = { add(true) }, enabled = value != null, modifier = Modifier.weight(1f)) {
                    Text("✓ Completed")
                }
                OutlinedButton(onClick = { add(false) }, enabled = value != null, modifier = Modifier.weight(1f)) {
                    Text("✗ Not completed")
                }
            }

            if (v.longestPathBonus > 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = score.hasLongestPath,
                            onValueChange = { vm.toggleLongestPath(p.id) },
                            role = Role.Checkbox,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = score.hasLongestPath, onCheckedChange = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${v.longestPathName} (+${v.longestPathBonus}) · tick every tied player")
                }
            }

            if (v.stationsPerPlayer > 0) {
                val left = game.stationsLeft(p.id)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Unused stations (+${v.pointsPerStation} each)", modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.setStations(p.id, left - 1) }, enabled = left > 0) { Text("−") }
                    Text("$left", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { vm.setStations(p.id, left + 1) }, enabled = left < v.stationsPerPlayer) {
                        Text("+")
                    }
                }
            }

            if (v.globetrotterBonus > 0) {
                Text(
                    if (score.globetrotterBonus > 0) "Globetrotter +${score.globetrotterBonus} (most tickets completed)"
                    else "Globetrotter: ${score.ticketsCompleted} completed",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

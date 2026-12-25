package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.PlayerScore
import com.jvsantoro.ttrscore.model.scores
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EndGameScreen(vm: GameViewModel) {
    val game = vm.game ?: return
    val scores = game.scores()
    // One player is open for entry at a time; the others shrink to a summary row.
    var openId by rememberSaveable { mutableIntStateOf(game.players.first().id) }

    RailScreen(
        title = "Final scoring",
        onBack = vm::back,
        bottomBar = { RailBottomButton("See final scores", vm::finish) },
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
                        "unfinished ones subtract it. Tap a player to open them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(scores, key = { it.player.id }) { score ->
                if (score.player.id == openId) {
                    OpenPlayerCard(game, score, vm)
                } else {
                    ClosedPlayerCard(game, score, onOpen = { openId = score.player.id })
                }
            }
        }
    }
}

@Composable
private fun ClosedPlayerCard(game: Game, score: PlayerScore, onOpen: () -> Unit) {
    val tickets = game.tickets[score.player.id].orEmpty()
    PlayerCard(color = score.player.color.color, onClick = onOpen) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LocomotiveBadge(score.player.color, size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(score.player.name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp))
                Text(
                    if (tickets.isEmpty()) "No tickets entered yet"
                    else "${tickets.size} ticket${if (tickets.size == 1) "" else "s"} entered",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScoreText(score.total, fontSize = 30)
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = "Open ${score.player.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun OpenPlayerCard(game: Game, score: PlayerScore, vm: GameViewModel) {
    val p = score.player
    val v = game.variant
    val scheme = MaterialTheme.colorScheme
    val rail = Rail.colors
    var entry by rememberSaveable(p.id) { mutableStateOf("") }
    val value = entry.toIntOrNull()?.takeIf { it > 0 }
    val buttonsInView = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }

    fun add(completed: Boolean) {
        if (value != null) {
            vm.addTicket(p.id, value, completed)
            entry = ""
        }
    }

    PlayerCard(color = p.color.color) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LocomotiveBadge(p.color)
                Spacer(Modifier.width(12.dp))
                Text(p.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                ScoreText(score.total, fontSize = 36)
            }
            Text(
                buildString {
                    append("Routes ${score.routePoints} · Tickets +${score.ticketsGained} / −${score.ticketsLost}")
                    if (score.longestPathBonus > 0) append(" · ${v.longestPathName} +${score.longestPathBonus}")
                    if (score.stationPoints > 0) append(" · Stations +${score.stationPoints}")
                    if (score.globetrotterBonus > 0) append(" · Globetrotter +${score.globetrotterBonus}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )

            val tickets = game.tickets[p.id].orEmpty()
            if (tickets.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tickets.forEachIndexed { i, t ->
                        TicketStub(
                            label = if (t.completed) "DONE" else "MISSED",
                            value = if (t.completed) "+${t.points}" else "−${t.points}",
                            container = if (t.completed) rail.done else rail.missed,
                            contentColor = rail.onHeader,
                            onClick = { vm.removeTicket(p.id, i) },
                            trailing = {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove ticket",
                                    tint = rail.onHeader.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
                Text(
                    "Tap a ticket to remove it.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = entry,
                onValueChange = { entry = it.filter(Char::isDigit).take(2) },
                label = { Text("Ticket value") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add(true) }),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outline,
                    focusedContainerColor = scheme.surface,
                    unfocusedContainerColor = scheme.surface,
                ),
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
                Button(
                    onClick = { add(true) },
                    enabled = value != null,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = rail.done, contentColor = rail.onHeader),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Completed")
                }
                OutlinedButton(
                    onClick = { add(false) },
                    enabled = value != null,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, if (value != null) scheme.primary else scheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.primary),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Not completed")
                }
            }

            if (v.longestPathBonus > 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .toggleable(
                            value = score.hasLongestPath,
                            onValueChange = { vm.toggleLongestPath(p.id) },
                            role = Role.Checkbox,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = score.hasLongestPath,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = scheme.primary),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(v.longestPathName, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        " +${v.longestPathBonus}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                    )
                    Text(
                        " · tick every tied player",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            if (v.stationsPerPlayer > 0) {
                val left = game.stationsLeft(p.id)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Unused stations (+${v.pointsPerStation} each)",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { vm.setStations(p.id, left - 1) }, enabled = left > 0) { Text("−", fontSize = 22.sp) }
                    Text("$left", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { vm.setStations(p.id, left + 1) }, enabled = left < v.stationsPerPlayer) {
                        Text("+", fontSize = 22.sp)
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

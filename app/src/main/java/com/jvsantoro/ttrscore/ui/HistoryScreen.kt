package com.jvsantoro.ttrscore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(vm: GameViewModel) {
    val games = vm.history
    var toDelete by remember { mutableStateOf<Game?>(null) }

    // Wins per player name across all saved games (ties count for everyone tied).
    val wins = games
        .flatMap { g -> g.standings().filter { it.place == 1 }.map { it.score.player.name } }
        .groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History") },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (games.isEmpty()) {
                item { Text("No finished games yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                item { SectionTitle("Wins") }
                item {
                    Text(
                        wins.joinToString(" · ") { "${it.key} ${it.value}" },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                item { SectionTitle("Games (${games.size})") }
            }
            items(games, key = { it.id }) { g ->
                val st = g.standings()
                Card(onClick = { vm.viewGame(g) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                    .format(Date(g.finishedAt ?: g.startedAt)) + " · " + g.variant.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                st.joinToString("  ") { "${it.score.player.name} ${it.score.total}" },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        IconButton(onClick = { toDelete = g }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete game")
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { g ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete this game?") },
            confirmButton = {
                TextButton(onClick = { vm.deleteFromHistory(g.id); toDelete = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

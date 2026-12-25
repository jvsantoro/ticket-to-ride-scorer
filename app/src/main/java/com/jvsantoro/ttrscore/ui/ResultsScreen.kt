package com.jvsantoro.ttrscore.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.Standing
import com.jvsantoro.ttrscore.model.standings
import com.jvsantoro.ttrscore.model.summaryText
import com.jvsantoro.ttrscore.model.wonOnTiebreak

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(vm: GameViewModel) {
    val game = vm.viewing ?: vm.game ?: return
    val fromHistory = vm.viewing != null
    val standings = game.standings()
    val winners = standings.filter { it.place == 1 }.map { it.score.player.name }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Final scores") },
                navigationIcon = {
                    IconButton(onClick = vm::back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, game.summaryText())
                        }
                        context.startActivity(Intent.createChooser(send, "Share scores"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share")
                    }
                },
            )
        },
        bottomBar = {
            if (!fromHistory) {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        Modifier.navigationBarsPadding().padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = vm::goToEndGame, modifier = Modifier.weight(1f)) { Text("Edit") }
                        Button(onClick = vm::newGame, modifier = Modifier.weight(1f)) { Text("New game") }
                    }
                }
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    if (winners.size == 1) "🏆 ${winners[0]} wins!" else "🏆 Tie: ${winners.joinToString(" & ")}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (standings.wonOnTiebreak()) {
                    Text(
                        "Tied on points: decided by most completed tickets, then ${game.variant.longestPathName}.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            items(standings, key = { it.score.player.id }) { st -> StandingCard(game, st) }
        }
    }
}

@Composable
private fun StandingCard(game: Game, st: Standing) {
    val s = st.score
    val v = game.variant
    OutlinedCard(border = BorderStroke(2.dp, s.player.color.color), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#${st.place}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                ColorDot(s.player.color)
                Spacer(Modifier.width(8.dp))
                Text(s.player.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("${s.total}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Line("Routes (${game.routeCount(s.player.id)})", s.routePoints)
            val lengths = game.routes.filter { it.playerId == s.player.id }.map { it.length }
            if (lengths.isNotEmpty()) {
                Text(
                    "Lengths claimed, in order: " + lengths.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, bottom = 2.dp),
                )
            }
            Line("Tickets completed (${s.ticketsCompleted})", s.ticketsGained)
            Line("Tickets not completed (${s.ticketsMissed})", -s.ticketsLost)
            if (v.longestPathBonus > 0) Line(v.longestPathName, s.longestPathBonus)
            if (v.globetrotterBonus > 0) Line("Globetrotter", s.globetrotterBonus)
            if (v.stationsPerPlayer > 0) Line("Unused stations (${game.stationsLeft(s.player.id)})", s.stationPoints)
        }
    }
}

@Composable
private fun Line(label: String, points: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            if (points > 0) "+$points" else if (points < 0) "−${-points}" else "0",
            style = MaterialTheme.typography.bodyMedium,
            color = if (points < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

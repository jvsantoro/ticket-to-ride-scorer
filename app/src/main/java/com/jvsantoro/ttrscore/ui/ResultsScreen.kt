package com.jvsantoro.ttrscore.ui

import android.content.Intent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jvsantoro.ttrscore.GameViewModel
import com.jvsantoro.ttrscore.model.Game
import com.jvsantoro.ttrscore.model.Standing
import com.jvsantoro.ttrscore.model.standings
import com.jvsantoro.ttrscore.model.summaryText
import com.jvsantoro.ttrscore.model.wonOnTiebreak

@Composable
fun ResultsScreen(vm: GameViewModel) {
    val game = vm.viewing ?: vm.game ?: return
    val fromHistory = vm.viewing != null
    val standings = game.standings()
    val winners = standings.filter { it.place == 1 }.map { it.score.player.name }
    val context = LocalContext.current
    val rail = Rail.colors
    val haptic = LocalHapticFeedback.current
    if (!fromHistory) {
        LaunchedEffect(game.id) { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    Box(Modifier.fillMaxSize()) {
    RailScreen(
        title = "Final scores",
        subtitle = game.variant.label,
        onBack = vm::back,
        actions = {
            IconButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, game.summaryText())
                }
                context.startActivity(Intent.createChooser(send, "Share scores"))
            }) {
                Icon(Icons.Filled.Share, contentDescription = "Share", tint = rail.onHeader)
            }
        },
        bottomBar = {
            if (!fromHistory) {
                Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(
                        Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = vm::goToEndGame,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f).height(54.dp),
                        ) { Text("Edit", style = MaterialTheme.typography.labelLarge) }
                        RailPrimaryButton("New game", vm::newGame, Modifier.weight(1f))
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
            item { WinnerBanner(winners, standings.wonOnTiebreak(), game) }
            items(standings, key = { it.score.player.id }) { st -> StandingCard(game, st) }
        }
    }
    // Confetti for a game that just finished (not when browsing history).
    if (!fromHistory) ConfettiBurst(key = game.id)
    }
}

@Composable
private fun WinnerBanner(winners: List<String>, onTiebreak: Boolean, game: Game) {
    val rail = Rail.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = rail.header,
        border = BorderStroke(2.dp, rail.brass),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Bunting()
            Spacer(Modifier.height(10.dp))
            Trophy()
            Spacer(Modifier.height(8.dp))
            Text(
                if (winners.size == 1) "WINNER" else "SHARED VICTORY",
                color = rail.headerMuted,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 2.sp,
            )
            Text(
                winners.joinToString(" & "),
                color = rail.onHeader,
                fontFamily = Playfair,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp,
                textAlign = TextAlign.Center,
            )
            if (onTiebreak) {
                Text(
                    "Tied on points: decided by most completed tickets, then ${game.variant.longestPathName}.",
                    color = rail.headerMuted,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** A string of pennant flags in the five train colors. */
@Composable
private fun Bunting() {
    val flags = listOf(0xFFB3261E, 0xFF1F5FA8, 0xFFD4A017, 0xFF2E7D4F, 0xFFFBF5E6)
    val string = Rail.colors.brass
    Canvas(Modifier.fillMaxWidth().height(22.dp)) {
        val n = 11
        val w = size.width / n
        drawLine(string, Offset(0f, 2f), Offset(size.width, 2f), 2f)
        for (i in 0 until n) {
            val left = i * w + w * 0.1f
            val path = Path().apply {
                moveTo(left, 2f); lineTo(left + w * 0.8f, 2f); lineTo(left + w * 0.4f, size.height); close()
            }
            drawPath(path, androidx.compose.ui.graphics.Color(flags[i % flags.size]))
        }
    }
}

/** A simple brass cup. */
@Composable
private fun Trophy() {
    val brass = Rail.colors.stubAccent
    Canvas(Modifier.size(52.dp)) {
        val u = size.width / 24f
        val cup = Path().apply {
            moveTo(6 * u, 3 * u); lineTo(18 * u, 3 * u)
            cubicTo(18 * u, 11 * u, 15 * u, 14 * u, 12 * u, 14 * u)
            cubicTo(9 * u, 14 * u, 6 * u, 11 * u, 6 * u, 3 * u); close()
        }
        drawPath(cup, brass)
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f * u)
        drawArc(brass, 90f, 180f, false, Offset(2.5f * u, 4 * u), androidx.compose.ui.geometry.Size(5 * u, 5 * u), style = stroke)
        drawArc(brass, 270f, 180f, false, Offset(16.5f * u, 4 * u), androidx.compose.ui.geometry.Size(5 * u, 5 * u), style = stroke)
        drawRect(brass, Offset(11 * u, 14 * u), androidx.compose.ui.geometry.Size(2 * u, 4 * u))
        drawRect(brass, Offset(7 * u, 18 * u), androidx.compose.ui.geometry.Size(10 * u, 3 * u))
    }
}

@Composable
private fun StandingCard(game: Game, st: Standing) {
    val s = st.score
    val v = game.variant
    val scheme = MaterialTheme.colorScheme
    val rail = Rail.colors
    PlayerCard(color = s.player.color.color) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(34.dp)
                        .background(if (st.place == 1) rail.stubAccent else scheme.surfaceVariant, CircleShape)
                        .border(1.5.dp, rail.brass, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${st.place}", fontFamily = Playfair, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = rail.stubDark)
                }
                Spacer(Modifier.width(10.dp))
                TrainCarBadge(s.player.color, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Text(s.player.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                ScoreText(s.total, fontSize = 34)
            }
            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = scheme.outlineVariant)
            Line("Routes (${game.routeCount(s.player.id)})", s.routePoints)
            val lengths = game.routes.filter { it.playerId == s.player.id }.map { it.length }
            if (lengths.isNotEmpty()) {
                Text(
                    "Lengths claimed, in order: " + lengths.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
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
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            if (points > 0) "+$points" else if (points < 0) "−${-points}" else "0",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (points < 0) scheme.error else scheme.onSurface,
        )
    }
}

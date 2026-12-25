package com.jvsantoro.ttrscore

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jvsantoro.ttrscore.ui.EndGameScreen
import com.jvsantoro.ttrscore.ui.HistoryScreen
import com.jvsantoro.ttrscore.ui.ResultsScreen
import com.jvsantoro.ttrscore.ui.ScoreboardScreen
import com.jvsantoro.ttrscore.ui.ScorerTheme
import com.jvsantoro.ttrscore.ui.SetupScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light status-bar icons over the dark red header.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            ScorerTheme { App() }
        }
    }
}

@Composable
fun App(vm: GameViewModel = viewModel()) {
    BackHandler(enabled = vm.screen != Screen.SETUP) { vm.back() }
    when (vm.screen) {
        Screen.SETUP -> SetupScreen(vm)
        Screen.SCOREBOARD -> ScoreboardScreen(vm)
        Screen.END_GAME -> EndGameScreen(vm)
        Screen.RESULTS -> ResultsScreen(vm)
        Screen.HISTORY -> HistoryScreen(vm)
    }
}

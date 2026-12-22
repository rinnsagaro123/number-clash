package com.numberclash

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.numberclash.ui.GameScreen
import com.numberclash.ui.GameViewModel
import com.numberclash.ui.NumberClashBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(),
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = NumberClashBackground,
                ) {
                    val vm: GameViewModel = viewModel()
                    GameScreen(
                        state = vm.uiState,
                        onPlayerOneMove = vm::onPlayerOneMove,
                        onPlayerTwoMove = vm::onPlayerTwoMove,
                        onStartMatch = vm::startMatch,
                        onPlayAgain = vm::playAgain,
                        onMainMenu = vm::returnToPreMatch,
                        onSelectCard = vm::onSelectCard,
                        onPlayerOneActivateCard = vm::onActivatePlayerOneCard,
                        onPlayerTwoActivateCard = vm::onActivatePlayerTwoCard,
                    )
                }
            }
        }
    }
}
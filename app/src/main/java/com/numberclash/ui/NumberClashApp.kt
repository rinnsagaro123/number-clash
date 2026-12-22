package com.numberclash.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.numberclash.ui.audio.LocalGameAudio
import com.numberclash.ui.audio.RememberGameAudio
import com.numberclash.multiplayer.BluetoothPermissions
import com.numberclash.multiplayer.MultiplayerViewModel
import com.numberclash.ui.multiplayer.BluetoothLobbyScreen
import com.numberclash.ui.multiplayer.BluetoothMatchScreen

private enum class RootScreen {
    Home,
    Local,
    BluetoothLobby,
}

@Composable
fun NumberClashApp() {
    var screen by remember { mutableStateOf(RootScreen.Home) }
    val localVm: GameViewModel = viewModel()

    val gameAudio = RememberGameAudio()
    EdgeToEdgeContent {
    CompositionLocalProvider(LocalGameAudio provides gameAudio) {
    when (screen) {
        RootScreen.Home -> HomeMenuScreen(
            onLocalPlay = { screen = RootScreen.Local },
            onBluetooth = { screen = RootScreen.BluetoothLobby },
        )
        RootScreen.Local -> GameScreen(
            state = localVm.uiState,
            onPlayerOneMove = localVm::onPlayerOneMove,
            onPlayerTwoMove = localVm::onPlayerTwoMove,
            onStartMatch = localVm::startMatch,
            onPlayAgain = localVm::playAgain,
            onMainMenu = {
                localVm.returnToPreMatch()
                screen = RootScreen.Home
            },
            onSelectCard = localVm::onSelectCard,
            onPlayerOneActivateCard = localVm::onActivatePlayerOneCard,
            onPlayerTwoActivateCard = localVm::onActivatePlayerTwoCard,
            onClearFeedback = localVm::clearFeedback,
        )
        RootScreen.BluetoothLobby -> BluetoothMultiplayerRoute(
            onHome = { screen = RootScreen.Home },
        )
    }
    }
    }
}

@Composable
private fun BluetoothMultiplayerRoute(onHome: () -> Unit) {
    val mpVm: MultiplayerViewModel = viewModel()
    var permissionsReady by remember { mutableStateOf(mpVm.hasBluetoothPermissions()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        permissionsReady = grants.values.all { it }
        if (permissionsReady) {
            mpVm.refreshAdapterName()
            mpVm.refreshPairedDevices()
        }
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        mpVm.createRoom()
    }

    LaunchedEffect(Unit) {
        if (!mpVm.hasBluetoothPermissions()) {
            permissionLauncher.launch(BluetoothPermissions.requiredPermissions())
        } else {
            mpVm.refreshAdapterName()
            mpVm.refreshPairedDevices()
        }
    }

    if (mpVm.lobby.showMatch && mpVm.matchUi != null) {
        BluetoothMatchScreen(
            state = mpVm.matchUi!!,
            onMove = mpVm::onBluetoothMove,
            onSelectCard = mpVm::onBluetoothPickCard,
            onLeave = {
                mpVm.leaveBluetooth()
                onHome()
            },
        )
    } else {
        BluetoothLobbyScreen(
            state = mpVm.lobby,
            onCreateRoom = {
                val discoverable = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                    putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                }
                discoverableLauncher.launch(discoverable)
            },
            onFindOpponent = mpVm::findOpponent,
            onRefreshPaired = mpVm::refreshPairedDevices,
            onDeviceClick = mpVm::connectToDevice,
            onSetReady = mpVm::toggleReady,
            onStartMatch = mpVm::hostStartMatch,
            onBack = {
                mpVm.leaveBluetooth()
                onHome()
            },
        )
    }
}

@Composable
private fun HomeMenuScreen(
    onLocalPlay: () -> Unit,
    onBluetooth: () -> Unit,
) {
    MatchStartScreen(
        onStartMatch = onLocalPlay,
        onBluetoothPlay = onBluetooth,
    )
}
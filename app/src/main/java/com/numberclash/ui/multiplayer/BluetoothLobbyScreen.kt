package com.numberclash.ui.multiplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.multiplayer.BluetoothDeviceUi
import com.numberclash.multiplayer.BluetoothLobbyUiState
import com.numberclash.ui.NumberClashBackground

@Composable
fun BluetoothLobbyScreen(
    state: BluetoothLobbyUiState,
    onCreateRoom: () -> Unit,
    onFindOpponent: () -> Unit,
    onRefreshPaired: () -> Unit,
    onDeviceClick: (String) -> Unit,
    onSetReady: () -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val accent = Color(0xFF3D7CFF)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NumberClashBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Bluetooth lobby", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Text(state.status, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
        Text("This phone: ${state.localName}", color = accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        state.remoteName?.let {
            Text("Opponent: $it", color = Color(0xFFFF3D5C), fontSize = 14.sp)
        }
        if (!state.isConnected) {
            Text(
                "1. Pair both phones in Settings → Bluetooth.\n" +
                    "2. HOST: Create room.\n" +
                    "3. GUEST: Find opponent (or Refresh paired) → tap the host phone.",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
            Button(onClick = onCreateRoom, modifier = Modifier.fillMaxWidth()) {
                Text("Create room (host)")
            }
            Button(
                onClick = onFindOpponent,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A3142)),
            ) {
                Text("Find opponent")
            }
            OutlinedButton(onClick = onRefreshPaired, modifier = Modifier.fillMaxWidth()) {
                Text("Refresh paired devices")
            }
        }
        if (state.discoveredDevices.isNotEmpty()) {
            Text("Tap to connect", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.discoveredDevices) { device ->
                    DeviceRow(device, onDeviceClick)
                }
            }
        } else if (!state.isConnected) {
            Text(
                "No phones listed yet. Pair in Settings, then Refresh paired.",
                color = Color(0xFFFFB84D),
                fontSize = 12.sp,
            )
        }
        if (state.isConnected) {
            Text(
                text = if (state.isHost) {
                    "You are the HOST. Both of you tap Mark ready, then you tap Start match."
                } else {
                    "You are the GUEST. Tap Mark ready, then wait for the host to Start match."
                },
                color = Color(0xFF9AE6B0),
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            val ready = if (state.isHost) state.hostReady else state.clientReady
            val remoteReady = if (state.isHost) state.clientReady else state.hostReady
            Text(
                "Ready — You: ${if (ready) "yes" else "no"} · Opponent: ${if (remoteReady) "yes" else "no"}",
                color = Color.White,
                fontSize = 14.sp,
            )
            Button(
                onClick = onSetReady,
                enabled = !ready,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (ready) "Ready" else "Mark ready")
            }
            if (state.isHost) {
                Button(
                    onClick = onStartMatch,
                    enabled = state.hostReady && state.clientReady,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                ) {
                    Text("Start match")
                }
            } else {
                Text("Waiting for host to start…", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to menu")
        }
    }
}

@Composable
private fun DeviceRow(device: BluetoothDeviceUi, onClick: (String) -> Unit) {
    Text(
        text = "${device.name}\n${device.address}",
        color = Color.White,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF252B3A), RoundedCornerShape(10.dp))
            .clickable { onClick(device.address) }
            .padding(12.dp),
    )
}
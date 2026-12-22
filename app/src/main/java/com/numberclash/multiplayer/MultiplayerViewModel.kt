package com.numberclash.multiplayer

import android.app.Application
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.numberclash.game.CardType
import com.numberclash.game.CompetitiveMatch
import com.numberclash.game.Direction
import com.numberclash.game.MatchPhase
import com.numberclash.game.PlayerSlot
import com.numberclash.ui.PlayerBoardUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class MultiplayerViewModel(
    application: Application,
) : AndroidViewModel(application) {

    var lobby by mutableStateOf(BluetoothLobbyUiState(localName = "Player"))
        private set

    var matchUi by mutableStateOf<BluetoothMatchUiState?>(null)
        private set

    private lateinit var link: BluetoothLink

    init {
        link = BluetoothLink(
            context = application,
            scope = viewModelScope,
            onStatus = ::onLinkStatus,
            onIncomingLine = ::onLine,
            onDisconnected = ::onDisconnected,
        )
    }

    private fun onLinkStatus(text: String) {
        lobby = lobby.copy(status = text)
        if (text == "Connected") {
            link.send(GameProtocol.hello(lobby.localName))
            lobby = lobby.copy(isConnected = true)
        }
    }

    private var hostMatch: CompetitiveMatch? = null
    private var isHost = false
    private var matchSeed: Long = 0L
    private var ticker: Job? = null
    private var reconnectTicker: Job? = null
    private val discovered = ConcurrentHashMap.newKeySet<String>()

    fun hasBluetoothPermissions(): Boolean =
        BluetoothPermissions.hasAll(getApplication())

    fun refreshAdapterName() {
        lobby = lobby.copy(localName = readAdapterName())
    }

    fun createRoom() {
        if (!hasBluetoothPermissions()) {
            lobby = lobby.copy(status = "Allow Bluetooth permissions first")
            return
        }
        if (!link.isBluetoothAvailable()) {
            lobby = lobby.copy(status = "Turn on Bluetooth in system settings")
            return
        }
        isHost = true
        val label = lobby.localName
        lobby = lobby.copy(
            isHost = true,
            status = "Hosting as “$label”. Opponent: pair with this phone, tap Find opponent, then tap your name.",
        )
        link.hostRoom()
    }

    /** Lists phones already paired in Android settings (most reliable way to connect). */
    fun refreshPairedDevices() {
        if (!hasBluetoothPermissions()) return
        discovered.clear()
        publishDeviceList(statusAfter = null)
    }

    fun findOpponent() {
        if (!hasBluetoothPermissions()) {
            lobby = lobby.copy(status = "Allow Bluetooth permissions first")
            return
        }
        if (!link.isBluetoothAvailable()) {
            lobby = lobby.copy(status = "Turn on Bluetooth")
            return
        }
        discovered.clear()
        publishDeviceList(statusAfter = "Showing paired phones + scanning…")
        link.startDiscovery(
            onDeviceFound = { device ->
                discovered.add(device.address)
                publishDeviceList(statusAfter = null)
            },
            onDiscoveryFinished = {
                publishDeviceList(
                    statusAfter = if (lobby.discoveredDevices.isEmpty()) {
                        "No phones listed. Pair both devices in Settings → Bluetooth, then tap Refresh paired."
                    } else {
                        "Tap your opponent’s phone below to connect."
                    },
                )
            },
        )
    }

    fun connectToDevice(address: String) {
        if (!hasBluetoothPermissions()) {
            lobby = lobby.copy(status = "Allow Bluetooth permissions first")
            return
        }
        val device = link.deviceByAddress(address)
        if (device == null) {
            lobby = lobby.copy(status = "Device not found — pair in Settings first")
            return
        }
        isHost = false
        lobby = lobby.copy(isHost = false, status = "Connecting…")
        link.connect(device)
    }

    fun setLocalName(name: String) {
        lobby = lobby.copy(localName = name)
    }

    fun toggleReady() {
        if (!lobby.isConnected) return
        if (isHost) {
            lobby = lobby.copy(hostReady = !lobby.hostReady)
        } else {
            lobby = lobby.copy(clientReady = !lobby.clientReady)
        }
        broadcastLobby()
    }

    fun hostStartMatch() {
        if (!isHost || !lobby.isConnected || !lobby.hostReady || !lobby.clientReady) return
        matchSeed = System.currentTimeMillis()
        val match = CompetitiveMatch(seed = matchSeed)
        hostMatch = match
        match.startMatch()
        link.send(GameProtocol.matchStart(matchSeed, System.currentTimeMillis()))
        broadcastState()
        lobby = lobby.copy(showMatch = true)
        startHostTicker()
    }

    fun onBluetoothMove(direction: Direction) {
        if (isHost) {
            val match = hostMatch ?: return
            if (match.phase != MatchPhase.Running) return
            match.movePlayerOne(direction)
            broadcastState()
        } else {
            link.send(GameProtocol.move(direction))
        }
    }

    fun onBluetoothPickCard(card: CardType) {
        if (isHost) {
            hostMatch?.selectOfferedCard(card)
            broadcastState()
        } else {
            link.send(GameProtocol.pickCard(card))
        }
    }

    fun leaveBluetooth() {
        ticker?.cancel()
        reconnectTicker?.cancel()
        if (lobby.isConnected) {
            link.send(GameProtocol.disconnect())
        }
        link.close()
        hostMatch = null
        matchUi = null
        isHost = false
        lobby = BluetoothLobbyUiState(localName = lobby.localName)
    }

    private fun onLine(line: String) {
        val msg = GameProtocol.parse(line) ?: return
        when (msg) {
            is ParsedMessage.Hello -> {
                lobby = lobby.copy(remoteName = msg.name, isConnected = true)
                link.send(GameProtocol.hello(lobby.localName))
                broadcastLobby()
            }
            is ParsedMessage.Lobby -> {
                lobby = lobby.copy(
                    hostReady = msg.hostReady,
                    clientReady = msg.clientReady,
                    isConnected = true,
                )
            }
            is ParsedMessage.MatchStart -> {
                matchSeed = msg.seed
                lobby = lobby.copy(showMatch = true)
            }
            is ParsedMessage.Move -> {
                hostMatch?.movePlayerTwo(msg.direction)
                broadcastState()
            }
            is ParsedMessage.PickCard -> {
                hostMatch?.selectOfferedCard(msg.card)
                broadcastState()
            }
            is ParsedMessage.State -> {
                applyStateFromHost(msg.json)
                lobby = lobby.copy(showMatch = true)
            }
            is ParsedMessage.Disconnect -> onDisconnected()
        }
    }

    private fun onDisconnected() {
        ticker?.cancel()
        if (matchUi != null) {
            matchUi = matchUi?.copy(statusLine = "Disconnected — waiting to reconnect…")
            reconnectTicker?.cancel()
            reconnectTicker = viewModelScope.launch {
                delay(BluetoothConstants.RECONNECT_WINDOW_SECONDS * 1000L)
                leaveBluetooth()
            }
        } else {
            lobby = lobby.copy(
                status = "Disconnected",
                isConnected = false,
                hostReady = false,
                clientReady = false,
            )
        }
    }

    private fun broadcastLobby() {
        link.send(GameProtocol.lobby(lobby.hostReady, lobby.clientReady))
    }

    private fun broadcastState() {
        val match = hostMatch ?: return
        val payload = HostStateBuilder.build(match, forClient = true)
        link.send(GameProtocol.state(payload))
        applyStateFromHost(HostStateBuilder.build(match, forClient = false))
    }

    private fun applyStateFromHost(json: JSONObject) {
        if (!json.has("phase")) return
        val cardJson = if (json.isNull("cardSelection")) null else json.optJSONObject("cardSelection")
        matchUi = BluetoothMatchUiState(
            isHost = isHost,
            opponentName = lobby.remoteName ?: "Opponent",
            phase = StateSyncMapper.toPhase(json.getString("phase")),
            remainingSeconds = json.getInt("remaining"),
            hostBoard = StateSyncMapper.hostBoard(json),
            guestBoard = StateSyncMapper.guestBoard(json),
            cardSelection = StateSyncMapper.toCardSelection(cardJson),
            canPickCard = StateSyncMapper.canPickCard(cardJson),
            winner = StateSyncMapper.toWinner(
                json.optString("winner").takeIf { it.isNotBlank() && it != "null" },
            ),
            finishReason = StateSyncMapper.toFinishReason(
                json.optString("finishReason").takeIf { it.isNotBlank() && it != "null" },
            ),
            statusLine = json.optString("mysteryLine", ""),
            timedEventBanner = json.optString("timedEvent", "").takeIf { it.isNotBlank() && it != "null" },
        )
        if (matchUi?.phase == MatchPhase.Finished) {
            ticker?.cancel()
        }
    }

    private fun startHostTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                val match = hostMatch ?: break
                if (match.phase == MatchPhase.Running || match.phase == MatchPhase.CardSelection) {
                    delay(1_000)
                    match.tickSecond()
                    broadcastState()
                } else {
                    broadcastState()
                    break
                }
            }
        }
    }

    private fun publishDeviceList(statusAfter: String?) {
        val self = link.localAdapterAddress()
        val bondedUi = link.bondedDevices()
            .filter { it.address != self }
            .map { it.toUi() }
        val discoveredUi = discovered
            .filter { it != self }
            .mapNotNull { addr -> link.deviceByAddress(addr)?.toUi() }
        val merged = (bondedUi + discoveredUi).distinctBy { it.address }
        lobby = lobby.copy(
            discoveredDevices = merged,
            status = statusAfter ?: lobby.status,
        )
    }

    private fun BluetoothDevice.toUi(): BluetoothDeviceUi {
        val label = try {
            if (hasBluetoothPermissions()) name ?: "Unknown" else address
        } catch (_: SecurityException) {
            address
        }
        return BluetoothDeviceUi(name = label, address = address)
    }

    private fun readAdapterName(): String {
        if (!hasBluetoothPermissions()) return "Player"
        return try {
            val adapter = getApplication<Application>()
                .getSystemService(BluetoothManager::class.java)
                ?.adapter
            adapter?.name ?: "Player"
        } catch (_: SecurityException) {
            "Player"
        }
    }

    override fun onCleared() {
        leaveBluetooth()
        super.onCleared()
    }
}
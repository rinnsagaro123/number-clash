package com.numberclash.multiplayer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BluetoothLink(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onStatus: (String) -> Unit,
    private val onIncomingLine: (String) -> Unit,
    private val onDisconnected: () -> Unit,
) {
    private val adapter: BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter

    private var session: BluetoothSession? = null
    private var serverSocket: BluetoothServerSocket? = null
    private var discoveryReceiver: BroadcastReceiver? = null

    fun isBluetoothAvailable(): Boolean = adapter != null && adapter.isEnabled

    @SuppressLint("HardwareIds")
    fun localAdapterAddress(): String? = adapter?.address

    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<BluetoothDevice> {
        if (!BluetoothPermissions.hasAll(context)) return emptyList()
        return try {
            adapter?.bondedDevices?.toList().orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(
        onDeviceFound: (BluetoothDevice) -> Unit,
        onDiscoveryFinished: () -> Unit = {},
    ) {
        if (!BluetoothPermissions.hasAll(context)) {
            onStatus("Bluetooth permission required")
            return
        }
        val bt = adapter ?: return
        stopDiscovery()
        discoveryReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        } ?: return
                        onDeviceFound(device)
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> onDiscoveryFinished()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(discoveryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(discoveryReceiver, filter)
        }
        onStatus("Scanning for nearby devices…")
        try {
            bt.startDiscovery()
        } catch (_: SecurityException) {
            onStatus("Bluetooth permission required for scan")
        }
    }

    @SuppressLint("MissingPermission")
    fun hostRoom() {
        if (!BluetoothPermissions.hasAll(context)) {
            onStatus("Bluetooth permission required")
            return
        }
        val bt = adapter ?: return
        scope.launch(Dispatchers.IO) {
            try {
                onStatus("Waiting for opponent…")
                serverSocket = bt.listenUsingRfcommWithServiceRecord(
                    BluetoothConstants.SERVICE_NAME,
                    BluetoothConstants.SPP_UUID,
                )
                val socket = serverSocket?.accept()
                serverSocket?.close()
                serverSocket = null
                if (socket != null) {
                    attachSocket(socket)
                    withContext(Dispatchers.Main) { onStatus("Connected") }
                }
            } catch (e: SecurityException) {
                withContext(Dispatchers.Main) { onStatus("Bluetooth permission required") }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onStatus("Host failed: ${e.message}") }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        if (!BluetoothPermissions.hasAll(context)) {
            onStatus("Bluetooth permission required")
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                onStatus("Connecting to ${safeDeviceName(device)}…")
                stopDiscovery()
                val socket = device.createRfcommSocketToServiceRecord(BluetoothConstants.SPP_UUID)
                socket.connect()
                attachSocket(socket)
                withContext(Dispatchers.Main) { onStatus("Connected") }
            } catch (e: SecurityException) {
                withContext(Dispatchers.Main) { onStatus("Bluetooth permission required") }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onStatus("Connect failed: ${e.message}") }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun deviceByAddress(address: String): BluetoothDevice? {
        if (!BluetoothPermissions.hasAll(context)) return null
        return try {
            bondedDevices().find { it.address == address }
                ?: adapter?.getRemoteDevice(address)
        } catch (_: Exception) {
            null
        }
    }

    fun send(line: String) {
        session?.send(line)
    }

    fun stopDiscovery() {
        runCatching { adapter?.cancelDiscovery() }
        discoveryReceiver?.let {
            runCatching { context.unregisterReceiver(it) }
        }
        discoveryReceiver = null
    }

    fun close() {
        stopDiscovery()
        session?.close()
        session = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun attachSocket(socket: BluetoothSocket) {
        session = BluetoothSession(
            socket = socket,
            scope = scope,
            onLine = onIncomingLine,
            onClosed = {
                scope.launch(Dispatchers.Main) { onDisconnected() }
            },
        ).also { it.start() }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice): String {
        return try {
            device.name ?: device.address
        } catch (_: SecurityException) {
            device.address
        }
    }
}
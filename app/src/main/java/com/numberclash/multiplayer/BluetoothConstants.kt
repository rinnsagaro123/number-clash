package com.numberclash.multiplayer

import java.util.UUID

object BluetoothConstants {
    const val SERVICE_NAME = "NumberClashPvP"

    /** Standard Serial Port Profile UUID for RFCOMM. */
    val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    const val CONNECT_TIMEOUT_MS = 15_000L
    const val RECONNECT_WINDOW_SECONDS = 30
}
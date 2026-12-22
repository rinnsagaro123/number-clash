package com.numberclash.multiplayer

import android.bluetooth.BluetoothSocket
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class BluetoothSession(
    private val socket: BluetoothSocket,
    private val scope: CoroutineScope,
    private val onLine: (String) -> Unit,
    private val onClosed: () -> Unit,
) {
    private val writer = PrintWriter(socket.outputStream, true)
    private val reader = BufferedReader(InputStreamReader(socket.inputStream))
    private val running = AtomicBoolean(true)
    private var readJob: Job? = null

    fun start() {
        readJob = scope.launch(Dispatchers.IO) {
            try {
                while (running.get()) {
                    val line = reader.readLine() ?: break
                    onLine(line)
                }
            } catch (_: Exception) {
            } finally {
                closeQuietly()
            }
        }
    }

    fun send(line: String) {
        scope.launch(Dispatchers.IO) {
            if (running.get()) {
                synchronized(writer) {
                    writer.println(line)
                }
            }
        }
    }

    fun close() {
        closeQuietly()
    }

    private fun closeQuietly() {
        if (!running.compareAndSet(true, false)) return
        readJob?.cancel()
        runCatching { socket.close() }
        onClosed()
    }
}
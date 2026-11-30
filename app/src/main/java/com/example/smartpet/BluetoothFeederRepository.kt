package com.example.smartpet

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class BluetoothFeederRepository(
    private val context: Context,
    private val onLineReceived: (String) -> Unit,
    private val onConnectionChanged: (connected: Boolean, connecting: Boolean, statusMsg: String) -> Unit,
    private val onCommandResult: ((ok: Boolean, command: String, errorMsg: String?) -> Unit)? = null
) {

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val writeExecutor = Executors.newSingleThreadExecutor()
    private val sessionEpoch = AtomicInteger(0)
    private val socketLock = Any()

    @Volatile
    private var socket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    @Volatile
    private var running = false

    @SuppressLint("MissingPermission")
    fun connect(deviceName: String = "ComederoESP32") {
        val myEpoch = sessionEpoch.incrementAndGet()
        disconnectInternal()
        onConnectionChanged(false, true, "Buscando $deviceName...")

        ioExecutor.execute {
            if (sessionEpoch.get() != myEpoch) return@execute

            val bluetoothManager =
                context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter: BluetoothAdapter? = bluetoothManager?.adapter
            if (adapter == null) {
                if (sessionEpoch.get() == myEpoch) {
                    onConnectionChanged(false, false, "Bluetooth no soportado")
                }
                return@execute
            }
            if (!adapter.isEnabled) {
                if (sessionEpoch.get() == myEpoch) {
                    onConnectionChanged(false, false, "Activa el Bluetooth del teléfono")
                }
                return@execute
            }

            val targetDevice: BluetoothDevice? = adapter.bondedDevices?.firstOrNull {
                it.name.equals(deviceName, ignoreCase = true)
            }

            if (targetDevice == null) {
                if (sessionEpoch.get() == myEpoch) {
                    onConnectionChanged(false, false, "Vincula '$deviceName' en ajustes BT")
                }
                return@execute
            }

            var btSocket: BluetoothSocket? = null
            try {
                adapter.cancelDiscovery()
                if (sessionEpoch.get() != myEpoch) return@execute
                onConnectionChanged(false, true, "Conectando a ${targetDevice.name}...")

                btSocket = targetDevice.createRfcommSocketToServiceRecord(SPP_UUID)
                btSocket.connect()

                if (sessionEpoch.get() != myEpoch) {
                    runCatching { btSocket.close() }
                    return@execute
                }

                synchronized(socketLock) {
                    socket = btSocket
                    outputStream = btSocket.outputStream
                    running = true
                }

                onConnectionChanged(true, false, "Requiere contraseña")
                sendCommand("AUTH_CHALLENGE")

                val reader = BufferedReader(InputStreamReader(btSocket.inputStream))
                while (running && sessionEpoch.get() == myEpoch) {
                    val line = reader.readLine() ?: break
                    val clean = line.trim()
                    if (clean.isNotEmpty()) {
                        onLineReceived(clean)
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (sessionEpoch.get() == myEpoch) {
                    disconnectInternal()
                    onConnectionChanged(false, false, "Desconectado")
                } else {
                    runCatching { btSocket?.close() }
                }
            }
        }
    }

    fun sendCommand(command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return

        val expectedEpoch = sessionEpoch.get()
        writeExecutor.execute {
            val currentSocket: BluetoothSocket?
            val out: OutputStream?
            val isActive: Boolean
            synchronized(socketLock) {
                currentSocket = socket
                out = outputStream
                isActive = running && sessionEpoch.get() == expectedEpoch
            }

            if (!isActive || currentSocket == null || !currentSocket.isConnected || out == null) {
                onCommandResult?.invoke(false, trimmed, "No hay conexión activa con ComederoESP32")
                return@execute
            }

            try {
                out.write((trimmed + "\n").toByteArray(Charsets.UTF_8))
                out.flush()
                onCommandResult?.invoke(true, trimmed, null)
            } catch (e: Exception) {
                if (sessionEpoch.get() == expectedEpoch) {
                    disconnectInternal()
                    onConnectionChanged(false, false, "Desconectado al enviar comando")
                }
                onCommandResult?.invoke(
                    false,
                    trimmed,
                    "Error al enviar: ${e.message ?: "conexión perdida"}"
                )
            }
        }
    }

    fun disconnect() {
        sessionEpoch.incrementAndGet()
        disconnectInternal()
        onConnectionChanged(false, false, "Desconectado")
    }

    private fun disconnectInternal() {
        synchronized(socketLock) {
            running = false
            try {
                outputStream?.close()
            } catch (_: Exception) {
            }
            outputStream = null

            try {
                socket?.close()
            } catch (_: Exception) {
            }
            socket = null
        }
    }
}

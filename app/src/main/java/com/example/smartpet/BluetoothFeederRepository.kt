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

class BluetoothFeederRepository(
    private val context: Context,
    private val onLineReceived: (String) -> Unit,
    private val onConnectionChanged: (Boolean, String) -> Unit
) {

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var socket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    @Volatile
    private var running = false

    @SuppressLint("MissingPermission")
    fun connect(deviceName: String = "ComederoESP32") {
        executor.execute {
            disconnectInternal()
            onConnectionChanged(false, "Buscando $deviceName...")

            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter: BluetoothAdapter? = bluetoothManager?.adapter
            if (adapter == null) {
                onConnectionChanged(false, "Bluetooth no soportado")
                return@execute
            }
            if (!adapter.isEnabled) {
                onConnectionChanged(false, "Activa el Bluetooth del telefono")
                return@execute
            }

            val targetDevice: BluetoothDevice? = adapter.bondedDevices?.firstOrNull {
                it.name.equals(deviceName, ignoreCase = true)
            }

            if (targetDevice == null) {
                onConnectionChanged(false, "Vincula '$deviceName' en ajustes BT")
                return@execute
            }

            try {
                adapter.cancelDiscovery()
                onConnectionChanged(false, "Conectando a ${targetDevice.name}...")

                val btSocket = targetDevice.createRfcommSocketToServiceRecord(SPP_UUID)
                btSocket.connect()

                socket = btSocket
                outputStream = btSocket.outputStream
                running = true

                onConnectionChanged(true, "Conectado a ${targetDevice.name}")
                sendCommand("GET_STATE")

                val reader = BufferedReader(InputStreamReader(btSocket.inputStream))
                while (running) {
                    val line = reader.readLine() ?: break
                    val clean = line.trim()
                    if (clean.isNotEmpty()) {
                        onLineReceived(clean)
                    }
                }
            } catch (_: Exception) {
                // Cierre o fallo de conexión manejado abajo
            } finally {
                disconnectInternal()
                onConnectionChanged(false, "Desconectado")
            }
        }
    }

    fun sendCommand(command: String) {
        executor.execute {
            val out = outputStream
            if (socket?.isConnected != true || out == null) {
                return@execute
            }
            try {
                out.write((command.trim() + "\n").toByteArray(Charsets.UTF_8))
                out.flush()
            } catch (_: Exception) {
                disconnectInternal()
                onConnectionChanged(false, "Error al enviar comando")
            }
        }
    }

    fun disconnect() {
        executor.execute {
            disconnectInternal()
            onConnectionChanged(false, "Desconectado")
        }
    }

    private fun disconnectInternal() {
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
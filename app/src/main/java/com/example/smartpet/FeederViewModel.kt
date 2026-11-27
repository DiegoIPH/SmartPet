package com.example.smartpet

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeederViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("smartpet_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableLiveData(loadInitialState())
    val uiState: LiveData<FeederUiState> = _uiState

    private val repository = BluetoothFeederRepository(
        context = application.applicationContext,
        onLineReceived = { line -> handleIncomingLine(line) },
        onConnectionChanged = { connected, statusMsg ->
            val current = _uiState.value ?: FeederUiState()
            _uiState.postValue(
                current.copy(
                    isConnected = connected,
                    connectionStatus = statusMsg,
                    lastError = null
                )
            )
        },
        onCommandResult = { ok, msg ->
            if (!ok) {
                postError(msg)
            } else if (msg == "Enviado: DISPENSE_NOW") {
                val current = _uiState.value ?: FeederUiState()
                _uiState.postValue(current.copy(feederStatus = "ENVIANDO_ORDEN..."))
            }
        }
    )

    private fun loadInitialState(): FeederUiState {
        val defaultSchedules = listOf("08:00", "17:00")
        val savedRaw = prefs.getString("schedules", null)
        val loadedSchedules = if (savedRaw == null) {
            defaultSchedules
        } else if (savedRaw.isBlank()) {
            emptyList()
        } else {
            savedRaw.split(",")
                .mapNotNull { normalizeSchedule(it) }
                .distinct()
                .sorted()
        }

        val savedLimit = prefs.getFloat("weight_limit_lbs", 0.50f)
        val validLimit = if (savedLimit in 0.05f..10.0f) savedLimit else 0.50f
        val loadedRtc = prefs.getString("rtc_synced_text", "Sin sincronizar") ?: "Sin sincronizar"

        return FeederUiState(
            weightLimitLbs = validLimit,
            schedules = loadedSchedules,
            rtcSyncedText = loadedRtc
        )
    }

    private fun persistSchedules(schedules: List<String>) {
        prefs.edit().putString("schedules", schedules.joinToString(",")).apply()
    }

    private fun persistWeightLimit(limitLbs: Float) {
        prefs.edit().putFloat("weight_limit_lbs", limitLbs).apply()
    }

    private fun persistRtcSyncedText(text: String) {
        prefs.edit().putString("rtc_synced_text", text).apply()
    }

    fun connectToDevice(deviceName: String = "ComederoESP32") {
        repository.connect(deviceName)
    }

    fun disconnectDevice() {
        repository.disconnect()
    }

    fun dispenseNow() {
        repository.sendCommand("DISPENSE_NOW")
    }

    fun updateWeightLimit(rawLimit: String) {
        val normalized = rawLimit.trim().replace(",", ".").toFloatOrNull()
        if (normalized == null || normalized <= 0.05f || normalized > 10.0f) {
            postError("Ingresa un limite valido entre 0.10 y 10.00 lbs")
            return
        }

        persistWeightLimit(normalized)
        val current = _uiState.value ?: FeederUiState()
        _uiState.value = current.copy(weightLimitLbs = normalized)

        val formatted = String.format(Locale.US, "%.2f", normalized)
        repository.sendCommand("MAX_LBS:$formatted")
    }

    fun addSchedule(rawTime: String) {
        val normalized = normalizeSchedule(rawTime)
        if (normalized == null) {
            postError("Usa formato HH:MM en 24h (ej. 08:30 o 16:00)")
            return
        }

        val current = _uiState.value ?: FeederUiState()
        if (current.schedules.contains(normalized)) {
            postError("Ese horario ($normalized) ya esta en la lista")
            return
        }

        val updatedList = (current.schedules + normalized).sorted()
        persistSchedules(updatedList)
        _uiState.value = current.copy(schedules = updatedList)
        sendSchedulesToEsp(updatedList)
    }

    fun removeSchedule(schedule: String) {
        val current = _uiState.value ?: FeederUiState()
        val updatedList = current.schedules.filterNot { it == schedule }
        persistSchedules(updatedList)
        _uiState.value = current.copy(schedules = updatedList)
        sendSchedulesToEsp(updatedList)
    }

    fun syncClockWithPhone() {
        val nowFormatted = SimpleDateFormat("yyyy,MM,dd,HH,mm,ss", Locale.US).format(Date())
        repository.sendCommand("SET_TIME:$nowFormatted")
    }

    fun clearError() {
        val current = _uiState.value ?: return
        if (current.lastError != null) {
            _uiState.value = current.copy(lastError = null)
        }
    }

    private fun postError(message: String) {
        val current = _uiState.value ?: FeederUiState()
        _uiState.postValue(current.copy(lastError = message))
    }

    private fun sendSchedulesToEsp(list: List<String>) {
        val payload = list.joinToString(",")
        repository.sendCommand("SCHEDULES:$payload")
    }

    private fun normalizeSchedule(raw: String): String? {
        val trimmed = raw.trim()
        val parts = trimmed.split(":")
        if (parts.size != 2) return null

        val hour = parts[0].trim().toIntOrNull() ?: return null
        val minute = parts[1].trim().toIntOrNull() ?: return null

        if (hour !in 0..23 || minute !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    private fun handleIncomingLine(line: String) {
        val current = _uiState.value ?: FeederUiState()
        when {
            line.startsWith("W:") -> {
                val parsed = line.removePrefix("W:").trim().toFloatOrNull()
                if (parsed != null) {
                    _uiState.postValue(current.copy(weightLbs = parsed))
                }
            }
            line.startsWith("CFG:") -> {
                val body = line.removePrefix("CFG:")
                val parts = body.split("|", limit = 2)
                val parsedLimit = parts.getOrNull(0)?.trim()?.toFloatOrNull()
                val validLimit = if (parsedLimit != null && parsedLimit in 0.05f..10.0f) {
                    persistWeightLimit(parsedLimit)
                    parsedLimit
                } else {
                    current.weightLimitLbs
                }

                val rawScheds = parts.getOrNull(1)?.trim().orEmpty()
                val parsedList = if (rawScheds.isEmpty()) {
                    emptyList()
                } else {
                    rawScheds.split(",")
                        .mapNotNull { normalizeSchedule(it) }
                        .distinct()
                        .sorted()
                }
                persistSchedules(parsedList)
                _uiState.postValue(
                    current.copy(
                        weightLimitLbs = validLimit,
                        schedules = parsedList
                    )
                )
            }
            line.startsWith("STATUS:") -> {
                val status = line.removePrefix("STATUS:").trim()
                _uiState.postValue(current.copy(feederStatus = status))
            }
            line.startsWith("TIME_OK:") -> {
                val rtcTime = line.removePrefix("TIME_OK:").trim()
                persistRtcSyncedText(rtcTime)
                _uiState.postValue(current.copy(rtcSyncedText = rtcTime))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.disconnect()
    }
}
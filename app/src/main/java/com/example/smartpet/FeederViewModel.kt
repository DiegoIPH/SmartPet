package com.example.smartpet

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FeederViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = FeederPreferences(application)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<FeederUiState> = _uiState.asStateFlow()

    private var dispenseTimeoutJob: Job? = null

    @Volatile
    private var authNonce: String? = null

    @Volatile
    private var pendingAuthPassword: String? = null

    private val repository = BluetoothFeederRepository(
        context = application.applicationContext,
        onLineReceived = { line -> handleIncomingLine(line) },
        onConnectionChanged = { connected, connecting, statusMsg ->
            if (!connected) {
                cancelDispenseTimeout()
            }
            authNonce = null
            pendingAuthPassword = null
            _uiState.update { current ->
                current.copy(
                    isConnected = connected,
                    isConnecting = connecting,
                    isAuthenticated = false,
                    isAuthenticating = false,
                    showAuthDialog = connected,
                    authError = null,
                    connectionStatus = statusMsg,
                    isDispensing = if (connected) current.isDispensing else false,
                    feederStatus = if (!connected && current.isDispensing) "LISTO" else current.feederStatus
                )
            }
        },
        onCommandResult = { ok, command, errorMsg ->
            if (ok) {
                if (command == "DISPENSE_NOW") {
                    _uiState.update { it.copy(feederStatus = "ENVIANDO_ORDEN...") }
                }
            } else {
                if (command == "DISPENSE_NOW") {
                    cancelDispenseTimeout()
                    _uiState.update {
                        it.copy(
                            isDispensing = false,
                            feederStatus = "LISTO",
                            snackbarMessage = errorMsg ?: "No se pudo enviar DISPENSE_NOW"
                        )
                    }
                } else if (command.startsWith("AUTH:") || command == "AUTH_CHALLENGE") {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            authError = errorMsg ?: "Error al verificar la contraseña"
                        )
                    }
                } else {
                    postSnackbar(errorMsg ?: "Error al enviar comando")
                }
            }
        }
    )

    private fun loadInitialState(): FeederUiState {
        val loadedLimitLbs = preferences.loadWeightLimitLbs()
        val loadedSchedules = preferences.loadActiveSchedules()
        val loadedCustomRoutines = preferences.loadCustomRoutines()
        val loadedRtc = preferences.loadRtcSyncedText()
        val matched = matchActiveRoutine(loadedSchedules, PRESET_ROUTINES, loadedCustomRoutines)

        return FeederUiState(
            weightLimitLbs = loadedLimitLbs,
            weightLimitGrams = lbsToGrams(loadedLimitLbs),
            selectedDogSize = matchDogSize(loadedLimitLbs),
            activeSchedules = loadedSchedules,
            activeRoutineId = matched?.id,
            activeRoutineName = resolveActiveRoutineName(loadedSchedules, matched),
            presetRoutines = PRESET_ROUTINES,
            customRoutines = loadedCustomRoutines,
            rtcSyncedText = loadedRtc
        )
    }

    fun connectToDevice(deviceName: String = "ComederoESP32") {
        repository.connect(deviceName)
    }

    fun disconnectDevice() {
        cancelDispenseTimeout()
        repository.disconnect()
    }

    fun selectDogSize(size: DogSize) {
        updateWeightLimitGrams(size.targetGrams)
    }

    fun updateWeightLimitGrams(grams: Int) {
        val clampedGrams = grams.coerceIn(MIN_WEIGHT_GRAMS, MAX_WEIGHT_GRAMS)
        val lbs = gramsToLbs(clampedGrams)
        if (!isValidFirmwareWeightLbs(lbs)) {
            postSnackbar("El peso debe estar entre $MIN_WEIGHT_GRAMS g y $MAX_WEIGHT_GRAMS g")
            return
        }

        val formattedLbs = formatLbsForFirmware(lbs)
        val roundedLbs = formattedLbs.toFloat()
        preferences.saveWeightLimitLbs(roundedLbs)

        _uiState.update { current ->
            current.copy(
                weightLimitLbs = roundedLbs,
                weightLimitGrams = clampedGrams,
                selectedDogSize = matchDogSize(roundedLbs)
            )
        }

        val currentState = _uiState.value
        if (currentState.isConnected && currentState.isAuthenticated) {
            repository.sendCommand("MAX_LBS:$formattedLbs")
        } else if (currentState.isConnected) {
            openAuthDialog("Ingresa la contraseña para aplicar cambios")
        } else {
            postSnackbar("Guardado (${clampedGrams} g)")
        }
    }

    fun dispenseNow() {
        val current = _uiState.value
        if (!current.isConnected) {
            postSnackbar("Conecta primero con ComederoESP32")
            return
        }
        if (!current.isAuthenticated) {
            openAuthDialog("Ingresa la contraseña para dispensar")
            return
        }
        if (current.isDispensing || current.feederStatus == "SIRVIENDO") {
            postSnackbar("Ya hay un dispensado en curso")
            return
        }

        _uiState.update {
            it.copy(
                isDispensing = true,
                feederStatus = "ENVIANDO_ORDEN..."
            )
        }
        startDispenseSafetyTimeout()
        repository.sendCommand("DISPENSE_NOW")
    }

    fun applyRoutine(routine: FeedingRoutine) {
        val normalized = normalizeSchedulesList(routine.schedules, MAX_SCHEDULES)
        if (normalized.isEmpty()) {
            postSnackbar("La rutina no tiene horarios válidos")
            return
        }

        preferences.saveActiveSchedules(normalized)
        _uiState.update { current ->
            current.copy(
                activeSchedules = normalized,
                activeRoutineId = routine.id,
                activeRoutineName = routine.name
            )
        }

        val currentState = _uiState.value
        if (currentState.isConnected && currentState.isAuthenticated) {
            sendSchedulesToEsp(normalized)
        } else if (currentState.isConnected) {
            openAuthDialog("Ingresa la contraseña para aplicar la rutina")
        } else {
            postSnackbar("Rutina '${routine.name}' guardada")
        }
    }

    fun saveCustomRoutine(
        id: String? = null,
        name: String,
        schedules: List<String>,
        applyNow: Boolean = true
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            postSnackbar("Ingresa un nombre para la rutina")
            return false
        }
        if (schedules.size > MAX_SCHEDULES) {
            postSnackbar("El ESP32 admite máximo $MAX_SCHEDULES horarios por rutina")
            return false
        }

        val normalized = normalizeSchedulesList(schedules, MAX_SCHEDULES)
        if (normalized.isEmpty()) {
            postSnackbar("Agrega al menos 1 horario válido (HH:MM)")
            return false
        }

        val routineId = id?.takeIf { it.isNotBlank() } ?: "custom_${UUID.randomUUID()}"
        val savedRoutine = FeedingRoutine(
            id = routineId,
            name = cleanName,
            description = "${normalized.size} ${if (normalized.size == 1) "comida" else "comidas"} al día",
            schedules = normalized,
            isPreset = false
        )

        var updatedCustomList: List<FeedingRoutine> = emptyList()
        _uiState.update { current ->
            val exists = current.customRoutines.any { it.id == routineId }
            updatedCustomList = if (exists) {
                current.customRoutines.map { if (it.id == routineId) savedRoutine else it }
            } else {
                current.customRoutines + savedRoutine
            }

            val nextSchedules = if (applyNow) normalized else current.activeSchedules
            val matched = matchActiveRoutine(nextSchedules, current.presetRoutines, updatedCustomList)

            current.copy(
                customRoutines = updatedCustomList,
                activeSchedules = nextSchedules,
                activeRoutineId = if (applyNow) savedRoutine.id else matched?.id,
                activeRoutineName = if (applyNow) savedRoutine.name else resolveActiveRoutineName(nextSchedules, matched)
            )
        }

        preferences.saveCustomRoutines(updatedCustomList)
        if (applyNow) {
            preferences.saveActiveSchedules(normalized)
            val currentState = _uiState.value
            if (currentState.isConnected && currentState.isAuthenticated) {
                sendSchedulesToEsp(normalized)
            } else if (currentState.isConnected) {
                openAuthDialog("Ingresa la contraseña para sincronizar la rutina")
            } else {
                postSnackbar("Rutina '$cleanName' guardada")
            }
        } else {
            postSnackbar("Rutina '$cleanName' guardada")
        }
        return true
    }

    fun deleteCustomRoutine(id: String) {
        var updatedCustomList: List<FeedingRoutine> = emptyList()
        _uiState.update { current ->
            updatedCustomList = current.customRoutines.filterNot { it.id == id }
            val matched = matchActiveRoutine(current.activeSchedules, current.presetRoutines, updatedCustomList)
            current.copy(
                customRoutines = updatedCustomList,
                activeRoutineId = matched?.id,
                activeRoutineName = resolveActiveRoutineName(current.activeSchedules, matched)
            )
        }
        preferences.saveCustomRoutines(updatedCustomList)
    }

    fun syncClockWithPhone() {
        val current = _uiState.value
        if (!current.isConnected) {
            postSnackbar("Conecta primero con ComederoESP32")
            return
        }
        if (!current.isAuthenticated) {
            openAuthDialog("Ingresa la contraseña para sincronizar el reloj")
            return
        }
        val nowFormatted = SimpleDateFormat("yyyy,MM,dd,HH,mm,ss", Locale.US).format(Date())
        repository.sendCommand("SET_TIME:$nowFormatted")
    }

    fun submitAuthPassword(password: String) {
        val current = _uiState.value
        if (!current.isConnected) {
            return
        }
        if (password.isEmpty()) {
            _uiState.update { it.copy(authError = "Ingresa la contraseña") }
            return
        }

        _uiState.update { it.copy(isAuthenticating = true, authError = null) }
        val nonce = authNonce
        if (!nonce.isNullOrEmpty()) {
            val hash = computeAuthHashHex(nonce, password)
            repository.sendCommand("AUTH:$hash")
        } else {
            pendingAuthPassword = password
            repository.sendCommand("AUTH_CHALLENGE")
        }
    }

    fun openAuthDialog(errorMessage: String? = null) {
        val current = _uiState.value
        if (current.isConnected && !current.isAuthenticated) {
            _uiState.update {
                it.copy(
                    showAuthDialog = true,
                    authError = errorMessage ?: it.authError
                )
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { current ->
            if (current.snackbarMessage != null) current.copy(snackbarMessage = null) else current
        }
    }

    private fun postSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun sendSchedulesToEsp(list: List<String>) {
        val payload = normalizeSchedulesList(list, MAX_SCHEDULES).joinToString(",")
        repository.sendCommand("SCHEDULES:$payload")
    }

    private fun startDispenseSafetyTimeout() {
        cancelDispenseTimeout()
        dispenseTimeoutJob = viewModelScope.launch {
            delay(DISPENSE_SAFETY_TIMEOUT_MS)
            _uiState.update { current ->
                if (current.isDispensing) {
                    current.copy(
                        isDispensing = false,
                        feederStatus = "LISTO",
                        snackbarMessage = "Sin confirmación del ESP32; control desbloqueado"
                    )
                } else {
                    current
                }
            }
        }
    }

    private fun cancelDispenseTimeout() {
        dispenseTimeoutJob?.cancel()
        dispenseTimeoutJob = null
    }

    private fun handleIncomingLine(line: String) {
        when {
            line.startsWith("CHALLENGE:") -> {
                val nonce = line.removePrefix("CHALLENGE:").trim()
                if (nonce.isNotEmpty()) {
                    authNonce = nonce
                    val queuedPassword = pendingAuthPassword
                    if (queuedPassword != null) {
                        pendingAuthPassword = null
                        val hash = computeAuthHashHex(nonce, queuedPassword)
                        repository.sendCommand("AUTH:$hash")
                    }
                }
            }

            line == "AUTH_OK" -> {
                authNonce = null
                pendingAuthPassword = null
                _uiState.update { current ->
                    current.copy(
                        isAuthenticated = true,
                        isAuthenticating = false,
                        showAuthDialog = false,
                        authError = null,
                        connectionStatus = "Conectado a ComederoESP32",
                        snackbarMessage = "Acceso verificado"
                    )
                }
            }

            line.startsWith("AUTH_FAIL") -> {
                val nextNonce = line.substringAfter("AUTH_FAIL:", "").trim()
                if (nextNonce.isNotEmpty()) {
                    authNonce = nextNonce
                }
                pendingAuthPassword = null
                _uiState.update { current ->
                    current.copy(
                        isAuthenticated = false,
                        isAuthenticating = false,
                        showAuthDialog = true,
                        authError = "Contraseña incorrecta"
                    )
                }
            }

            line == "AUTH_REQUIRED" -> {
                _uiState.update { current ->
                    current.copy(
                        isAuthenticated = false,
                        isAuthenticating = false,
                        showAuthDialog = true,
                        authError = "Ingresa la contraseña para continuar"
                    )
                }
            }

            line.startsWith("W:") -> {
                val parsed = line.removePrefix("W:").trim().toFloatOrNull()
                if (parsed != null && parsed >= 0f) {
                    _uiState.update { current ->
                        current.copy(
                            weightLbs = parsed,
                            weightGrams = lbsToGrams(parsed)
                        )
                    }
                }
            }

            line.startsWith("CFG:") -> {
                val body = line.removePrefix("CFG:")
                val parts = body.split("|", limit = 2)
                val parsedLimit = parts.getOrNull(0)?.trim()?.toFloatOrNull()
                val rawScheds = parts.getOrNull(1)?.trim().orEmpty()
                val parsedSchedules = if (rawScheds.isEmpty()) {
                    emptyList()
                } else {
                    normalizeSchedulesList(rawScheds.split(","), MAX_SCHEDULES)
                }

                if (parsedLimit != null && isValidFirmwareWeightLbs(parsedLimit)) {
                    preferences.saveWeightLimitLbs(parsedLimit)
                }
                preferences.saveActiveSchedules(parsedSchedules)

                _uiState.update { current ->
                    val effectiveLimitLbs =
                        if (parsedLimit != null && isValidFirmwareWeightLbs(parsedLimit)) {
                            parsedLimit
                        } else {
                            current.weightLimitLbs
                        }
                    val matched = matchActiveRoutine(
                        activeSchedules = parsedSchedules,
                        presets = current.presetRoutines,
                        customRoutines = current.customRoutines
                    )
                    current.copy(
                        weightLimitLbs = effectiveLimitLbs,
                        weightLimitGrams = lbsToGrams(effectiveLimitLbs),
                        selectedDogSize = matchDogSize(effectiveLimitLbs),
                        activeSchedules = parsedSchedules,
                        activeRoutineId = matched?.id,
                        activeRoutineName = resolveActiveRoutineName(parsedSchedules, matched)
                    )
                }
            }

            line.startsWith("STATUS:") -> {
                val status = line.removePrefix("STATUS:").trim()
                val isTerminal = status == "LISTO" ||
                    status == "TIEMPO_AGOTADO" ||
                    status.startsWith("LIMITE_")
                val isServing = status == "SIRVIENDO"

                if (isTerminal) {
                    cancelDispenseTimeout()
                }

                val feedback = when {
                    status.startsWith("LIMITE_") -> "El plato ya alcanzó el límite configurado"
                    status == "TIEMPO_AGOTADO" -> "Tiempo máximo de dispensado agotado"
                    status == "ERR_LIMITE" -> "Límite rechazado por ESP32 (rango >0.05 a 10.00 lbs)"
                    status == "ERR_TIME" -> "Formato de hora rechazado por ESP32"
                    else -> null
                }

                _uiState.update { current ->
                    current.copy(
                        feederStatus = status,
                        isDispensing = when {
                            isServing -> true
                            isTerminal -> false
                            else -> current.isDispensing
                        },
                        snackbarMessage = feedback ?: current.snackbarMessage
                    )
                }
            }

            line.startsWith("TIME_OK:") -> {
                val rtcTime = line.removePrefix("TIME_OK:").trim()
                preferences.saveRtcSyncedText(rtcTime)
                _uiState.update { current ->
                    current.copy(
                        rtcSyncedText = rtcTime,
                        snackbarMessage = "Reloj DS3231 sincronizado: $rtcTime"
                    )
                }
            }
        }
    }

    private fun resolveActiveRoutineName(
        activeSchedules: List<String>,
        matched: FeedingRoutine?
    ): String = when {
        matched != null -> matched.name
        activeSchedules.isEmpty() -> "Sin horarios"
        else -> "Personalizada"
    }

    override fun onCleared() {
        super.onCleared()
        cancelDispenseTimeout()
        repository.disconnect()
    }

    companion object {
        private const val DISPENSE_SAFETY_TIMEOUT_MS = 13_000L
    }
}

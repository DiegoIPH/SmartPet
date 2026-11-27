package com.example.smartpet

data class FeederUiState(
    val connectionStatus: String = "Desconectado",
    val isConnected: Boolean = false,
    val weightLbs: Float = 0.0f,
    val weightLimitLbs: Float = 0.50f,
    val feederStatus: String = "LISTO",
    val schedules: List<String> = listOf("08:00", "17:00"),
    val rtcSyncedText: String = "Sin sincronizar",
    val lastError: String? = null
)
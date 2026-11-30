package com.example.smartpet

data class FeederUiState(
    val connectionStatus: String = "Desconectado",
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isAuthenticating: Boolean = false,
    val showAuthDialog: Boolean = false,
    val authError: String? = null,
    val weightLbs: Float = 0.0f,
    val weightGrams: Int = 0,
    val weightLimitLbs: Float = FeederPreferences.DEFAULT_WEIGHT_LIMIT_LBS,
    val weightLimitGrams: Int = lbsToGrams(FeederPreferences.DEFAULT_WEIGHT_LIMIT_LBS),
    val selectedDogSize: DogSize? = matchDogSize(FeederPreferences.DEFAULT_WEIGHT_LIMIT_LBS),
    val feederStatus: String = "LISTO",
    val isDispensing: Boolean = false,
    val activeSchedules: List<String> = FeederPreferences.DEFAULT_ACTIVE_SCHEDULES,
    val activeRoutineId: String? = null,
    val activeRoutineName: String = "Personalizada",
    val presetRoutines: List<FeedingRoutine> = PRESET_ROUTINES,
    val customRoutines: List<FeedingRoutine> = emptyList(),
    val rtcSyncedText: String = FeederPreferences.DEFAULT_RTC_TEXT,
    val snackbarMessage: String? = null
) {
    val isBowlEmpty: Boolean
        get() = weightGrams <= 0
}

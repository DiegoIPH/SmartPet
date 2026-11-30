package com.example.smartpet

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object RoutineJsonCodec {
    private const val KEY_ID = "id"
    private const val KEY_NAME = "name"
    private const val KEY_DESCRIPTION = "description"
    private const val KEY_SCHEDULES = "schedules"

    fun encode(routines: List<FeedingRoutine>): String {
        val array = JSONArray()
        for (routine in routines) {
            val obj = JSONObject().apply {
                put(KEY_ID, routine.id)
                put(KEY_NAME, routine.name)
                put(KEY_DESCRIPTION, routine.description)
                val schedArray = JSONArray()
                normalizeSchedulesList(routine.schedules).forEach { schedArray.put(it) }
                put(KEY_SCHEDULES, schedArray)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(rawJson: String?): List<FeedingRoutine> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(rawJson)
            val result = mutableListOf<FeedingRoutine>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString(KEY_ID, "").trim()
                val name = obj.optString(KEY_NAME, "").trim()
                if (id.isEmpty() || name.isEmpty()) continue

                val description = obj.optString(KEY_DESCRIPTION, "").trim()
                val schedArray = obj.optJSONArray(KEY_SCHEDULES)
                val rawSchedules = mutableListOf<String>()
                if (schedArray != null) {
                    for (j in 0 until schedArray.length()) {
                        val item = schedArray.optString(j, "")
                        if (item.isNotBlank()) rawSchedules.add(item)
                    }
                }
                val normalizedSchedules = normalizeSchedulesList(rawSchedules)
                if (normalizedSchedules.isNotEmpty()) {
                    result.add(
                        FeedingRoutine(
                            id = id,
                            name = name,
                            description = description,
                            schedules = normalizedSchedules,
                            isPreset = false
                        )
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}

class FeederPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadWeightLimitLbs(): Float {
        val saved = prefs.getFloat(KEY_WEIGHT_LIMIT_LBS, DEFAULT_WEIGHT_LIMIT_LBS)
        return if (isValidFirmwareWeightLbs(saved)) saved else DEFAULT_WEIGHT_LIMIT_LBS
    }

    fun saveWeightLimitLbs(limitLbs: Float) {
        if (!isValidFirmwareWeightLbs(limitLbs)) return
        prefs.edit().putFloat(KEY_WEIGHT_LIMIT_LBS, limitLbs).apply()
    }

    fun loadActiveSchedules(): List<String> {
        val raw = prefs.getString(KEY_ACTIVE_SCHEDULES, null) ?: return DEFAULT_ACTIVE_SCHEDULES
        if (raw.isBlank()) return emptyList()
        return normalizeSchedulesList(raw.split(","))
    }

    fun saveActiveSchedules(schedules: List<String>) {
        val normalized = normalizeSchedulesList(schedules)
        prefs.edit().putString(KEY_ACTIVE_SCHEDULES, normalized.joinToString(",")).apply()
    }

    fun loadCustomRoutines(): List<FeedingRoutine> {
        val rawJson = prefs.getString(KEY_CUSTOM_ROUTINES_JSON, null)
        return RoutineJsonCodec.decode(rawJson)
    }

    fun saveCustomRoutines(routines: List<FeedingRoutine>) {
        val encoded = RoutineJsonCodec.encode(routines.filterNot { it.isPreset })
        prefs.edit().putString(KEY_CUSTOM_ROUTINES_JSON, encoded).apply()
    }

    fun loadRtcSyncedText(): String =
        prefs.getString(KEY_RTC_SYNCED_TEXT, DEFAULT_RTC_TEXT) ?: DEFAULT_RTC_TEXT

    fun saveRtcSyncedText(text: String) {
        prefs.edit().putString(KEY_RTC_SYNCED_TEXT, text).apply()
    }

    companion object {
        private const val PREFS_NAME = "smartpet_prefs"
        private const val KEY_WEIGHT_LIMIT_LBS = "weight_limit_lbs"
        private const val KEY_ACTIVE_SCHEDULES = "schedules"
        private const val KEY_CUSTOM_ROUTINES_JSON = "custom_routines_json"
        private const val KEY_RTC_SYNCED_TEXT = "rtc_synced_text"

        const val DEFAULT_WEIGHT_LIMIT_LBS = 0.50f
        const val DEFAULT_RTC_TEXT = "Sin sincronizar"
        val DEFAULT_ACTIVE_SCHEDULES = listOf("08:00", "17:00")
    }
}

package com.example.smartpet

import java.security.MessageDigest
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

const val GRAMS_PER_LB = 453.59237f
const val MAX_SCHEDULES = 5
const val MIN_WEIGHT_GRAMS = 50
const val MAX_WEIGHT_GRAMS = 1500
const val FIRMWARE_MIN_LBS_EXCLUSIVE = 0.05f
const val FIRMWARE_MAX_LBS_INCLUSIVE = 10.0f
const val DOG_SIZE_MATCH_TOLERANCE_LBS = 0.015f

enum class DogSize(
    val label: String,
    val weightRange: String,
    val targetGrams: Int
) {
    SMALL("Pequeño", "< 10 kg", 100),
    MEDIUM("Mediano", "10–25 kg", 225),
    LARGE("Grande", "> 25 kg", 400);

    val targetLbs: Float
        get() = gramsToLbs(targetGrams)

    val formattedLbs: String
        get() = formatLbsForFirmware(targetLbs)
}

data class FeedingRoutine(
    val id: String,
    val name: String,
    val description: String = "",
    val schedules: List<String>,
    val isPreset: Boolean = false
)

val PRESET_ROUTINES: List<FeedingRoutine> = listOf(
    FeedingRoutine(
        id = "preset_adult_classic",
        name = "Adulto Clásico",
        description = "2 comidas",
        schedules = listOf("08:00", "18:00"),
        isPreset = true
    ),
    FeedingRoutine(
        id = "preset_puppy_active",
        name = "Cachorro Activo",
        description = "3 comidas",
        schedules = listOf("07:30", "13:00", "19:30"),
        isPreset = true
    ),
    FeedingRoutine(
        id = "preset_controlled_diet",
        name = "Dieta Controlada",
        description = "4 comidas",
        schedules = listOf("07:00", "11:30", "16:00", "20:30"),
        isPreset = true
    ),
    FeedingRoutine(
        id = "preset_frequent_ration",
        name = "Ración Frecuente",
        description = "5 comidas",
        schedules = listOf("07:00", "10:30", "14:00", "17:30", "21:00"),
        isPreset = true
    )
)

fun gramsToLbs(grams: Int): Float = grams.coerceAtLeast(0) / GRAMS_PER_LB

fun gramsToLbs(grams: Float): Float = grams.coerceAtLeast(0f) / GRAMS_PER_LB

fun lbsToGrams(lbs: Float): Int = (lbs.coerceAtLeast(0f) * GRAMS_PER_LB).roundToInt()

fun formatLbsForFirmware(lbs: Float): String = String.format(Locale.US, "%.2f", lbs)

fun isValidFirmwareWeightLbs(lbs: Float): Boolean =
    lbs > FIRMWARE_MIN_LBS_EXCLUSIVE && lbs <= FIRMWARE_MAX_LBS_INCLUSIVE

fun matchDogSize(limitLbs: Float): DogSize? =
    DogSize.entries.firstOrNull { size ->
        abs(limitLbs - size.targetLbs) < DOG_SIZE_MATCH_TOLERANCE_LBS
    }

fun normalizeScheduleTime(raw: String): String? {
    val trimmed = raw.trim()
    val parts = trimmed.split(":")
    if (parts.size != 2) return null

    val hour = parts[0].trim().toIntOrNull() ?: return null
    val minute = parts[1].trim().toIntOrNull() ?: return null

    if (hour !in 0..23 || minute !in 0..59) return null
    return String.format(Locale.US, "%02d:%02d", hour, minute)
}

fun normalizeSchedulesList(
    rawSchedules: List<String>,
    maxCount: Int = MAX_SCHEDULES
): List<String> = rawSchedules
    .mapNotNull { normalizeScheduleTime(it) }
    .distinct()
    .sorted()
    .take(maxCount)

fun matchActiveRoutine(
    activeSchedules: List<String>,
    presets: List<FeedingRoutine> = PRESET_ROUTINES,
    customRoutines: List<FeedingRoutine> = emptyList()
): FeedingRoutine? {
    val normalizedActive = normalizeSchedulesList(activeSchedules)
    if (normalizedActive.isEmpty()) return null

    return (presets + customRoutines).firstOrNull { routine ->
        normalizeSchedulesList(routine.schedules) == normalizedActive
    }
}

fun computeAuthHashHex(nonce: String, password: String): String {
    val payload = "$nonce:$password"
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(payload.toByteArray(Charsets.UTF_8))
    return digest.joinToString(separator = "") { byte ->
        String.format(Locale.US, "%02x", byte.toInt() and 0xFF)
    }
}

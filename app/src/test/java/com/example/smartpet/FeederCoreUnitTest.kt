package com.example.smartpet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeederCoreUnitTest {

    @Test
    fun weightConversions_gramsAndLbsRoundTrip() {
        assertEquals("0.22", formatLbsForFirmware(gramsToLbs(100)))
        assertEquals("0.50", formatLbsForFirmware(gramsToLbs(225)))
        assertEquals("0.88", formatLbsForFirmware(gramsToLbs(400)))
        assertEquals(454, lbsToGrams(1.0f))
        assertEquals(0, lbsToGrams(-0.5f))
    }

    @Test
    fun firmwareWeightBounds_matchInoStrictGreaterThanPointZeroFive() {
        assertFalse(isValidFirmwareWeightLbs(0.05f))
        assertTrue(isValidFirmwareWeightLbs(0.06f))
        assertTrue(isValidFirmwareWeightLbs(10.0f))
        assertFalse(isValidFirmwareWeightLbs(10.01f))
        assertTrue(isValidFirmwareWeightLbs(gramsToLbs(MIN_WEIGHT_GRAMS)))
        assertTrue(isValidFirmwareWeightLbs(gramsToLbs(MAX_WEIGHT_GRAMS)))
    }

    @Test
    fun dogSizeMatching_survivesTwoDecimalFirmwareRounding() {
        assertEquals(DogSize.SMALL, matchDogSize(0.22f))
        assertEquals(DogSize.MEDIUM, matchDogSize(0.50f))
        assertEquals(DogSize.LARGE, matchDogSize(0.88f))
        assertNull(matchDogSize(0.65f))
    }

    @Test
    fun schedulesValidation_normalizesSortsDeduplicatesAndCapsAtFive() {
        val raw = listOf("18:0", "8:5", "25:00", "08:05", "12:30", "07:00", "21:15", "22:00", "bad")
        val normalized = normalizeSchedulesList(raw)

        assertEquals(MAX_SCHEDULES, normalized.size)
        assertEquals(listOf("07:00", "08:05", "12:30", "18:00", "21:15"), normalized)
    }

    @Test
    fun routineJsonCodec_encodesAndDecodesSafely() {
        val custom = listOf(
            FeedingRoutine(
                id = "custom_1",
                name = "Fin de semana",
                description = "3 comidas",
                schedules = listOf("19:00", "09:00", "14:00"),
                isPreset = false
            ),
            FeedingRoutine(
                id = "custom_2",
                name = "Con exceso",
                description = "Más de 5 horarios",
                schedules = listOf("06:00", "09:00", "12:00", "15:00", "18:00", "21:00"),
                isPreset = false
            )
        )

        val encoded = RoutineJsonCodec.encode(custom)
        val decoded = RoutineJsonCodec.decode(encoded)

        assertEquals(2, decoded.size)
        assertEquals("custom_1", decoded[0].id)
        assertEquals("Fin de semana", decoded[0].name)
        assertEquals(listOf("09:00", "14:00", "19:00"), decoded[0].schedules)
        assertEquals(5, decoded[1].schedules.size)
        assertEquals(emptyList<FeedingRoutine>(), RoutineJsonCodec.decode("{corrupt json"))
        assertEquals(emptyList<FeedingRoutine>(), RoutineJsonCodec.decode(null))
    }

    @Test
    fun matchActiveRoutine_matchesPresetsAndCustomWithoutOrderSensitivity() {
        val custom = listOf(
            FeedingRoutine(
                id = "custom_night",
                name = "Nocturna",
                schedules = listOf("10:00", "22:00"),
                isPreset = false
            )
        )

        val matchedPreset = matchActiveRoutine(
            activeSchedules = listOf("18:00", "8:00"),
            presets = PRESET_ROUTINES,
            customRoutines = custom
        )
        assertEquals("preset_adult_classic", matchedPreset?.id)

        val matchedCustom = matchActiveRoutine(
            activeSchedules = listOf("22:00", "10:00"),
            presets = PRESET_ROUTINES,
            customRoutines = custom
        )
        assertEquals("custom_night", matchedCustom?.id)

        val unmatched = matchActiveRoutine(
            activeSchedules = listOf("08:00", "17:00"),
            presets = PRESET_ROUTINES,
            customRoutines = custom
        )
        assertNull(unmatched)
    }

    @Test
    fun bowlEmptyState_reflectsZeroWeight() {
        assertTrue(FeederUiState(weightGrams = 0).isBowlEmpty)
        assertFalse(FeederUiState(weightGrams = 50).isBowlEmpty)
    }

    @Test
    fun authHash_matchesExpectedSha256VectorAndVariesWithNonceAndPassword() {
        val hash = computeAuthHashHex("0123456789abcdef", "gato123")
        assertEquals(64, hash.length)
        assertEquals(
            "7fe83b9171212766d2f5f8ba2e52f9cc66327135b5c98a90ff17cd80dc8dd0de",
            hash
        )
        assertFalse(hash == computeAuthHashHex("0123456789abcdef", "otraClave"))
        assertFalse(hash == computeAuthHashHex("fedcba9876543210", "gato123"))
    }
}

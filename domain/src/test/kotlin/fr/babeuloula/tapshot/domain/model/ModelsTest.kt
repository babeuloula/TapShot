package fr.babeuloula.tapshot.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

class ModelsTest {
    @Test
    fun `counts two or three taps, three by default`() {
        assertEquals(2, TapCount.TWO.taps)
        assertEquals(3, TapCount.THREE.taps)
        assertEquals(TapCount.THREE, TapCount.DEFAULT)
    }

    @Test
    fun `lowers the threshold as the sensitivity rises`() {
        val multipliers = (Sensitivity.MIN_STEP..Sensitivity.MAX_STEP).map { Sensitivity(it).thresholdMultiplier }

        assertEquals(listOf(1.4f, 1.2f, 1f, 0.85f, 0.7f), multipliers)
        assertEquals(1f, Sensitivity.DEFAULT.thresholdMultiplier)
    }

    @Test
    fun `has five sensitivity steps`() {
        assertThrows<IllegalArgumentException> { Sensitivity(-1) }
        assertThrows<IllegalArgumentException> { Sensitivity(5) }
    }

    @Test
    fun `refuses an inconsistent calibration`() {
        val at = Instant.parse("2026-12-04T10:00:00Z")

        assertThrows<IllegalArgumentException> { CalibrationResult(0f, 0.1f, 400.milliseconds, TapCount.THREE, at) }
        assertThrows<IllegalArgumentException> { CalibrationResult(3f, -1f, 400.milliseconds, TapCount.THREE, at) }
        assertThrows<IllegalArgumentException> { CalibrationResult(3f, 0.1f, 800.milliseconds, TapCount.THREE, at) }
    }

    @Test
    fun `enables the gesture, the vibration and every gate by default`() {
        val settings = Settings()

        assertTrue(settings.enabled)
        assertEquals(TapCount.THREE, settings.tapCount)
        assertEquals(Sensitivity.DEFAULT, settings.sensitivity)
        assertTrue(settings.hapticEnabled)
        assertEquals(GateId.entries.toSet(), settings.enabledGates)
        assertNull(settings.calibration)
        assertFalse(settings.onboardingDone)
    }

    @Test
    fun `derives the detection config from the settings`() {
        val settings = Settings(tapCount = TapCount.TWO, sensitivity = Sensitivity(4))

        assertEquals(DetectionConfig.from(TapCount.TWO, Sensitivity(4), calibration = null), settings.detectionConfig())
    }

    @Test
    fun `a calibration made for the other number of taps is outdated`() {
        val calibration =
            CalibrationResult(3f, 0.1f, 400.milliseconds, TapCount.TWO, Instant.parse("2026-12-04T10:00:00Z"))

        assertFalse(Settings(tapCount = TapCount.TWO).calibrationOutdated)
        assertFalse(Settings(tapCount = TapCount.TWO, calibration = calibration).calibrationOutdated)
        assertTrue(Settings(tapCount = TapCount.THREE, calibration = calibration).calibrationOutdated)
    }
}

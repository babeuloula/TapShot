package fr.babeuloula.tapshot.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class DetectionConfigTest {
    @Test
    fun `starts from the values of the specification`() {
        val config = DetectionConfig()

        assertEquals(TapCount.THREE, config.tapCount)
        assertEquals(100.milliseconds, config.minGap)
        assertEquals(450.milliseconds, config.maxGap)
        assertEquals(20.milliseconds, config.maxRise)
        assertEquals(40.milliseconds, config.maxFall)
        assertEquals(2f, config.zDominance)
        assertEquals(80.milliseconds, config.refractory)
        assertEquals(300.milliseconds, config.quietWindow)
        assertEquals(3f, config.quietFactor)
        assertEquals(1.5.seconds, config.cooldown)
        assertEquals(1, config.backTapSign)
    }

    @Test
    fun `applies the sensitivity to the threshold`() {
        assertEquals(4f, DetectionConfig(threshold = 4f).effectiveThreshold)
        assertEquals(5.6f, DetectionConfig(threshold = 4f, sensitivity = Sensitivity(0)).effectiveThreshold, 1e-6f)
        assertEquals(2.8f, DetectionConfig(threshold = 4f, sensitivity = Sensitivity(4)).effectiveThreshold, 1e-6f)
    }

    @Test
    fun `refuses a max gap outside 250 to 700 ms`() {
        assertThrows<IllegalArgumentException> { DetectionConfig(maxGap = 249.milliseconds) }
        assertThrows<IllegalArgumentException> { DetectionConfig(maxGap = 701.milliseconds) }
        DetectionConfig(maxGap = 250.milliseconds)
        DetectionConfig(maxGap = 700.milliseconds)
    }

    @Test
    fun `refuses inconsistent values`() {
        assertThrows<IllegalArgumentException> { DetectionConfig(threshold = 0f) }
        assertThrows<IllegalArgumentException> { DetectionConfig(noiseFloor = -0.1f) }
        assertThrows<IllegalArgumentException> { DetectionConfig(backTapSign = 0) }
    }

    @Test
    fun `uses the default values without calibration`() {
        val config = DetectionConfig.from(TapCount.TWO, Sensitivity(3), calibration = null)

        assertEquals(TapCount.TWO, config.tapCount)
        assertEquals(Sensitivity(3), config.sensitivity)
        assertEquals(DetectionConfig.DEFAULT_THRESHOLD, config.threshold)
        assertEquals(DetectionConfig.DEFAULT_NOISE_FLOOR, config.noiseFloor)
        assertEquals(DetectionConfig.DEFAULT_MAX_GAP, config.maxGap)
    }

    @Test
    fun `uses the whole calibration made for the same tap count`() {
        val config = DetectionConfig.from(TapCount.THREE, Sensitivity.DEFAULT, calibration(TapCount.THREE))

        assertEquals(4.5f, config.threshold)
        assertEquals(0.12f, config.noiseFloor)
        assertEquals(380.milliseconds, config.maxGap)
    }

    @Test
    fun `keeps the threshold but not the rhythm of a calibration made for the other tap count`() {
        val config = DetectionConfig.from(TapCount.TWO, Sensitivity.DEFAULT, calibration(TapCount.THREE))

        assertEquals(4.5f, config.threshold)
        assertEquals(0.12f, config.noiseFloor)
        assertEquals(DetectionConfig.DEFAULT_MAX_GAP, config.maxGap)
    }

    private fun calibration(tapCount: TapCount) =
        CalibrationResult(
            threshold = 4.5f,
            noiseFloor = 0.12f,
            maxGap = 380.milliseconds,
            tapCount = tapCount,
            calibratedAt = Instant.parse("2026-12-04T10:00:00Z"),
        )
}

package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.fixtures.FixedClock
import fr.babeuloula.tapshot.domain.fixtures.Signal
import fr.babeuloula.tapshot.domain.fixtures.aCalibrationSession
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.model.CalibrationOutcome
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.TapCount
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Calibration sur signaux synthétiques (SPEC §3.4) : seuil, bruit de fond et intervalle maximal. */
class CalibrationCalculatorTest {
    private val now = Instant.parse("2026-12-04T10:00:00Z")
    private val calculator = CalibrationCalculator(FixedClock(now))

    @ParameterizedTest
    @EnumSource(TapCount::class)
    fun `calibrates the configured gesture`(tapCount: TapCount) {
        val result = calibrated(aCalibrationSession(taps = tapCount.taps), tapCount)

        assertEquals(tapCount, result.tapCount)
        assertEquals(now, result.calibratedAt)
    }

    @Test
    fun `measures the noise of the phone held still`() {
        val quiet = calibrated(aCalibrationSession(taps = 2), still = stillNoise(3.seconds, noise = 0.05f))
        val shaky = calibrated(aCalibrationSession(taps = 2), still = stillNoise(3.seconds, noise = 0.2f))

        // Écart-type de la norme sur trois axes : √3 × le bruit de chaque axe.
        assertEquals(0.087f, quiet.noiseFloor, 0.02f)
        assertEquals(0.35f, shaky.noiseFloor, 0.07f)
    }

    @Test
    fun `strong taps give a high threshold, at 60 percent of their amplitude`() {
        val strong = calibrated(aCalibrationSession(taps = 2, amplitudeOf = { 10f }))

        assertEquals(6f, strong.threshold, 0.6f)
    }

    @Test
    fun `weak taps give a low threshold that still catches them`() {
        val weak = calibrated(aCalibrationSession(taps = 2, amplitudeOf = { 2f }))

        assertEquals(1.2f, weak.threshold, 0.15f)
        assertTrue(weak.threshold < DetectionConfig.DEFAULT_THRESHOLD)
    }

    @Test
    fun `the threshold follows the weakest taps, at the 20th percentile`() {
        // Un geste faible (3) sur cinq : il fait le 20e centile, les quatre autres sont forts (8).
        val result = calibrated(aCalibrationSession(taps = 2, amplitudeOf = { if (it == 0) 3f else 8f }))

        assertEquals(1.8f, result.threshold, 0.2f)
    }

    @Test
    fun `a high noise raises the threshold above the taps share`() {
        val noisy = stillNoise(3.seconds, noise = 0.6f)

        val result = calibrated(aCalibrationSession(taps = 2), still = noisy)

        assertEquals(result.noiseFloor * CalibrationCalculator.NOISE_FACTOR, result.threshold, 0.001f)
        assertTrue(result.threshold > 0.6f * 6f)
    }

    @Test
    fun `taps lost in a high noise make the calibration fail`() {
        val outcome =
            calculator.calculate(
                stillNoise(3.seconds, noise = 0.6f).samples(),
                aCalibrationSession(taps = 2, amplitudeOf = { 2f }).samples(),
                TapCount.TWO,
            )

        assertEquals(CalibrationOutcome.NotEnoughGestures(0, CalibrationCalculator.MIN_GESTURES), outcome)
    }

    @Test
    fun `the max gap is the largest gap observed plus 30 percent`() {
        val irregular = aCalibrationSession(taps = 3, gapOf = { listOf(250, 300, 420, 280, 350)[it].milliseconds })

        assertEquals(546.0, calibrated(irregular, TapCount.THREE).maxGap.inWholeMilliseconds.toDouble(), 10.0)
    }

    @Test
    fun `the max gap is bounded`() {
        val fast = aCalibrationSession(taps = 2, gapOf = { 150.milliseconds })
        val slow = aCalibrationSession(taps = 2, gapOf = { 650.milliseconds })

        assertEquals(DetectionConfig.MAX_GAP_RANGE.start, calibrated(fast).maxGap)
        assertEquals(DetectionConfig.MAX_GAP_RANGE.endInclusive, calibrated(slow).maxGap)
    }

    @Test
    fun `fails without enough complete gestures`() {
        val outcome = calculate(aCalibrationSession(taps = 2, gestures = 2))

        assertEquals(CalibrationOutcome.NotEnoughGestures(2, 3), outcome)
    }

    @Test
    fun `gestures with another number of taps do not count`() {
        // Gestes de 2 taps alors qu'on calibre 3 taps.
        val outcome = calculate(aCalibrationSession(taps = 2), TapCount.THREE)

        assertEquals(CalibrationOutcome.NotEnoughGestures(0, 3), outcome)
    }

    @Test
    fun `three complete gestures out of five are enough`() {
        // Les gestes 1 et 3 sont trop faibles pour être vus : il en reste trois.
        val outcome = calculate(aCalibrationSession(taps = 2, amplitudeOf = { if (it % 2 == 1) 0.1f else 6f }))

        assertTrue(outcome is CalibrationOutcome.Calibrated)
    }

    @Test
    fun `the sensitivity multiplies the calibrated threshold without a new calibration`() {
        val result = calibrated(aCalibrationSession(taps = 2))

        Sensitivity.MIN_STEP.rangeTo(Sensitivity.MAX_STEP).map(::Sensitivity).forEach { sensitivity ->
            val config = DetectionConfig.from(TapCount.TWO, sensitivity, result)
            assertEquals(result.threshold * sensitivity.thresholdMultiplier, config.effectiveThreshold, 0.0001f)
        }
    }

    @Test
    fun `a still phone without samples keeps a minimal noise floor`() {
        val result = calibrated(aCalibrationSession(taps = 2), still = stillNoise(0.seconds, noise = 0f))

        assertEquals(CalibrationCalculator.MIN_NOISE_FLOOR, result.noiseFloor)
    }

    @Test
    fun `the noise of the taps step is not taken for taps, even when the still phone was quieter`() {
        val result =
            calibrated(aCalibrationSession(taps = 2, noise = 0.15f), still = stillNoise(3.seconds, noise = 0.01f))

        assertEquals(3.6f, result.threshold, 0.4f)
    }

    @Test
    fun `takes the nearest rank percentile`() {
        val values = listOf(5f, 1f, 4f, 2f, 3f, 6f, 7f, 8f, 9f, 10f)

        assertEquals(2f, percentile(values, 0.2))
        assertEquals(1f, percentile(values, 0.0))
        assertEquals(10f, percentile(values, 1.0))
        assertEquals(3f, percentile(listOf(3f), 0.2))
        assertThrows(IllegalArgumentException::class.java) { percentile(emptyList(), 0.2) }
    }

    private fun calculate(
        session: Signal,
        tapCount: TapCount = TapCount.TWO,
        still: Signal = stillNoise(3.seconds),
    ): CalibrationOutcome = calculator.calculate(still.samples(), session.samples(), tapCount)

    private fun calibrated(
        session: Signal,
        tapCount: TapCount = TapCount.TWO,
        still: Signal = stillNoise(3.seconds),
    ): CalibrationResult {
        val outcome = calculate(session, tapCount, still)
        assertTrue(outcome is CalibrationOutcome.Calibrated, "Expected a calibration, got $outcome")
        return (outcome as CalibrationOutcome.Calibrated).result
    }
}

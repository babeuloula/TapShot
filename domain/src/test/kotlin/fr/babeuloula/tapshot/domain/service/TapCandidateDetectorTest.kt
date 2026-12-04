package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.fixtures.Gravity
import fr.babeuloula.tapshot.domain.fixtures.Signal
import fr.babeuloula.tapshot.domain.fixtures.TapSide
import fr.babeuloula.tapshot.domain.fixtures.aTap
import fr.babeuloula.tapshot.domain.fixtures.handRotation
import fr.babeuloula.tapshot.domain.fixtures.screenTyping
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.fixtures.walking
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Critères d'un tap candidat (SPEC §3.2), sur signaux synthétiques à 200 Hz. */
class TapCandidateDetectorTest {
    private val config = DetectionConfig(threshold = 3f)

    @Test
    fun `a sharp back tap gives one candidate at its peak`() {
        val taps = detect(background() + aTap(at = 1.seconds, amplitude = 6f))

        assertEquals(1, taps.size)
        assertEquals(1.005.seconds.inWholeNanoseconds, taps.single().peakNanos)
        assertEquals(6f, taps.single().amplitude, 0.5f)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 1, 2, 3, 4])
    fun `a back tap is found whatever its phase against the sampling`(offsetMs: Int) {
        val taps = detect(background() + aTap(at = (1000 + offsetMs).milliseconds, amplitude = 6f))

        assertEquals(1, taps.size)
    }

    @Test
    fun `two taps 200 ms apart give two candidates`() {
        val taps = detect(background() + aTap(at = 1.seconds) + aTap(at = 1.2.seconds))

        assertEquals(2, taps.size)
    }

    @Test
    fun `a broad peak from walking gives nothing`() {
        assertEquals(emptyList<DetectedTap>(), detect(walking(5.seconds)))
    }

    @Test
    fun `a tap on the screen gives nothing, even its rebounds`() {
        assertEquals(
            emptyList<DetectedTap>(),
            detect(background() + aTap(at = 1.seconds, amplitude = 8f, side = TapSide.SCREEN)),
        )
    }

    @Test
    fun `typing on the keyboard gives nothing`() {
        assertEquals(emptyList<DetectedTap>(), detect(screenTyping(5.seconds)))
    }

    @Test
    fun `a rebound within 80 ms belongs to the same tap`() {
        val taps = detect(background() + aTap(at = 1.seconds, amplitude = 6f) + aTap(at = 1.05.seconds, amplitude = 6f))

        assertEquals(1, taps.size)
    }

    @Test
    fun `a tap while the phone is turning in the hand gives nothing`() {
        val shaken = background() + handRotation(1.seconds, start = 500.milliseconds) + aTap(at = 1.seconds)

        assertEquals(emptyList<DetectedTap>(), detect(shaken))
    }

    @Test
    fun `a shock too weak for the threshold gives nothing`() {
        assertEquals(emptyList<DetectedTap>(), detect(background() + aTap(at = 1.seconds, amplitude = 2.5f)))
    }

    @Test
    fun `a higher sensitivity catches a weaker tap`() {
        val weak = background() + aTap(at = 1.seconds, amplitude = 2.5f)

        assertEquals(1, detect(weak, config.copy(sensitivity = Sensitivity(4))).size)
        assertEquals(0, detect(weak, config.copy(sensitivity = Sensitivity(0))).size)
    }

    @Test
    fun `a shock spread over every axis gives nothing`() {
        val sideways =
            Signal(
                start = 1.seconds,
                end = 1.06.seconds,
                acceleration = { t -> aTap(at = 1.seconds).accelerationAt(t).let { it.copy(x = it.z) } },
                rotation = { fr.babeuloula.tapshot.domain.fixtures.Vector3.ZERO },
            )

        assertEquals(emptyList<DetectedTap>(), detect(background() + sideways))
    }

    @Test
    fun `a tap is still found without gyroscope`() {
        val taps = detect(background() + aTap(at = 1.seconds), withGyroscope = false)

        assertEquals(1, taps.size)
    }

    @Test
    fun `a tap on a phone lying flat is a candidate too, the flat gate decides later`() {
        val taps = detect(background() + aTap(at = 1.seconds), gravity = Gravity.FLAT)

        assertEquals(1, taps.size)
    }

    @Test
    fun `a tap is still found when the sensors deliver at 100 Hz`() {
        // À 100 Hz, un échantillon sur deux tombe sur un pic de l'oscillation synthétique de 50 Hz.
        val taps = detect(background() + aTap(at = 1.005.seconds, amplitude = 6f), rateHz = 100)

        assertEquals(1, taps.size)
    }

    @Nested
    inner class QuietBefore {
        @Test
        fun `measures a low energy when the phone was still`() {
            val tap = detect(background() + aTap(at = 1.seconds)).single()

            assertTrue(tap.precedingEnergy < 0.2f, "${tap.precedingEnergy}")
        }

        @Test
        fun `measures a high energy when the phone was moving`() {
            val tap =
                detect(
                    background() +
                        walking(
                            700.milliseconds,
                            start = 250.milliseconds,
                            impact = 2f,
                        ) + aTap(at = 1.seconds),
                ).single()

            assertTrue(tap.precedingEnergy > 0.6f, "${tap.precedingEnergy}")
        }
    }

    @Test
    fun `forgets everything after a reset`() {
        val detector = TapCandidateDetector(config)
        (background() + aTap(at = 1.seconds)).samples().take(201).forEach(detector::onSample)
        detector.reset()

        val taps =
            (
                background() +
                    aTap(
                        at = 1.seconds,
                    )
            ).samples(originNanos = 5_000_000_000L).mapNotNull(detector::onSample)

        assertEquals(1, taps.size)
    }

    @Test
    fun `ignores proximity samples`() {
        val detector = TapCandidateDetector(config)

        assertEquals(null, detector.onSample(SensorSample(SensorType.PROXIMITY, 0L, 0f, 0f, 0f)))
    }

    private fun background() = stillNoise(2.seconds)

    private fun detect(
        signal: Signal,
        detectionConfig: DetectionConfig = config,
        withGyroscope: Boolean = true,
        gravity: fr.babeuloula.tapshot.domain.fixtures.Vector3 = Gravity.IN_HAND,
        rateHz: Int = Signal.SAMPLE_RATE_HZ,
    ): List<DetectedTap> {
        val detector = TapCandidateDetector(detectionConfig)
        return signal
            .samples(
                rateHz = rateHz,
                gravity = gravity,
                withGyroscope = withGyroscope,
            ).mapNotNull(detector::onSample)
    }
}

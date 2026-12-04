package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Vérifie la forme des scénarios synthétiques, dont dépendent tous les tests de détection (SPEC §10). */
class SignalsTest {
    @Test
    fun `a back tap peaks towards the user 5 ms after it starts`() {
        val tap = aTap(at = 100.milliseconds, amplitude = 6f)

        assertEquals(6f, tap.accelerationAt(105.milliseconds).z, 1e-4f)
        assertEquals(0f, tap.accelerationAt(100.milliseconds).z, 1e-4f)
    }

    @Test
    fun `a screen tap peaks away from the user`() {
        val tap = aTap(at = 0.milliseconds, amplitude = 6f, side = TapSide.SCREEN)

        assertEquals(-6f, tap.accelerationAt(5.milliseconds).z, 1e-4f)
    }

    @Test
    fun `a tap is sharp, damped and dominant on Z`() {
        val tap = aTap(at = 0.milliseconds, amplitude = 6f)

        assertEquals(0f, tap.accelerationAt(10.milliseconds).z, 1e-4f)
        assertTrue(abs(tap.accelerationAt(15.milliseconds).z) < 3f)
        assertTrue(abs(tap.accelerationAt(55.milliseconds).z) < 0.06f)
        val peak = tap.accelerationAt(5.milliseconds)
        assertTrue(peak.z >= 2 * maxOf(abs(peak.x), abs(peak.y)))
        assertTrue(abs(tap.rotationAt(5.milliseconds).x) < 0.5f)
    }

    @Test
    fun `still noise has the requested spread`() {
        val z = accelerometer(stillNoise(5.seconds, noise = 0.1f).samples(gravity = Vector3.ZERO)).map { it.z }

        assertEquals(0.1, standardDeviation(z), 0.01)
    }

    @Test
    fun `walking gives broad impacts, stronger on Y than on Z, with rotation`() {
        val walk = walking(2.seconds)
        val impactStart = Duration.ZERO

        val risingFor = (0..40 step 5).map { walk.accelerationAt(impactStart + it.milliseconds).y }
        assertTrue(risingFor.zipWithNext().all { (a, b) -> b >= a }, "$risingFor")
        val peak = walk.accelerationAt(40.milliseconds)
        assertTrue(peak.y > peak.z)
        assertTrue(walk.rotationAt(125.milliseconds).x > 0.5f)
    }

    @Test
    fun `typing taps the screen several times per second`() {
        val typing = screenTyping(2.seconds)
        val firstLobes = accelerometer(typing.samples(gravity = Vector3.ZERO)).filter { abs(it.z) > 2.5f }

        assertTrue(firstLobes.isNotEmpty())
        assertTrue(typing.accelerationAt(5.milliseconds).z < -4f)
        val strokes = firstLobes.map { it.timestampNanos / 100_000_000L }.toSet().size
        assertTrue(strokes in 10..14, "$strokes strokes")
    }

    @Test
    fun `a gesture is a quiet start followed by evenly spaced back taps`() {
        val gesture = aGesture(count = 3, firstAt = 1.seconds, gap = 300.milliseconds)

        listOf(1005, 1305, 1605).forEach { assertEquals(6f, gesture.accelerationAt(it.milliseconds).z, 0.5f) }
        assertTrue(abs(gesture.accelerationAt(900.milliseconds).z) < 0.5f)
        assertEquals(2.9.seconds, gesture.end)
    }

    @Test
    fun `a calibration session places its gestures one after the other`() {
        val session =
            aCalibrationSession(taps = 2, gestures = 3, gapOf = { 200.milliseconds * (it + 1) }, between = 1.seconds)

        // Gestes à 1 s (écart 200 ms), 2,2 s (400 ms) puis 3,6 s (600 ms).
        listOf(1005, 1205, 2205, 2605, 3605, 4205).forEach {
            assertEquals(6f, session.accelerationAt(it.milliseconds).z, 0.5f)
        }
        assertEquals(5.2.seconds, session.end)
    }

    private fun accelerometer(samples: List<SensorSample>) = samples.filter { it.type == SensorType.ACCELEROMETER }

    private fun standardDeviation(values: List<Float>): Double {
        val mean = values.average()
        return sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size)
    }
}

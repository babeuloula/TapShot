package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.SensorType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Vérifie l'échantillonnage des signaux synthétiques : durée, fréquence, gravité, horodatages. */
class SignalTest {
    @Test
    fun `samples the accelerometer and the gyroscope at 200 Hz`() {
        val samples = stillNoise(2.seconds).samples()

        assertEquals(400, samples.count { it.type == SensorType.ACCELEROMETER })
        assertEquals(400, samples.count { it.type == SensorType.GYROSCOPE })
        val accelerometer = samples.filter { it.type == SensorType.ACCELEROMETER }.map { it.timestampNanos }
        assertEquals(setOf(5_000_000L), accelerometer.zipWithNext { a, b -> b - a }.toSet())
    }

    @Test
    fun `interleaves the sensors in timestamp order`() {
        val samples = stillNoise(50.milliseconds).samples()

        assertEquals(samples.sortedBy { it.timestampNanos }, samples)
        assertEquals(
            listOf(SensorType.ACCELEROMETER, SensorType.GYROSCOPE).let { pair -> List(10) { pair }.flatten() },
            samples.map { it.type },
        )
    }

    @Test
    fun `adds gravity to the accelerometer only`() {
        val samples = stillNoise(1.seconds, noise = 0f, rotationNoise = 0f).samples(gravity = Gravity.FLAT)

        assertTrue(samples.filter { it.type == SensorType.ACCELEROMETER }.all { it.z == Gravity.G && it.x == 0f })
        assertTrue(samples.filter { it.type == SensorType.GYROSCOPE }.all { it.z == 0f })
    }

    @Test
    fun `can leave the gyroscope out and start at any timestamp`() {
        val samples = stillNoise(100.milliseconds).samples(withGyroscope = false, originNanos = 1_000L)

        assertTrue(samples.all { it.type == SensorType.ACCELEROMETER })
        assertEquals(1_000L, samples.first().timestampNanos)
    }

    @Test
    fun `combined signals cover the union of their spans`() {
        val signal = stillNoise(1.seconds) + aTap(at = 2.seconds)

        assertEquals(0.seconds, signal.start)
        assertEquals(2.seconds + TAP_DURATION, signal.end)
        assertEquals(Vector3.ZERO, signal.accelerationAt(1.5.seconds))
    }

    @Test
    fun `is reproducible`() {
        assertEquals(stillNoise(1.seconds).samples(), stillNoise(1.seconds).samples())
    }
}

package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.fixtures.Gravity
import fr.babeuloula.tapshot.domain.fixtures.aTap
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class HighPassFilterTest {
    @Test
    fun `removes gravity`() {
        val filter = HighPassFilter(cutoffHz = 5f)
        val filtered =
            accelerometer(
                stillNoise(2.seconds, noise = 0f).samples(gravity = Gravity.IN_HAND),
            ).map(filter::filter)

        assertTrue(filtered.all { abs(it.x) < 1e-4f && abs(it.y) < 1e-4f && abs(it.z) < 1e-4f })
    }

    @Test
    fun `starts from zero then forgets a change of orientation`() {
        val filter = HighPassFilter(cutoffHz = 5f)
        val first = filter.filter(accel(0L, z = 9.81f))
        filter.filter(accel(5_000_000L, z = 0f))
        val settled = (2..200).map { filter.filter(accel(it * 5_000_000L, z = 0f)) }.last()

        assertEquals(0f, first.z)
        assertTrue(abs(settled.z) < 0.01f, "${settled.z}")
    }

    @Test
    fun `lets a tap through with little loss`() {
        val filter = HighPassFilter(cutoffHz = 2f)
        val signal = stillNoise(1.seconds, noise = 0f) + aTap(at = 500.milliseconds, amplitude = 6f)
        val peak = accelerometer(signal.samples()).map(filter::filter).maxOf { it.z }

        assertEquals(6f, peak, 0.5f)
    }

    @Test
    fun `stays correct when samples arrive late or twice`() {
        val filter = HighPassFilter(cutoffHz = 5f)
        filter.filter(accel(0L, z = 9.81f))
        val repeated = filter.filter(accel(0L, z = 10.81f))
        val late = filter.filter(accel(500_000_000L, z = 9.81f))

        assertEquals(1f, repeated.z, 1e-4f)
        assertTrue(abs(late.z) < 0.01f, "${late.z}")
    }

    @Test
    fun `starts again from the next sample after a reset`() {
        val filter = HighPassFilter(cutoffHz = 5f)
        filter.filter(accel(0L, z = 9.81f))
        filter.reset()

        assertEquals(0f, filter.filter(accel(10_000_000L, z = 3f)).z)
    }

    @Test
    fun `needs a positive cutoff`() {
        assertThrows<IllegalArgumentException> { HighPassFilter(cutoffHz = 0f) }
    }

    private fun accel(
        t: Long,
        z: Float,
    ) = SensorSample(SensorType.ACCELEROMETER, t, 0f, 0f, z)

    private fun accelerometer(samples: List<SensorSample>) = samples.filter { it.type == SensorType.ACCELEROMETER }
}

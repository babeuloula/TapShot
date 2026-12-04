package fr.babeuloula.tapshot.domain.service

import fr.babeuloula.tapshot.domain.fixtures.Gravity
import fr.babeuloula.tapshot.domain.fixtures.Signal
import fr.babeuloula.tapshot.domain.fixtures.Vector3
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.fixtures.aProximitySample
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.model.DetectionConfig
import fr.babeuloula.tapshot.domain.model.Posture
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

/** Position du téléphone pour les garde-fous « poche » et « à plat » (SPEC §3.5, ADR 0007). */
class PostureTrackerTest {
    private val config = DetectionConfig()

    @Test
    fun `a phone lying still on a table is flat`() {
        assertTrue(postureAfter(onTable(), gravity = Gravity.FLAT).isLyingFlat)
    }

    @Test
    fun `a phone lying face down is flat too`() {
        assertTrue(postureAfter(onTable(), gravity = Vector3(0f, 0f, -Gravity.G)).isLyingFlat)
    }

    @Test
    fun `taps on a phone lying on the table keep it flat`() {
        val gesture = aGesture(count = 3) + stillNoise(3.seconds, noise = 0.02f, rotationNoise = 0.002f)

        assertTrue(postureAfter(gesture, gravity = Gravity.FLAT).isLyingFlat)
    }

    @Test
    fun `a phone held in the hand is not flat`() {
        assertFalse(postureAfter(stillNoise(3.seconds), gravity = Gravity.IN_HAND).isLyingFlat)
    }

    @Test
    fun `a phone held almost flat in a trembling hand is not flat`() {
        val trembling = stillNoise(3.seconds, rotationNoise = 0.08f)

        assertFalse(postureAfter(trembling, gravity = Gravity.FLAT).isLyingFlat)
    }

    @Test
    fun `without gyroscope a moving phone is not flat, a still one is`() {
        assertTrue(postureAfter(onTable(), gravity = Gravity.FLAT, withGyroscope = false).isLyingFlat)
        assertFalse(
            postureAfter(
                stillNoise(3.seconds, noise = 0.5f),
                gravity = Gravity.FLAT,
                withGyroscope = false,
            ).isLyingFlat,
        )
    }

    @Test
    fun `needs a whole stillness window before saying flat`() {
        assertFalse(
            postureAfter(
                stillNoise(0.5.seconds, noise = 0.02f, rotationNoise = 0.002f),
                gravity = Gravity.FLAT,
            ).isLyingFlat,
        )
    }

    @Test
    fun `follows the proximity sensor, unknown until it measures`() {
        val tracker = PostureTracker(config)
        assertNull(tracker.posture(0L).proximityNear)

        tracker.onSample(aProximitySample(1L, near = true))
        assertEquals(true, tracker.posture(2L).proximityNear)

        tracker.onSample(aProximitySample(3L, near = false))
        assertEquals(false, tracker.posture(4L).proximityNear)
    }

    @Test
    fun `knows nothing before any sample`() {
        assertEquals(Posture.UNKNOWN, PostureTracker(config).posture(0L))
    }

    private fun onTable() = stillNoise(3.seconds, noise = 0.02f, rotationNoise = 0.002f)

    private fun postureAfter(
        signal: Signal,
        gravity: Vector3,
        withGyroscope: Boolean = true,
    ): Posture {
        val tracker = PostureTracker(config)
        val samples = signal.samples(gravity = gravity, withGyroscope = withGyroscope)
        samples.forEach(tracker::onSample)
        return tracker.posture(samples.last().timestampNanos)
    }
}

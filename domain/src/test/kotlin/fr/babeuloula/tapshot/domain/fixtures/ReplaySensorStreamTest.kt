package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.SensorType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class ReplaySensorStreamTest {
    private val samples =
        stillNoise(100.milliseconds).samples(withGyroscope = false) + aProximitySample(100_000_000L, near = true)

    @Test
    fun `replays the samples in order, at the pace of their timestamps`() =
        runTest {
            val received = ReplaySensorStream(samples).samples().take(samples.size).toList()

            assertEquals(samples, received)
            assertEquals(100L, testScheduler.currentTime)
        }

    @Test
    fun `stays open once the trace is over`() =
        runTest {
            var completed = false
            val job =
                launch {
                    ReplaySensorStream(samples, realTime = false).samples().collect {}
                    completed = true
                }
            testScheduler.advanceUntilIdle()

            assertFalse(completed)
            job.cancel()
        }

    @Test
    fun `declares the sensors found in the trace`() {
        assertEquals(
            setOf(SensorType.ACCELEROMETER, SensorType.PROXIMITY),
            ReplaySensorStream(samples).availableSensors(),
        )
    }
}

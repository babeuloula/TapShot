package fr.babeuloula.tapshot.debug.replay

import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTrace
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceScenario
import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.model.TapCount
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class SwitchableSensorStreamTest {
    private val device = FakeSensorStream(setOf(SensorType.ACCELEROMETER))
    private val stream = SwitchableSensorStream(device)
    private val trace =
        SensorTrace(TraceScenario.WALKING, TapCount.THREE, 0, "test", stillNoise(20.milliseconds).samples())

    @Test
    fun `listens to the device sensors by default`() =
        runTest {
            val received = mutableListOf<SensorSample>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { stream.samples().collect { received += it } }

            device.send(trace.samples)
            job.cancel()

            assertEquals(trace.samples, received)
            assertNull(stream.replaying.value)
        }

    @Test
    fun `replays a trace instead of the device, then goes back to the device`() =
        runTest {
            val received = mutableListOf<SensorSample>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { stream.samples().collect { received += it } }

            stream.replay("walking.csv", trace)
            testScheduler.advanceUntilIdle()
            assertFalse(device.isListening)
            assertEquals("walking.csv", stream.replaying.value?.name)

            stream.useDevice()
            assertTrue(device.isListening)
            job.cancel()

            assertEquals(trace.samples, received)
        }

    @Test
    fun `declares the sensors of the device`() {
        assertEquals(setOf(SensorType.ACCELEROMETER), stream.availableSensors())
    }
}

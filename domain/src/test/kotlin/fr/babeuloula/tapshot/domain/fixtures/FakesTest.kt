package fr.babeuloula.tapshot.domain.fixtures

import app.cash.turbine.test
import fr.babeuloula.tapshot.domain.gate.GateContext
import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Posture
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

/** Les fakes des ports respectent le contrat de leur port, sinon les tests qui s'y fient mentiraient. */
@OptIn(ExperimentalCoroutinesApi::class)
class FakesTest {
    @Test
    fun `the fake sensors deliver samples only to whoever listens`() =
        runTest {
            val sensors = FakeSensorStream()
            val samples = stillNoise(10.milliseconds).samples()
            sensors.send(samples)
            assertFalse(sensors.isListening)

            val received = mutableListOf<fr.babeuloula.tapshot.domain.model.SensorSample>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { sensors.samples().collect { received += it } }
            assertTrue(sensors.isListening)
            sensors.send(samples)
            job.cancel()

            assertEquals(samples, received)
            assertFalse(sensors.isListening)
        }

    @Test
    fun `the fake sensors declare every sensor unless told otherwise`() {
        assertEquals(SensorType.entries.toSet(), FakeSensorStream().availableSensors())
        assertEquals(
            setOf(SensorType.ACCELEROMETER),
            FakeSensorStream(setOf(SensorType.ACCELEROMETER)).availableSensors(),
        )
    }

    @Test
    fun `the fake settings emit their current value then each update`() =
        runTest {
            val repository = FakeSettingsRepository()
            val values = mutableListOf<Settings>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) { repository.observeSettings().take(2).toList(values) }

            repository.update { it.copy(tapCount = TapCount.TWO) }
            job.join()

            assertEquals(listOf(TapCount.THREE, TapCount.TWO), values.map { it.tapCount })
        }

    @Test
    fun `the fake screen starts on and follows the test`() =
        runTest {
            val screen = FakeScreenStateMonitor()
            assertTrue(screen.isScreenOn().first())

            screen.screenOn.value = false

            assertFalse(screen.isScreenOn().first())
        }

    @Test
    fun `the fake device state counts its reads`() {
        val provider = FakeDeviceStateProvider(DeviceState(isInCall = true, isLocked = false))

        assertTrue(provider.current().isInCall)
        assertEquals(1, provider.reads)
    }

    @Test
    fun `the fake test mode is active while at least one screen holds it`() =
        runTest {
            val testMode = FakeTestMode()

            testMode.isActive().test {
                assertFalse(awaitItem())
                testMode.enter()
                assertTrue(awaitItem())
                testMode.enter()
                testMode.leave()
                expectNoEvents()
                testMode.leave()
                assertFalse(awaitItem())
            }
        }

    @Test
    fun `the fake battery optimization status counts its reads`() {
        val status = FakeBatteryOptimizationStatus(exempt = true)

        assertTrue(status.isExempt())
        assertEquals(1, status.reads)
    }

    @Test
    fun `the recording feedbacks keep the order of their calls`() =
        runTest {
            val log = FeedbackLog()
            val haptic = RecordingHapticFeedback(log)
            val action = RecordingGestureAction(log, result = false)

            haptic.gestureRecognized()
            val succeeded = action.perform()

            assertEquals(listOf(FeedbackLog.VIBRATION, FeedbackLog.ACTION), log.calls)
            assertEquals(1, haptic.count)
            assertEquals(1, action.count)
            assertFalse(succeeded)
        }

    @Test
    fun `the fake gate answers as told and records what it saw`() {
        val gate = FakeGestureGate(GateId.FLAT, blocking = true)
        val context = GateContext(DeviceState(isInCall = false, isLocked = true), Posture.UNKNOWN)

        assertTrue(gate.blocks(context))
        assertEquals(listOf(context), gate.contexts)
    }
}

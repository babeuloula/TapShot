package fr.babeuloula.tapshot.domain.usecase

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.TrialEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Détection de la zone de test (SPEC §4.5). */
@OptIn(ExperimentalCoroutinesApi::class)
class TryGestureTest {
    private val settings = FakeSettingsRepository(Settings(tapCount = TapCount.TWO))
    private val sensors = FakeSensorStream()
    private val deviceState = FakeDeviceStateProvider()

    @Test
    fun `shows the taps, the progress and the gesture`() =
        runTest {
            tryGesture().invoke(withSignal = false).test {
                sensors.send(aGesture(count = 2).samples())

                val events = detections(awaitUntilGesture())
                assertEquals(2, events.filterIsInstance<GestureEvent.TapCandidate>().size)
                assertEquals(listOf(1, 2), events.filterIsInstance<GestureEvent.SequenceProgress>().map { it.count })
                assertTrue(events.last() is GestureEvent.GestureDetected)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `shows the gate that blocked the gesture`() =
        runTest {
            deviceState.state = DeviceState(isInCall = true, isLocked = false)

            tryGesture().invoke(withSignal = false).test {
                sensors.send(aGesture(count = 2).samples())

                assertEquals(
                    GateId.IN_CALL,
                    (detections(awaitUntilGesture()).last() as GestureEvent.GestureBlocked).gate,
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `works even while the gesture is paused`() =
        runTest {
            settings.update { it.copy(enabled = false) }

            tryGesture().invoke(withSignal = false).test {
                sensors.send(aGesture(count = 2).samples())

                assertTrue(detections(awaitUntilGesture()).last() is GestureEvent.GestureDetected)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `follows the settings`() =
        runTest {
            tryGesture().invoke(withSignal = false).test {
                settings.update { it.copy(tapCount = TapCount.THREE) }
                sensors.send(aGesture(count = 3).samples())

                val progress = detections(awaitUntilGesture()).filterIsInstance<GestureEvent.SequenceProgress>()
                assertEquals(listOf(1, 2, 3), progress.map { it.count })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `adds the filtered Z signal on demand`() =
        runTest {
            val samples = aGesture(count = 2).samples()

            tryGesture().invoke(withSignal = true).test {
                sensors.send(samples)

                val signal = awaitUntilGesture().filterIsInstance<TrialEvent.Signal>()
                assertTrue(signal.size > 100)
                assertTrue(signal.maxOf { it.z } > 4f)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `sends no signal unless asked`() =
        runTest {
            tryGesture().invoke(withSignal = false).test {
                sensors.send(aGesture(count = 2).samples())

                assertFalse(awaitUntilGesture().any { it is TrialEvent.Signal })
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun TestScope.tryGesture() =
        TryGesture(settings, sensors, GateKeeper(allGates(), deviceState), UnconfinedTestDispatcher(testScheduler))

    private suspend fun ReceiveTurbine<TrialEvent>.awaitUntilGesture(): List<TrialEvent> {
        val items = mutableListOf<TrialEvent>()
        do {
            items += awaitItem()
            val event = (items.last() as? TrialEvent.Detection)?.event
        } while (event !is GestureEvent.GestureDetected && event !is GestureEvent.GestureBlocked)
        return items
    }

    private fun detections(events: List<TrialEvent>) =
        events.filterIsInstance<TrialEvent.Detection>().map {
            it.event
        }
}

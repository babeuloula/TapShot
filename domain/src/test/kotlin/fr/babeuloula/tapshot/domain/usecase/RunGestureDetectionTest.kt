package fr.babeuloula.tapshot.domain.usecase

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.fixtures.FakeGestureGate
import fr.babeuloula.tapshot.domain.fixtures.FakeScreenStateMonitor
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeTestMode
import fr.babeuloula.tapshot.domain.fixtures.FeedbackLog
import fr.babeuloula.tapshot.domain.fixtures.RecordingGestureAction
import fr.babeuloula.tapshot.domain.fixtures.RecordingHapticFeedback
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.GestureEvent
import fr.babeuloula.tapshot.domain.model.GestureEvent.GestureBlocked
import fr.babeuloula.tapshot.domain.model.GestureEvent.GestureDetected
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.service.GestureResponse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Écoute des capteurs, configuration suivie en direct et retour du geste (SPEC §3.5, §3.6). */
@OptIn(ExperimentalCoroutinesApi::class)
class RunGestureDetectionTest {
    private val settings = FakeSettingsRepository(Settings(tapCount = TapCount.TWO))
    private val screen = FakeScreenStateMonitor()
    private val sensors = FakeSensorStream()
    private val log = FeedbackLog()
    private val haptic = RecordingHapticFeedback(log)
    private val action = RecordingGestureAction(log)
    private val inCall = FakeGestureGate(GateId.IN_CALL)
    private val pocket = FakeGestureGate(GateId.POCKET)
    private val testMode = FakeTestMode()

    @Test
    fun `a gesture vibrates then takes the action`() =
        runTest {
            detection().test {
                sensors.send(aGesture(count = 2).samples())

                assertTrue(awaitGesture() is GestureDetected)
                assertEquals(listOf(FeedbackLog.VIBRATION, FeedbackLog.ACTION), log.calls)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a blocking gate prevents the vibration and the action`() =
        runTest {
            inCall.blocking = true

            detection().test {
                sensors.send(aGesture(count = 2).samples())

                assertEquals(GateId.IN_CALL, (awaitGesture() as GestureBlocked).gate)
                assertEquals(emptyList<String>(), log.calls)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a disabled gate is not evaluated`() =
        runTest {
            inCall.blocking = true
            settings.update { it.copy(enabledGates = setOf(GateId.POCKET)) }

            detection().test {
                sensors.send(aGesture(count = 2).samples())

                assertTrue(awaitGesture() is GestureDetected)
                assertEquals(1, action.count)
                assertEquals(0, inCall.contexts.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `turning a gate off while running takes effect at the next gesture`() =
        runTest {
            inCall.blocking = true

            detection().test {
                sensors.send(aGesture(count = 2).samples())
                assertTrue(awaitGesture() is GestureBlocked)

                settings.update { it.copy(enabledGates = it.enabledGates - GateId.IN_CALL) }
                sensors.send(aGesture(count = 2).samples(originNanos = 10_000_000_000L))

                assertTrue(awaitGesture() is GestureDetected)
                assertEquals(1, action.count)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `turning the vibration off while running takes effect at the next gesture`() =
        runTest {
            detection().test {
                sensors.send(aGesture(count = 2).samples())
                awaitGesture()

                settings.update { it.copy(hapticEnabled = false) }
                sensors.send(aGesture(count = 2).samples(originNanos = 10_000_000_000L))
                awaitGesture()

                assertEquals(listOf(FeedbackLog.VIBRATION, FeedbackLog.ACTION, FeedbackLog.ACTION), log.calls)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `without vibration the action alone is taken`() =
        runTest {
            settings.update { it.copy(hapticEnabled = false) }

            detection().test {
                sensors.send(aGesture(count = 2).samples())

                awaitGesture()
                assertEquals(listOf(FeedbackLog.ACTION), log.calls)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a refused action does not stop the detection`() =
        runTest {
            action.result = false

            detection().test {
                sensors.send(aGesture(count = 2).samples())
                awaitGesture()
                sensors.send(aGesture(count = 2).samples(originNanos = 10_000_000_000L))
                awaitGesture()

                assertEquals(2, action.count)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `in test mode the gesture is recognized but neither vibrates nor takes the action`() =
        runTest {
            testMode.enter()

            detection().test {
                sensors.send(aGesture(count = 2).samples())

                assertTrue(awaitGesture() is GestureDetected)
                assertEquals(emptyList<String>(), log.calls)

                testMode.leave()
                sensors.send(aGesture(count = 2).samples(originNanos = 10_000_000_000L))
                awaitGesture()
                assertEquals(listOf(FeedbackLog.VIBRATION, FeedbackLog.ACTION), log.calls)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `listens to the sensors only while enabled and while the screen is on`() =
        runTest {
            startDetection()
            assertTrue(sensors.isListening)

            screen.screenOn.value = false
            assertFalse(sensors.isListening)

            screen.screenOn.value = true
            assertTrue(sensors.isListening)

            settings.update { it.copy(enabled = false) }
            assertFalse(sensors.isListening)
        }

    @Test
    fun `nothing is detected while paused`() =
        runTest {
            startDetection()
            settings.update { it.copy(enabled = false) }

            sensors.send(aGesture(count = 2).samples())

            assertEquals(0, action.count)
            settings.update { it.copy(enabled = true) }
            assertTrue(sensors.isListening)
        }

    @Test
    fun `a sequence cut by the screen turning off does not carry over`() =
        runTest {
            startDetection()
            val gesture = aGesture(count = 2).samples()
            val firstTapOnly = gesture.takeWhile { it.timestampNanos < 1_100_000_000L }
            val secondTapOnly = gesture.dropWhile { it.timestampNanos < 1_100_000_000L }

            sensors.send(firstTapOnly)
            screen.screenOn.value = false
            screen.screenOn.value = true
            sensors.send(secondTapOnly)

            assertTrue(sensors.isListening)
            assertEquals(0, action.count)
            sensors.send(aGesture(count = 2).samples(originNanos = 10_000_000_000L))
            assertEquals(1, action.count)
        }

    @Test
    fun `follows a change of tap count while running`() =
        runTest {
            detection().test {
                sensors.send(aGesture(count = 2).samples())
                awaitGesture()

                settings.update { it.copy(tapCount = TapCount.THREE) }
                sensors.send(aGesture(count = 2).samples(originNanos = 10_000_000_000L))
                sensors.send(aGesture(count = 3).samples(originNanos = 20_000_000_000L))
                awaitGesture()

                assertEquals(2, action.count)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `follows a change of sensitivity while running`() =
        runTest {
            settings.update { it.copy(sensitivity = Sensitivity(0)) }

            detection().test {
                // Geste moyen : trop faible pour le cran le moins sensible.
                sensors.send(aGesture(count = 2, amplitude = 3.3f).samples())
                settings.update { it.copy(sensitivity = Sensitivity(4)) }
                sensors.send(aGesture(count = 2, amplitude = 3.3f).samples(originNanos = 10_000_000_000L))
                awaitGesture()

                assertEquals(1, action.count)
                cancelAndIgnoreRemainingEvents()
            }
        }

    /** Collecte la détection en arrière-plan, sur un dispatcher qui démarre aussitôt. */
    private fun TestScope.startDetection() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { detection().collect {} }
    }

    private fun TestScope.detection() =
        RunGestureDetection(
            settingsRepository = settings,
            screenStateMonitor = screen,
            sensorStream = sensors,
            gateKeeper = GateKeeper(setOf(inCall, pocket), FakeDeviceStateProvider()),
            gestureResponse = GestureResponse(haptic, action, testMode),
            detectionDispatcher = UnconfinedTestDispatcher(testScheduler),
        ).invoke()

    /** Attend le prochain geste (reconnu ou bloqué) en sautant les autres événements. */
    private suspend fun ReceiveTurbine<GestureEvent>.awaitGesture(): GestureEvent {
        while (true) {
            val event = awaitItem()
            if (event is GestureDetected || event is GestureBlocked) return event
        }
    }
}

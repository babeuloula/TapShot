package fr.babeuloula.tapshot.service

import android.accessibilityservice.AccessibilityService
import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.fixtures.FakeScreenStateMonitor
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeTestMode
import fr.babeuloula.tapshot.domain.fixtures.FeedbackLog
import fr.babeuloula.tapshot.domain.fixtures.RecordingHapticFeedback
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.service.GestureResponse
import fr.babeuloula.tapshot.domain.usecase.RunGestureDetection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * La détection tourne entre la connexion et la fin du service (SPEC §5.5), de bout en bout : vrais
 * use case, pipeline, garde-fous et capture d'écran, sur des capteurs et réglages simulés.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class GestureDetectionSessionTest {
    private val settings = FakeSettingsRepository(Settings(tapCount = TapCount.TWO))
    private val screen = FakeScreenStateMonitor()
    private val sensors = FakeSensorStream()
    private val connection = AccessibilityConnection()
    private val haptic = RecordingHapticFeedback(FeedbackLog())
    private val globalActions = mutableListOf<Int>()

    @Test
    fun `takes a screenshot when the gesture is made while the service is connected`() =
        runTest {
            val session = session()

            session.start(this + UnconfinedTestDispatcher(testScheduler), ::recordGlobalAction)
            sensors.send(aGesture(count = 2).samples())

            assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT), globalActions)
            assertEquals(1, haptic.count)
            session.stop()
        }

    @Test
    fun `listens to the sensors only while the screen is on`() =
        runTest {
            val session = session()
            session.start(this + UnconfinedTestDispatcher(testScheduler), ::recordGlobalAction)
            assertTrue(sensors.isListening)

            screen.screenOn.value = false
            assertFalse(sensors.isListening)

            screen.screenOn.value = true
            assertTrue(sensors.isListening)
            session.stop()
        }

    @Test
    fun `releases the sensors and the service when it stops`() =
        runTest {
            val session = session()
            session.start(this + UnconfinedTestDispatcher(testScheduler), ::recordGlobalAction)

            session.stop()

            assertFalse(session.isRunning)
            assertFalse(sensors.isListening)
            assertFalse(connection.isAttached)
            sensors.send(aGesture(count = 2).samples())
            assertEquals(emptyList<Int>(), globalActions)
        }

    @Test
    fun `starting again replaces the previous detection`() =
        runTest {
            val session = session()
            session.start(this + UnconfinedTestDispatcher(testScheduler), ::recordGlobalAction)
            session.start(this + UnconfinedTestDispatcher(testScheduler), ::recordGlobalAction)

            sensors.send(aGesture(count = 2).samples())

            assertEquals(1, globalActions.size)
            session.stop()
        }

    private fun recordGlobalAction(action: Int): Boolean {
        globalActions += action
        return true
    }

    private fun TestScope.session(): GestureDetectionSession {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val detection =
            RunGestureDetection(
                settingsRepository = settings,
                screenStateMonitor = screen,
                sensorStream = sensors,
                gateKeeper = GateKeeper(allGates(), FakeDeviceStateProvider()),
                gestureResponse = GestureResponse(haptic, ScreenshotAction(connection), FakeTestMode()),
                detectionDispatcher = dispatcher,
            )
        return GestureDetectionSession(detection, connection)
    }
}

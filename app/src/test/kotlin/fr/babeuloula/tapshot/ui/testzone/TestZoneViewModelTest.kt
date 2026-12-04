package fr.babeuloula.tapshot.ui.testzone

import fr.babeuloula.tapshot.DeveloperOptions
import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.domain.fixtures.FakeDeviceStateProvider
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeTestMode
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.fixtures.aTap
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.gate.GateKeeper
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.usecase.HoldTestMode
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.TryGesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

/** La zone de test sur une suite d'événements tirés de capteurs simulés (SPEC §4.5). */
class TestZoneViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository(Settings(tapCount = TapCount.THREE))
    private val sensors = FakeSensorStream()
    private val deviceState = FakeDeviceStateProvider()
    private val testMode = FakeTestMode()
    private var signalGraph = false
    private val viewModel by lazy {
        TestZoneViewModel(
            ObserveSettings(settings),
            TryGesture(settings, sensors, GateKeeper(allGates(), deviceState), main.dispatcher),
            HoldTestMode(testMode),
            DeveloperOptions(signalGraph = signalGraph),
        )
    }

    @Test
    fun `listens and holds the test mode only while the screen is in the foreground`() {
        assertEquals(TapCount.THREE, viewModel.uiState.value.tapCount)
        assertFalse(sensors.isListening)

        viewModel.onEvent(TestZoneEvent.Started)
        assertTrue(sensors.isListening)
        assertEquals(1, testMode.holders.value)

        viewModel.onEvent(TestZoneEvent.Stopped)
        assertFalse(sensors.isListening)
        assertEquals(0, testMode.holders.value)
    }

    @Test
    fun `lights a dot per tap of the sequence`() {
        viewModel.onEvent(TestZoneEvent.Started)
        val gesture = aGesture(count = 3).samples()

        sensors.send(gesture.takeWhile { it.timestampNanos < 1_400_000_000L })

        assertEquals(2, viewModel.uiState.value.progress)
        assertNull(viewModel.uiState.value.outcome)
    }

    @Test
    fun `shows a recognized gesture and counts it`() {
        viewModel.onEvent(TestZoneEvent.Started)

        sensors.send(aGesture(count = 3).samples())

        with(viewModel.uiState.value) {
            assertEquals(3, progress)
            assertEquals(TestZoneOutcome.Recognized, outcome)
            assertEquals(1, recognized)
        }
    }

    @Test
    fun `shows the gate that blocked the gesture`() {
        deviceState.state = DeviceState(isInCall = false, isLocked = true)
        viewModel.onEvent(TestZoneEvent.Started)

        sensors.send(aGesture(count = 3).samples())

        assertEquals(TestZoneOutcome.Blocked(GateId.LOCK_SCREEN), viewModel.uiState.value.outcome)
        assertEquals(0, viewModel.uiState.value.recognized)
    }

    @Test
    fun `shows an abandoned sequence, then clears it at the next tap`() {
        viewModel.onEvent(TestZoneEvent.Started)

        sensors.send((stillNoise(3.seconds) + aTap(at = 1.seconds)).samples())
        assertEquals(TestZoneOutcome.Abandoned, viewModel.uiState.value.outcome)
        assertEquals(0, viewModel.uiState.value.progress)

        sensors.send(
            aGesture(count = 3).samples(originNanos = 10_000_000_000L).takeWhile {
                it.timestampNanos <
                    11_100_000_000L
            },
        )
        assertEquals(1, viewModel.uiState.value.progress)
        assertNull(viewModel.uiState.value.outcome)
    }

    @Test
    fun `draws the Z signal in debug only`() {
        signalGraph = true
        viewModel.onEvent(TestZoneEvent.Started)

        sensors.send(aGesture(count = 3).samples())

        assertTrue(viewModel.uiState.value.showSignal)
        assertEquals(400, viewModel.uiState.value.signal.size)
        assertTrue(
            viewModel.uiState.value.signal
                .max() > 4f,
        )
    }

    @Test
    fun `keeps no signal without the developer option`() {
        viewModel.onEvent(TestZoneEvent.Started)

        sensors.send(aGesture(count = 3).samples())

        assertFalse(viewModel.uiState.value.showSignal)
        assertTrue(
            viewModel.uiState.value.signal
                .isEmpty(),
        )
    }
}

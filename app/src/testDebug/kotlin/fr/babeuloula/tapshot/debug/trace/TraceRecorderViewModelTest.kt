package fr.babeuloula.tapshot.debug.trace

import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.debug.replay.SwitchableSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FixedClock
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.fixtures.trace.SensorTraceCsv
import fr.babeuloula.tapshot.domain.fixtures.trace.TraceScenario
import fr.babeuloula.tapshot.domain.model.TapCount
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class TraceRecorderViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val sensors = FakeSensorStream()
    private val replay = SwitchableSensorStream(FakeSensorStream())
    private val directory by lazy { File(folder.root, "traces") }
    private val clock = FixedClock(Instant.parse("2026-12-04T10:00:00Z"))
    private val viewModel by lazy {
        TraceRecorderViewModel(
            sensorStream = sensors,
            store = TraceFileStore(directory, clock, main.dispatcher),
            replay = replay,
            device = "Google Pixel 8 (Android 37)",
        )
    }

    @Test
    fun `proposes the gestures that go with the chosen scenario`() {
        viewModel.onEvent(TraceRecorderEvent.SelectScenario(TraceScenario.WALKING))
        assertEquals(0, viewModel.uiState.value.expectedGestures)

        viewModel.onEvent(TraceRecorderEvent.SelectScenario(TraceScenario.TWO_TAPS))
        viewModel.onEvent(TraceRecorderEvent.ChangeExpectedGestures(8))

        assertEquals(TraceScenario.TWO_TAPS, viewModel.uiState.value.scenario)
        assertEquals(8, viewModel.uiState.value.expectedGestures)
    }

    @Test
    fun `never expects a negative number of gestures`() {
        viewModel.onEvent(TraceRecorderEvent.ChangeExpectedGestures(-1))

        assertEquals(0, viewModel.uiState.value.expectedGestures)
    }

    @Test
    fun `listens to the sensors only while recording`() {
        assertFalse(sensors.isListening)

        viewModel.onEvent(TraceRecorderEvent.Start)
        assertTrue(sensors.isListening)
        assertTrue(viewModel.uiState.value.isRecording)

        viewModel.onEvent(TraceRecorderEvent.Stop)
        assertFalse(sensors.isListening)
        assertFalse(viewModel.uiState.value.isRecording)
    }

    @Test
    fun `saves the recorded samples as a labelled trace`() {
        val samples = aGesture(count = 2).samples()
        viewModel.onEvent(TraceRecorderEvent.SelectScenario(TraceScenario.TWO_TAPS))
        viewModel.onEvent(TraceRecorderEvent.ChangeExpectedGestures(1))

        viewModel.onEvent(TraceRecorderEvent.Start)
        sensors.send(samples)
        viewModel.onEvent(TraceRecorderEvent.Stop)

        val state = viewModel.uiState.value
        assertEquals("two_taps-20261204-100000.csv", state.savedTrace)
        assertEquals(samples.size, state.sampleCount)
        val trace = File(directory, state.savedTrace!!).bufferedReader().use(SensorTraceCsv::read)
        assertEquals(TraceScenario.TWO_TAPS, trace.scenario)
        assertEquals(TapCount.TWO, trace.tapCount)
        assertEquals(1, trace.expectedGestures)
        assertEquals("Google Pixel 8 (Android 37)", trace.device)
        assertEquals(samples, trace.samples)
    }

    @Test
    fun `shares the last saved trace, and nothing before`() =
        runTest {
            viewModel.onEvent(TraceRecorderEvent.Share)
            viewModel.onEvent(TraceRecorderEvent.Start)
            viewModel.onEvent(TraceRecorderEvent.Stop)
            viewModel.onEvent(TraceRecorderEvent.Share)

            val effect = viewModel.uiEffects.first() as TraceRecorderEffect.ShareTrace
            assertEquals(viewModel.uiState.value.savedTrace, effect.file.name)
        }

    @Test
    fun `lists the saved traces, newest first`() {
        record(TraceScenario.WALKING)
        clock.advanceBy(java.time.Duration.ofMinutes(1))
        record(TraceScenario.TYPING)

        assertEquals(
            listOf("typing-20261204-100100.csv", "walking-20261204-100000.csv"),
            viewModel.uiState.value.traces,
        )
    }

    @Test
    fun `replays a saved trace in the detection, then goes back to the sensors`() {
        record(TraceScenario.WALKING)

        viewModel.onEvent(TraceRecorderEvent.Replay("walking-20261204-100000.csv"))
        assertEquals("walking-20261204-100000.csv", viewModel.uiState.value.replaying)
        assertEquals(
            TraceScenario.WALKING,
            replay.replaying.value
                ?.trace
                ?.scenario,
        )

        viewModel.onEvent(TraceRecorderEvent.StopReplay)
        assertNull(viewModel.uiState.value.replaying)
        assertNull(replay.replaying.value)
    }

    @Test
    fun `records the real sensors even while a trace is replayed`() {
        record(TraceScenario.WALKING)
        viewModel.onEvent(TraceRecorderEvent.Replay("walking-20261204-100000.csv"))

        viewModel.onEvent(TraceRecorderEvent.Start)

        assertTrue(sensors.isListening)
    }

    private fun record(scenario: TraceScenario) {
        viewModel.onEvent(TraceRecorderEvent.SelectScenario(scenario))
        viewModel.onEvent(TraceRecorderEvent.Start)
        sensors.send(aGesture(count = 1).samples())
        viewModel.onEvent(TraceRecorderEvent.Stop)
    }

    @Test
    fun `starts a fresh recording each time`() {
        viewModel.onEvent(TraceRecorderEvent.Start)
        sensors.send(aGesture(count = 2).samples())
        viewModel.onEvent(TraceRecorderEvent.Stop)

        viewModel.onEvent(TraceRecorderEvent.Start)

        assertEquals(0, viewModel.uiState.value.sampleCount)
        assertNull(viewModel.uiState.value.savedTrace)
    }
}

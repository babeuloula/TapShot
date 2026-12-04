package fr.babeuloula.tapshot.ui.calibration

import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeTestMode
import fr.babeuloula.tapshot.domain.fixtures.FixedClock
import fr.babeuloula.tapshot.domain.fixtures.aCalibrationSession
import fr.babeuloula.tapshot.domain.fixtures.aGesture
import fr.babeuloula.tapshot.domain.fixtures.stillNoise
import fr.babeuloula.tapshot.domain.model.CalibrationOutcome
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.model.Verification
import fr.babeuloula.tapshot.domain.service.CalibrationCalculator
import fr.babeuloula.tapshot.domain.usecase.HoldTestMode
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RunCalibration
import fr.babeuloula.tapshot.domain.usecase.SaveCalibration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/** Le parcours de calibration sur capteurs simulés (SPEC §3.4, §4.3). */
@OptIn(ExperimentalCoroutinesApi::class)
class CalibrationViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val now = Instant.parse("2026-12-04T10:00:00Z")
    private val sensors = FakeSensorStream()
    private val settings = FakeSettingsRepository(Settings(tapCount = TapCount.TWO))
    private val testMode = FakeTestMode()
    private val viewModel by lazy {
        CalibrationViewModel(
            ObserveSettings(settings),
            RunCalibration(sensors, CalibrationCalculator(FixedClock(now)), main.dispatcher),
            SaveCalibration(settings),
            HoldTestMode(testMode),
        )
    }

    @Test
    fun `starts with the explanations, for the configured number of taps`() {
        assertEquals(CalibrationUiState(tapCount = TapCount.TWO), viewModel.uiState.value)
        assertFalse(sensors.isListening)
    }

    @Test
    fun `goes through the still phone, the gestures and the check, then saves`() =
        runTest {
            val effects = collectEffects()

            viewModel.onEvent(CalibrationEvent.Start)
            assertEquals(CalibrationStep.STILL, viewModel.uiState.value.step)
            sensors.send(stillNoise(3.5.seconds).samples())

            assertEquals(CalibrationStep.GESTURES, viewModel.uiState.value.step)
            sensors.send(aCalibrationSession(taps = 2).samples(originNanos = 10_000_000_000L))
            with(viewModel.uiState.value) {
                assertEquals(CalibrationStep.VERIFY, step)
                assertEquals(10, taps)
                assertEquals(5, gestures)
                assertEquals(TapCount.TWO, result?.tapCount)
                assertEquals(Verification(0, 0, 3), verification)
            }

            repeat(
                3,
            ) { sensors.send(aGesture(count = 2).samples(originNanos = 40_000_000_000L + it * 10_000_000_000L)) }
            assertEquals(Verification(3, 3, 3), viewModel.uiState.value.verification)
            assertFalse(sensors.isListening)

            viewModel.onEvent(CalibrationEvent.Save)
            assertEquals(viewModel.uiState.value.result, settings.settings.value.calibration)
            assertEquals(
                now,
                settings.settings.value.calibration
                    ?.calibratedAt,
            )
            assertEquals(listOf(CalibrationEffect.Saved), effects)
        }

    @Test
    fun `shows the progress of the still step`() {
        viewModel.onEvent(CalibrationEvent.Start)

        sensors.send(stillNoise(1.6.seconds).samples())

        assertEquals(0.5, viewModel.uiState.value.stillProgress, 0.05)
    }

    @Test
    fun `counts the taps live`() {
        viewModel.onEvent(CalibrationEvent.Start)
        sensors.send(stillNoise(3.5.seconds).samples())

        sensors.send(aGesture(count = 2).samples(originNanos = 10_000_000_000L))

        assertEquals(2, viewModel.uiState.value.taps)
        assertEquals(1, viewModel.uiState.value.gestures)
    }

    @Test
    fun `fails without enough gestures, and starts again`() {
        viewModel.onEvent(CalibrationEvent.Start)
        sensors.send(stillNoise(3.5.seconds).samples())
        sensors.send(stillNoise(31.seconds).samples(originNanos = 10_000_000_000L))

        assertEquals(CalibrationStep.FAILED, viewModel.uiState.value.step)
        assertEquals(CalibrationOutcome.NotEnoughGestures(0, 3), viewModel.uiState.value.failure)

        viewModel.onEvent(CalibrationEvent.Restart)

        assertEquals(CalibrationUiState(step = CalibrationStep.STILL, tapCount = TapCount.TWO), viewModel.uiState.value)
        assertTrue(sensors.isListening)
    }

    @Test
    fun `holds the test mode while the screen is in the foreground`() {
        viewModel.onEvent(CalibrationEvent.Started)
        viewModel.onEvent(CalibrationEvent.Started)
        assertEquals(1, testMode.holders.value)

        viewModel.onEvent(CalibrationEvent.Stopped)

        assertEquals(0, testMode.holders.value)
    }

    @Test
    fun `leaving the screen in the middle of a step stops listening and starts over`() {
        viewModel.onEvent(CalibrationEvent.Started)
        viewModel.onEvent(CalibrationEvent.Start)
        sensors.send(stillNoise(1.seconds).samples())

        viewModel.onEvent(CalibrationEvent.Stopped)

        assertFalse(sensors.isListening)
        assertEquals(CalibrationUiState(tapCount = TapCount.TWO), viewModel.uiState.value)
    }

    @Test
    fun `a finished check survives leaving the screen`() {
        viewModel.onEvent(CalibrationEvent.Start)
        sensors.send(stillNoise(3.5.seconds).samples())
        sensors.send(aCalibrationSession(taps = 2).samples(originNanos = 10_000_000_000L))
        repeat(3) { sensors.send(aGesture(count = 2).samples(originNanos = 40_000_000_000L + it * 10_000_000_000L)) }

        viewModel.onEvent(CalibrationEvent.Stopped)

        assertEquals(CalibrationStep.VERIFY, viewModel.uiState.value.step)
        assertTrue(
            viewModel.uiState.value.verification!!
                .isComplete,
        )
    }

    @Test
    fun `nothing is saved before a calibration is computed`() =
        runTest {
            val effects = collectEffects()

            viewModel.onEvent(CalibrationEvent.Save)

            assertNull(settings.settings.value.calibration)
            assertEquals(emptyList<CalibrationEffect>(), effects)
        }

    private fun TestScope.collectEffects(): List<CalibrationEffect> {
        val effects = mutableListOf<CalibrationEffect>()
        backgroundScope.launch(
            UnconfinedTestDispatcher(testScheduler),
        ) { viewModel.uiEffects.collect { effects += it } }
        return effects
    }
}

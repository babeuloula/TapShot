package fr.babeuloula.tapshot.ui.home

import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.domain.fixtures.FakeSensorStream
import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.gate.allGates
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.SensorType
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import fr.babeuloula.tapshot.domain.usecase.SetEnabled
import fr.babeuloula.tapshot.domain.usecase.SetGateEnabled
import fr.babeuloula.tapshot.domain.usecase.SetHapticEnabled
import fr.babeuloula.tapshot.domain.usecase.SetSensitivity
import fr.babeuloula.tapshot.domain.usecase.SetTapCount
import fr.babeuloula.tapshot.domain.usecase.UnavailableGates
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeServiceStatusRepository()
    private val settings = FakeSettingsRepository()
    private val sensors = FakeSensorStream()
    private val viewModel by lazy {
        HomeViewModel(
            ObserveServiceState(repository),
            RefreshServiceState(repository),
            ObserveSettings(settings),
            SettingsUseCases(
                SetEnabled(settings),
                SetTapCount(settings),
                SetSensitivity(settings),
                SetGateEnabled(settings),
                SetHapticEnabled(settings),
            ),
            UnavailableGates(allGates(), sensors),
        )
    }

    @Test
    fun `follows the state of the service`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            assertEquals(HomeUiState(ServiceState.DISABLED), viewModel.uiState.value)

            repository.state.value = ServiceState.RUNNING

            assertEquals(HomeUiState(ServiceState.RUNNING), viewModel.uiState.value)
        }

    @Test
    fun `follows the calibration and proposes a new one after a change of the number of taps`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            assertFalse(viewModel.uiState.value!!.calibrated)

            settings.saveCalibration(aCalibration(TapCount.TWO))
            settings.setTapCount(TapCount.TWO)
            assertTrue(viewModel.uiState.value!!.calibrated)
            assertFalse(viewModel.uiState.value!!.calibrationOutdated)

            settings.setTapCount(TapCount.THREE)
            assertEquals(TapCount.THREE, viewModel.uiState.value!!.tapCount)
            assertTrue(viewModel.uiState.value!!.calibrationOutdated)
        }

    @Test
    fun `the main switch pauses the gesture and turns it back on`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            repository.state.value = ServiceState.RUNNING

            viewModel.onEvent(HomeEvent.ChangeEnabled(false))
            assertFalse(settings.settings.value.enabled)
            assertEquals(GestureStatus.PAUSED, viewModel.uiState.value!!.status)

            viewModel.onEvent(HomeEvent.ChangeEnabled(true))
            assertTrue(settings.settings.value.enabled)
            assertEquals(GestureStatus.ACTIVE, viewModel.uiState.value!!.status)
        }

    @Test
    fun `saves the number of taps`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            viewModel.onEvent(HomeEvent.SelectTapCount(TapCount.TWO))

            assertEquals(TapCount.TWO, settings.settings.value.tapCount)
            assertEquals(TapCount.TWO, viewModel.uiState.value!!.tapCount)
        }

    @Test
    fun `saves the sensitivity`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            assertEquals(Sensitivity.DEFAULT, viewModel.uiState.value!!.sensitivity)

            viewModel.onEvent(HomeEvent.SelectSensitivity(Sensitivity(4)))

            assertEquals(Sensitivity(4), settings.settings.value.sensitivity)
            assertEquals(Sensitivity(4), viewModel.uiState.value!!.sensitivity)
        }

    @Test
    fun `turns a gate off and on`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            viewModel.onEvent(HomeEvent.ChangeGate(GateId.IN_CALL, enabled = false))
            assertEquals(GateId.entries.toSet() - GateId.IN_CALL, settings.settings.value.enabledGates)
            assertFalse(GateId.IN_CALL in viewModel.uiState.value!!.enabledGates)

            viewModel.onEvent(HomeEvent.ChangeGate(GateId.IN_CALL, enabled = true))
            assertEquals(GateId.entries.toSet(), viewModel.uiState.value!!.enabledGates)
        }

    @Test
    fun `says which gates this device cannot use`() =
        runTest {
            sensors.sensors = setOf(SensorType.ACCELEROMETER, SensorType.GYROSCOPE)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            assertEquals(setOf(GateId.POCKET), viewModel.uiState.value!!.unavailableGates)
        }

    @Test
    fun `turns the vibration off and on`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            assertTrue(viewModel.uiState.value!!.hapticEnabled)

            viewModel.onEvent(HomeEvent.ChangeHaptic(false))
            assertFalse(settings.settings.value.hapticEnabled)
            assertFalse(viewModel.uiState.value!!.hapticEnabled)

            viewModel.onEvent(HomeEvent.ChangeHaptic(true))
            assertTrue(settings.settings.value.hapticEnabled)
        }

    @Test
    fun `a service turned off or stopped wins over the pause in the status`() {
        assertEquals(GestureStatus.SERVICE_DISABLED, HomeUiState(ServiceState.DISABLED, enabled = false).status)
        assertEquals(GestureStatus.SERVICE_STOPPED, HomeUiState(ServiceState.STOPPED, enabled = false).status)
        assertEquals(GestureStatus.PAUSED, HomeUiState(ServiceState.RUNNING, enabled = false).status)
        assertEquals(GestureStatus.ACTIVE, HomeUiState(ServiceState.RUNNING, enabled = true).status)
    }

    @Test
    fun `reads the state again when the screen comes back`() {
        viewModel.onEvent(HomeEvent.Resumed)

        assertEquals(1, repository.refreshes)
    }

    private fun aCalibration(tapCount: TapCount) =
        CalibrationResult(
            threshold = 3f,
            noiseFloor = 0.1f,
            maxGap = 400.milliseconds,
            tapCount = tapCount,
            calibratedAt = Instant.parse("2026-12-04T10:00:00Z"),
        )
}

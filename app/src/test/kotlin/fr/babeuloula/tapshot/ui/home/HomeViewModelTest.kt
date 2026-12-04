package fr.babeuloula.tapshot.ui.home

import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.model.CalibrationResult
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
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
    private val viewModel by lazy {
        HomeViewModel(ObserveServiceState(repository), RefreshServiceState(repository), ObserveSettings(settings))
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

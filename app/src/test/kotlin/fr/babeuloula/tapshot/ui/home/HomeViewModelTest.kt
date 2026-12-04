package fr.babeuloula.tapshot.ui.home

import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeServiceStatusRepository()
    private val viewModel by lazy { HomeViewModel(ObserveServiceState(repository), RefreshServiceState(repository)) }

    @Test
    fun `follows the state of the service`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            assertEquals(HomeUiState(ServiceState.DISABLED), viewModel.uiState.value)

            repository.state.value = ServiceState.RUNNING

            assertEquals(HomeUiState(ServiceState.RUNNING), viewModel.uiState.value)
        }

    @Test
    fun `reads the state again when the screen comes back`() {
        viewModel.onEvent(HomeEvent.Resumed)

        assertEquals(1, repository.refreshes)
    }
}

package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.model.ServiceState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceStatusUseCasesTest {
    private val repository = FakeServiceStatusRepository()

    @Test
    fun `observes only the real changes of the service state`() =
        runTest {
            val seen = mutableListOf<ServiceState>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    ObserveServiceState(repository)().collect {
                        seen +=
                            it
                    }
                }

            repository.state.value = ServiceState.RUNNING
            repository.state.value = ServiceState.RUNNING
            repository.state.value = ServiceState.STOPPED
            job.cancel()

            assertEquals(listOf(ServiceState.DISABLED, ServiceState.RUNNING, ServiceState.STOPPED), seen)
        }

    @Test
    fun `asks for a fresh reading`() {
        RefreshServiceState(repository)()

        assertEquals(1, repository.refreshes)
    }
}

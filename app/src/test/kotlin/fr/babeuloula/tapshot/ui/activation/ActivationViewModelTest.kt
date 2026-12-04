package fr.babeuloula.tapshot.ui.activation

import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.domain.fixtures.FakeBatteryOptimizationStatus
import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.usecase.CompleteOnboarding
import fr.babeuloula.tapshot.domain.usecase.IsExemptFromBatteryOptimization
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.RefreshServiceState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActivationViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val service = FakeServiceStatusRepository(ServiceState.DISABLED)
    private val settings = FakeSettingsRepository()
    private val battery = FakeBatteryOptimizationStatus(exempt = true)
    private val viewModel by lazy {
        ActivationViewModel(
            ObserveServiceState(service),
            RefreshServiceState(service),
            CompleteOnboarding(settings),
            IsExemptFromBatteryOptimization(battery),
        )
    }

    @Test
    fun `shows the state of the service`() {
        assertEquals(ServiceState.DISABLED, viewModel.uiState.value.serviceState)

        service.state.value = ServiceState.STOPPED

        assertEquals(ServiceState.STOPPED, viewModel.uiState.value.serviceState)
    }

    @Test
    fun `moves on and remembers the onboarding as soon as the service runs, when the battery is not optimized`() =
        runTest {
            val effects = mutableListOf<ActivationEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEffects.collect {
                    effects +=
                        it
                }
            }
            assertFalse(settings.settings.value.onboardingDone)

            service.state.value = ServiceState.RUNNING
            service.state.value = ServiceState.STOPPED
            service.state.value = ServiceState.RUNNING

            assertEquals(listOf(ActivationEffect.Activated), effects)
            assertTrue(settings.settings.value.onboardingDone)
        }

    @Test
    fun `opens the accessibility settings`() =
        runTest {
            val effects = mutableListOf<ActivationEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEffects.collect {
                    effects +=
                        it
                }
            }

            viewModel.onEvent(ActivationEvent.OpenAccessibilitySettings)

            assertEquals(listOf(ActivationEffect.OpenAccessibilitySettings), effects)
        }

    @Test
    fun `opens the app info`() =
        runTest {
            val effects = mutableListOf<ActivationEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEffects.collect {
                    effects +=
                        it
                }
            }

            viewModel.onEvent(ActivationEvent.OpenAppDetails)

            assertEquals(listOf(ActivationEffect.OpenAppDetails), effects)
        }

    @Test
    fun `reads the state again when coming back from the settings`() {
        viewModel.onEvent(ActivationEvent.Resumed)

        assertEquals(1, service.refreshes)
    }

    @Test
    fun `offers the battery step once the service runs, when the battery is optimized`() =
        runTest {
            battery.exempt = false
            val effects = collectEffects()

            service.state.value = ServiceState.RUNNING

            assertEquals(ActivationStep.BATTERY, viewModel.uiState.value.step)
            assertFalse(viewModel.uiState.value.batteryExempt)
            assertTrue(settings.settings.value.onboardingDone)
            assertEquals(emptyList<ActivationEffect>(), effects)
        }

    @Test
    fun `opens the battery optimization settings`() =
        runTest {
            val effects = collectEffects()

            viewModel.onEvent(ActivationEvent.OpenBatterySettings)

            assertEquals(listOf(ActivationEffect.OpenBatterySettings), effects)
        }

    @Test
    fun `reads the battery optimization again when coming back to the battery step`() =
        runTest {
            battery.exempt = false
            service.state.value = ServiceState.RUNNING
            viewModel.uiState.value

            battery.exempt = true
            viewModel.onEvent(ActivationEvent.Resumed)

            assertTrue(viewModel.uiState.value.batteryExempt)
            assertEquals(ActivationStep.BATTERY, viewModel.uiState.value.step)
        }

    @Test
    fun `does not read the battery optimization while the service step is shown`() {
        viewModel.onEvent(ActivationEvent.Resumed)

        assertEquals(0, battery.reads)
    }

    @Test
    fun `leaving the battery step ends the activation`() =
        runTest {
            battery.exempt = false
            val effects = collectEffects()
            service.state.value = ServiceState.RUNNING

            viewModel.onEvent(ActivationEvent.LeaveBatteryStep)

            assertEquals(listOf(ActivationEffect.Activated), effects)
        }

    private fun TestScope.collectEffects(): List<ActivationEffect> {
        val effects = mutableListOf<ActivationEffect>()
        backgroundScope.launch(
            UnconfinedTestDispatcher(testScheduler),
        ) { viewModel.uiEffects.collect { effects += it } }
        return effects
    }
}

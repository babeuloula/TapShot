package fr.babeuloula.tapshot.ui

import fr.babeuloula.tapshot.MainDispatcherRule
import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.usecase.ObserveServiceState
import fr.babeuloula.tapshot.domain.usecase.ObserveSettings
import fr.babeuloula.tapshot.ui.navigation.ActivationDestination
import fr.babeuloula.tapshot.ui.navigation.HomeDestination
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `starts with the activation on the first launch`() {
        assertEquals(ActivationDestination, start(onboardingDone = false, service = ServiceState.DISABLED))
    }

    @Test
    fun `starts with the home once the activation succeeded, even if the service stopped since`() {
        assertEquals(HomeDestination, start(onboardingDone = true, service = ServiceState.STOPPED))
    }

    @Test
    fun `starts with the home when the service already runs`() {
        assertEquals(HomeDestination, start(onboardingDone = false, service = ServiceState.RUNNING))
    }

    @Test
    fun `keeps its first choice`() {
        val settings = FakeSettingsRepository(Settings(onboardingDone = false))
        val viewModel = AppViewModel(ObserveSettings(settings), ObserveServiceState(FakeServiceStatusRepository()))

        settings.update { it.copy(onboardingDone = true) }

        assertEquals(ActivationDestination, viewModel.startDestination.value)
    }

    private fun start(
        onboardingDone: Boolean,
        service: ServiceState,
    ): Any? =
        AppViewModel(
            ObserveSettings(FakeSettingsRepository(Settings(onboardingDone = onboardingDone))),
            ObserveServiceState(FakeServiceStatusRepository(service)),
        ).startDestination.value
}

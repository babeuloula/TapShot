package fr.babeuloula.tapshot.domain.usecase

import app.cash.turbine.test
import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TileState
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

/** Tuile des réglages rapides (SPEC §4, point 5). */
class TileUseCasesTest {
    private val service = FakeServiceStatusRepository(ServiceState.RUNNING)
    private val settings = FakeSettingsRepository()

    @ParameterizedTest
    @CsvSource(
        "RUNNING, true, ACTIVE",
        "RUNNING, false, PAUSED",
        "STOPPED, true, UNAVAILABLE",
        "STOPPED, false, UNAVAILABLE",
        "DISABLED, true, UNAVAILABLE",
        "DISABLED, false, UNAVAILABLE",
    )
    fun `the service comes first, then the main switch`(
        serviceState: ServiceState,
        enabled: Boolean,
        expected: TileState,
    ) {
        assertEquals(expected, TileState.of(serviceState, enabled))
    }

    @Test
    fun `follows the service and the main switch`() =
        runTest {
            ObserveTileState(service, settings)().test {
                assertEquals(TileState.ACTIVE, awaitItem())

                settings.setEnabled(false)
                assertEquals(TileState.PAUSED, awaitItem())

                service.state.value = ServiceState.DISABLED
                assertEquals(TileState.UNAVAILABLE, awaitItem())

                settings.setEnabled(true)
                expectNoEvents()
            }
        }

    @Test
    fun `toggles the main switch`() =
        runTest {
            val toggle = ToggleEnabled(settings)

            toggle()
            assertFalse(settings.settings.value.enabled)
            toggle()
            assertTrue(settings.settings.value.enabled)
        }
}

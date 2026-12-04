package fr.babeuloula.tapshot.tile

import fr.babeuloula.tapshot.domain.fixtures.FakeServiceStatusRepository
import fr.babeuloula.tapshot.domain.fixtures.FakeSettingsRepository
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TileState
import fr.babeuloula.tapshot.domain.usecase.ObserveTileState
import fr.babeuloula.tapshot.domain.usecase.ToggleEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Logique de la tuile des réglages rapides (SPEC §4, point 5). */
@OptIn(ExperimentalCoroutinesApi::class)
class TileControllerTest {
    private val service = FakeServiceStatusRepository(ServiceState.RUNNING)
    private val settings = FakeSettingsRepository()
    private val controller = TileController(ObserveTileState(service, settings), ToggleEnabled(settings))

    @Test
    fun `renders each change while the tile is visible, and nothing after`() =
        runTest {
            val rendered = mutableListOf<TileState>()
            val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
            val following = controller.follow(scope) { state -> rendered.add(state) }

            settings.setEnabled(false)
            service.state.value = ServiceState.DISABLED
            following.cancel()
            service.state.value = ServiceState.RUNNING

            assertEquals(listOf(TileState.ACTIVE, TileState.PAUSED, TileState.UNAVAILABLE), rendered)
        }

    @Test
    fun `a tap pauses the gesture, a second one turns it back on`() =
        runTest {
            controller.onClick(TileState.ACTIVE) { error("The app must not open") }
            assertFalse(settings.settings.value.enabled)

            controller.onClick(TileState.PAUSED) { error("The app must not open") }
            assertTrue(settings.settings.value.enabled)
        }

    @Test
    fun `a tap on an unavailable tile opens the app and changes nothing`() =
        runTest {
            var opened = 0

            controller.onClick(TileState.UNAVAILABLE) { opened++ }

            assertEquals(1, opened)
            assertTrue(settings.settings.value.enabled)
        }
}

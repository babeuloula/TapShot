package fr.babeuloula.tapshot.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `says the gesture works when the service runs`() {
        show(ServiceState.RUNNING)

        compose.onNodeWithText("The gesture is active", substring = true).assertIsDisplayed()
    }

    @Test
    fun `asks to turn the service on when it is off`() {
        show(ServiceState.DISABLED)

        compose.onNodeWithText("The TapShot service is turned off", substring = true).assertIsDisplayed()
    }

    @Test
    fun `offers the activation only while the service does not run`() {
        var opened = 0
        compose.setContent {
            TapShotTheme(
                dynamicColor = false,
            ) { HomeScreen(HomeUiState(ServiceState.DISABLED), onOpenActivation = { opened++ }) }
        }

        compose.onNodeWithText("Turn the service on").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `offers no activation while the service runs`() {
        show(ServiceState.RUNNING)

        compose.onNodeWithText("Turn the service on").assertDoesNotExist()
    }

    @Test
    fun `explains a service stopped by Android`() {
        show(ServiceState.STOPPED)

        compose.onNodeWithText("Android has stopped it", substring = true).assertIsDisplayed()
    }

    private fun show(state: ServiceState) {
        compose.setContent {
            TapShotTheme(
                dynamicColor = false,
            ) { HomeScreen(HomeUiState(state), onOpenActivation = {}) }
        }
    }
}

package fr.babeuloula.tapshot.ui.activation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ActivationScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<ActivationEvent>()

    @Test
    fun `explains why and what the app never does`() {
        show(ServiceState.DISABLED)

        compose.onNodeWithText("Turn on the TapShot service").assertIsDisplayed()
        compose.onNodeWithText("only through an accessibility service", substring = true).assertIsDisplayed()
        compose
            .onNodeWithText(
                "It never reads what is on your screen",
                substring = true,
            ).performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("It has no Internet access", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `opens the accessibility settings`() {
        show(ServiceState.DISABLED)

        compose.onNodeWithText("Open the accessibility settings").performScrollTo().performClick()

        assertEquals(listOf(ActivationEvent.OpenAccessibilitySettings), events)
    }

    @Test
    fun `explains a service stopped by Android`() {
        show(ServiceState.STOPPED)

        compose.onNodeWithText("Android has stopped it", substring = true).performScrollTo().assertIsDisplayed()
    }

    private fun show(state: ServiceState) {
        compose.setContent {
            TapShotTheme(dynamicColor = false) {
                ActivationScreen(ActivationUiState(state), onEvent = {
                    events +=
                        it
                })
            }
        }
    }
}

package fr.babeuloula.tapshot.ui.activation

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Écran d'activation (SPEC §4.1) : explications, état du service, et l'étape des paramètres restreints
 * à partir d'Android 13, puis l'étape facultative de la batterie. Robolectric n'a hors ligne que les API 34 et 29 (ADR 0004) : la version 33
 * passe par le paramètre `sdkInt`, la version du téléphone par `@Config`.
 */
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

    @Test
    fun `guides through the restricted settings from Android 13`() {
        show(ServiceState.DISABLED, sdkInt = Build.VERSION_CODES.TIRAMISU)

        compose.onNodeWithText("Android 13 and later: allow restricted settings").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Tap the ⋮ menu at the top right.").performScrollTo().assertIsDisplayed()
        compose
            .onNodeWithText("Choose “Allow restricted settings”", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `opens the app info`() {
        show(ServiceState.DISABLED, sdkInt = Build.VERSION_CODES.TIRAMISU)

        compose.onNodeWithText("Open the TapShot app info").performScrollTo().performClick()

        assertEquals(listOf(ActivationEvent.OpenAppDetails), events)
    }

    @Test
    fun `shows the restricted settings step on the Android version of the phone`() {
        show(ServiceState.DISABLED)

        compose.onNodeWithText("Open the TapShot app info").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun `has no restricted settings step before Android 13`() {
        show(ServiceState.DISABLED)

        compose.onNodeWithText("Android 13 and later: allow restricted settings").assertDoesNotExist()
        compose.onNodeWithText("Open the TapShot app info").assertDoesNotExist()
        compose.onNodeWithText("Open the accessibility settings").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `android 13 is the first version that restricts the accessibility settings`() {
        assertFalse(restrictsAccessibilitySettings(Build.VERSION_CODES.S_V2))
        assertTrue(restrictsAccessibilitySettings(Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun `the battery step shows that TapShot is still optimized and lets the user skip it`() {
        showBatteryStep(exempt = false)

        compose.onNodeWithText("Keep TapShot running (optional)").assertIsDisplayed()
        compose.onNodeWithText("TapShot is still optimized.").assertIsDisplayed()
        compose.onNodeWithText("Turn on the TapShot service").assertDoesNotExist()
        compose.onNodeWithText("Open the battery optimization").performScrollTo().performClick()
        compose.onNodeWithText("Skip this step").performScrollTo().performClick()

        assertEquals(listOf(ActivationEvent.OpenBatterySettings, ActivationEvent.LeaveBatteryStep), events)
    }

    @Test
    fun `the battery step shows that TapShot is no longer optimized and lets the user continue`() {
        showBatteryStep(exempt = true)

        compose.onNodeWithText("TapShot is no longer optimized.").assertIsDisplayed()
        compose.onNodeWithText("Skip this step").assertDoesNotExist()
        compose.onNodeWithText("Open the battery optimization").assertDoesNotExist()
        compose.onNodeWithText("Continue").performScrollTo().performClick()

        assertEquals(listOf(ActivationEvent.LeaveBatteryStep), events)
    }

    private fun showBatteryStep(exempt: Boolean) {
        show(ActivationUiState(ServiceState.RUNNING, ActivationStep.BATTERY, batteryExempt = exempt))
    }

    private fun show(
        state: ServiceState,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ) {
        show(ActivationUiState(state), sdkInt)
    }

    private fun show(
        state: ActivationUiState,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ) {
        compose.setContent {
            TapShotTheme(dynamicColor = false) {
                ActivationScreen(state, onEvent = { events += it }, sdkInt = sdkInt)
            }
        }
    }
}

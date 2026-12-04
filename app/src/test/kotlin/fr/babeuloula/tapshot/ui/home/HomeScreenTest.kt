package fr.babeuloula.tapshot.ui.home

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.ui.theme.TapShotTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Écran principal (SPEC §4.2). */
@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<HomeEvent>()
    private val slider = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
    private val opened = mutableListOf<String>()
    private val navigation =
        HomeNavigation(
            onOpenActivation = { opened += "activation" },
            onOpenCalibration = { opened += "calibration" },
            onOpenTestZone = { opened += "test zone" },
            onOpenAbout = { opened += "about" },
        )

    @Test
    fun `says the gesture works when the service runs and the gesture is on`() {
        show(HomeUiState(ServiceState.RUNNING))

        compose.onNodeWithText("The gesture is active", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Turn the service on").assertDoesNotExist()
    }

    @Test
    fun `says the gesture is paused`() {
        show(HomeUiState(ServiceState.RUNNING, enabled = false))

        compose.onNodeWithText("The gesture is paused", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Turn the service on").assertDoesNotExist()
    }

    @Test
    fun `links a service turned off to the activation`() {
        show(HomeUiState(ServiceState.DISABLED))

        compose.onNodeWithText("The TapShot service is turned off", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Turn the service on").performClick()

        assertEquals(listOf("activation"), opened)
    }

    @Test
    fun `links a service stopped by Android to the activation`() {
        show(HomeUiState(ServiceState.STOPPED, enabled = false))

        compose.onNodeWithText("Android has stopped it", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Turn the service on").assertIsDisplayed()
    }

    @Test
    fun `the main switch turns the gesture off and on`() {
        show(HomeUiState(ServiceState.RUNNING, enabled = true))

        compose.onNode(isToggleable() and hasText("Gesture enabled")).assertIsOn().performClick()

        assertEquals(listOf<HomeEvent>(HomeEvent.ChangeEnabled(false)), events)
    }

    @Test
    fun `the main switch shows a paused gesture`() {
        show(HomeUiState(ServiceState.RUNNING, enabled = false))

        compose.onNode(isToggleable() and hasText("Gesture enabled")).assertIsOff().performClick()

        assertEquals(listOf<HomeEvent>(HomeEvent.ChangeEnabled(true)), events)
    }

    @Test
    fun `chooses between 2 and 3 taps`() {
        show(HomeUiState(ServiceState.RUNNING, tapCount = TapCount.THREE))

        compose.onNodeWithText("3 taps").assertIsSelected()
        compose.onNodeWithText("2 taps").performClick()

        assertEquals(listOf<HomeEvent>(HomeEvent.SelectTapCount(TapCount.TWO)), events)
    }

    @Test
    fun `the sensitivity slider has five levels, more sensitive to the right`() {
        show(HomeUiState(ServiceState.RUNNING, sensitivity = Sensitivity(1)))

        val node = compose.onNode(slider)
        node.performScrollTo().assert(hasStateDescription("Level 2 of 5"))
        compose.onNodeWithText("More sensitive").performScrollTo().assertIsDisplayed()

        node.performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }

        assertEquals(listOf<HomeEvent>(HomeEvent.SelectSensitivity(Sensitivity(4))), events)
    }

    @Test
    fun `moving within the same level sends nothing`() {
        show(HomeUiState(ServiceState.RUNNING, sensitivity = Sensitivity(2)))

        compose.onNode(slider).performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) {
            it(2.2f)
        }

        assertEquals(emptyList<HomeEvent>(), events)
    }

    @Test
    fun `ignores the gesture during a call, unless turned off`() {
        show(HomeUiState(ServiceState.RUNNING))

        compose.onNodeWithText("Ignore the gesture").performScrollTo().assertIsDisplayed()
        compose
            .onNode(isToggleable() and hasText("During a call or while ringing"))
            .performScrollTo()
            .assertIsOn()
            .performClick()

        assertEquals(listOf<HomeEvent>(HomeEvent.ChangeGate(GateId.IN_CALL, enabled = false)), events)
    }

    @Test
    fun `a gate turned off can be turned back on`() {
        show(HomeUiState(ServiceState.RUNNING, enabledGates = emptySet()))

        compose
            .onNode(isToggleable() and hasText("During a call or while ringing"))
            .performScrollTo()
            .assertIsOff()
            .performClick()

        assertEquals(listOf<HomeEvent>(HomeEvent.ChangeGate(GateId.IN_CALL, enabled = true)), events)
    }

    @Test
    fun `ignores the gesture in a pocket, lying flat or on the lock screen, unless turned off`() {
        show(HomeUiState(ServiceState.RUNNING))

        mapOf(
            "When the phone is in a pocket" to GateId.POCKET,
            "When the phone lies flat" to GateId.FLAT,
            "When the screen is locked" to GateId.LOCK_SCREEN,
        ).forEach { (label, gate) ->
            compose
                .onNode(isToggleable() and hasText(label))
                .performScrollTo()
                .assertIsOn()
                .performClick()
            assertEquals(HomeEvent.ChangeGate(gate, enabled = false), events.last())
        }
    }

    @Test
    fun `the vibration can be turned off and on`() {
        show(HomeUiState(ServiceState.RUNNING, hapticEnabled = true))

        compose
            .onNode(isToggleable() and hasText("Vibrate when the gesture is recognized"))
            .performScrollTo()
            .assertIsOn()
            .performClick()

        assertEquals(listOf<HomeEvent>(HomeEvent.ChangeHaptic(false)), events)
    }

    @Test
    fun `a gate without its sensor is greyed out, off, and says why`() {
        show(HomeUiState(ServiceState.RUNNING, unavailableGates = setOf(GateId.POCKET)))

        compose
            .onNode(isToggleable() and hasText("When the phone is in a pocket"))
            .performScrollTo()
            .assertIsOff()
            .assertIsNotEnabled()
            .performClick()
        compose.onNodeWithText("Unavailable on this device", substring = true).assertIsDisplayed()

        assertEquals(emptyList<HomeEvent>(), events)
    }

    @Test
    fun `offers to calibrate a gesture not calibrated yet`() {
        show(HomeUiState(ServiceState.RUNNING))

        compose.onNodeWithText("not calibrated yet", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Calibrate the gesture").performScrollTo().performClick()

        assertEquals(listOf("calibration"), opened)
    }

    @Test
    fun `says for how many taps the gesture is calibrated`() {
        show(HomeUiState(ServiceState.RUNNING, tapCount = TapCount.TWO, calibrated = true))

        compose.onNodeWithText("Gesture calibrated for 2 taps.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Calibrate again").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `offers to calibrate again after a change of the number of taps`() {
        show(
            HomeUiState(ServiceState.RUNNING, tapCount = TapCount.THREE, calibrated = true, calibrationOutdated = true),
        )

        compose.onNodeWithText("calibrate again for 3 taps", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `opens the test zone`() {
        show(HomeUiState(ServiceState.RUNNING))

        compose.onNodeWithText("Try the gesture").performScrollTo().performClick()

        assertEquals(listOf("test zone"), opened)
    }

    @Test
    fun `opens about and privacy`() {
        show(HomeUiState(ServiceState.RUNNING))

        compose.onNodeWithText("About and privacy").performScrollTo().performClick()

        assertEquals(listOf("about"), opened)
    }

    @Test
    fun `shows only the title until the state is read`() {
        show(null)

        compose.onNodeWithText("TapShot").assertIsDisplayed()
        compose.onNodeWithText("Gesture enabled").assertDoesNotExist()
    }

    private fun show(state: HomeUiState?) {
        compose.setContent {
            TapShotTheme(dynamicColor = false) {
                HomeScreen(state, onEvent = { events += it }, navigation = navigation)
            }
        }
    }
}
